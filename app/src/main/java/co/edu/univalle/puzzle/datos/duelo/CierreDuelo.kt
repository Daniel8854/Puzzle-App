package co.edu.univalle.puzzle.datos.duelo

import co.edu.univalle.puzzle.datos.nube.Nube
import co.edu.univalle.puzzle.datos.nube.Nube.Colecciones
import co.edu.univalle.puzzle.datos.ranking.RankingNube
import co.edu.univalle.puzzle.dominio.duelo.Actor
import co.edu.univalle.puzzle.dominio.duelo.Desenlace
import co.edu.univalle.puzzle.dominio.duelo.ReglasDesconexion
import co.edu.univalle.puzzle.dominio.duelo.Duelo
import co.edu.univalle.puzzle.dominio.duelo.EstadoDuelo
import co.edu.univalle.puzzle.dominio.duelo.MotivoDuelo
import co.edu.univalle.puzzle.dominio.duelo.ReglasDuelo
import co.edu.univalle.puzzle.dominio.duelo.ResultadoDuelo
import co.edu.univalle.puzzle.motor.Dificultad
import co.edu.univalle.puzzle.motor.Partida
import co.edu.univalle.puzzle.motor.Puntaje
import co.edu.univalle.puzzle.motor.RegistroMovimientos
import co.edu.univalle.puzzle.motor.ResultadoPartida
import co.edu.univalle.puzzle.motor.FinPartida
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import kotlinx.coroutines.tasks.await

/**
 * Fin del duelo con el plan Spark (T-80, RF-30): cada jugador sube su resultado a
 * «duelos/{id}/resultados/{uid}» y quien sube el segundo, o cualquiera pasado el límite de tiempo,
 * cierra el duelo con el ganador. Las reglas de Firestore recalculan el ganador y rechazan otro.
 */
class CierreDuelo {
    private val duelos get() = Nube.firestore.collection(Colecciones.DUELOS)

    /** Campos del resultado tal como los validan las reglas (puntos con la fórmula de SRS 3.2.3). */
    fun campos(dificultad: Int, r: ResultadoPartida): Map<String, Any> {
        val completada = r.fin == FinPartida.COMPLETADA
        return mapOf(
            "completada" to completada,
            "movimientos" to r.movimientos,
            "tiempoMs" to r.tiempoMs,
            "pistas" to r.pistas,
            "puntos" to if (completada) Puntaje.calcular(dificultad, true, r.tiempoMs, r.movimientos, r.pistas) else 0,
            "registro" to RegistroMovimientos.codificar(r.registro),
            "subidoEn" to FieldValue.serverTimestamp()
        )
    }

    /** Sube el resultado propio y, si el rival ya subió el suyo, cierra el duelo en la misma escritura. */
    suspend fun terminar(duelo: Duelo, uid: String, resultado: ResultadoPartida) {
        val propio = campos(duelo.dificultad, resultado)
        val rivalUid = if (uid == duelo.retador) duelo.retado else duelo.retador
        val rival = duelos.document(duelo.id).collection(Colecciones.RESULTADOS).document(rivalUid).get().await()
        val lote = Nube.firestore.batch()
        lote.set(duelos.document(duelo.id).collection(Colecciones.RESULTADOS).document(uid), propio)
        if (rival.exists()) {
            val mio = aResultado(propio)
            val delRival = aResultado(rival)
            val ganador = if (uid == duelo.retador) ReglasDuelo.ganador(mio, delRival) else ReglasDuelo.ganador(delRival, mio)
            lote.update(duelos.document(duelo.id), cierre(duelo, ganador))
        }
        lote.commit().await()
        if (rival.exists()) RankingNube().sumarTrofeos(duelo.id, uid)
    }

    /** Cierra un duelo cuyo rival no subió nada antes del límite: quien no subió no completó. */
    suspend fun cerrarPorTiempo(duelo: Duelo, ahoraMs: Long = System.currentTimeMillis()) {
        val nivel = Dificultad.entries.first { it.tamano == duelo.dificultad }
        if (!ReglasDuelo.tiempoAgotado(duelo, ahoraMs, Partida.limiteContrarreloj(nivel))) return
        val resultados = duelos.document(duelo.id).collection(Colecciones.RESULTADOS)
        val delRetador = resultados.document(duelo.retador).get().await().takeIf { it.exists() }?.let(::aResultado)
        val delRetado = resultados.document(duelo.retado).get().await().takeIf { it.exists() }?.let(::aResultado)
        duelos.document(duelo.id).update(cierre(duelo, ReglasDuelo.ganador(delRetador, delRetado))).await()
        Nube.uid?.let { RankingNube().sumarTrofeos(duelo.id, it) }
    }

    /**
     * Cierra el duelo cuando un jugador pasó 20 s sin señal (T-81, SRS 3.2.4): gana el que seguía
     * conectado, o se cancela si los dos se desconectaron. Las reglas lo comprueban con la hora del
     * servidor; si todavía no toca, la escritura se rechaza y se vuelve a intentar en el siguiente pulso.
     */
    suspend fun cerrarPorSenal(duelo: Duelo, ahoraMs: Long = System.currentTimeMillis()) {
        val ref = duelos.document(duelo.id)
        fun latido(uid: String) = suspend {
            ref.collection(Colecciones.VIVO).document(uid).get().await()
                .getTimestamp("latido")?.toDate()?.time ?: duelo.actualizadoEnMs
        }
        fun completo(uid: String) = suspend {
            ref.collection(Colecciones.RESULTADOS).document(uid).get().await().getBoolean("completada") == true
        }
        val desenlace = ReglasDesconexion.desenlace(
            latido(duelo.retador)(), latido(duelo.retado)(),
            completo(duelo.retador)(), completo(duelo.retado)(), ahoraMs
        ) ?: return
        val cambios = mutableMapOf<String, Any>(
            "motivo" to MotivoDuelo.SIN_SENAL.clave,
            "actualizadoEn" to FieldValue.serverTimestamp()
        )
        when (desenlace) {
            Desenlace.CANCELADO -> cambios["estado"] = EstadoDuelo.CANCELADO.clave
            Desenlace.GANA_RETADOR, Desenlace.GANA_RETADO -> {
                cambios["estado"] = EstadoDuelo.FINALIZADO.clave
                cambios["ganador"] = if (desenlace == Desenlace.GANA_RETADOR) duelo.retador else duelo.retado
            }
        }
        ref.update(cambios).await()
        if (desenlace != Desenlace.CANCELADO) Nube.uid?.let { RankingNube().sumarTrofeos(duelo.id, it) }
    }

    /** «Abandonar duelo» (RF-29): gana el rival de inmediato. */
    suspend fun abandonar(duelo: Duelo, uid: String) {
        val rival = if (uid == duelo.retador) duelo.retado else duelo.retador
        duelos.document(duelo.id).update(
            mapOf(
                "estado" to EstadoDuelo.FINALIZADO.clave,
                "motivo" to MotivoDuelo.ABANDONO.clave,
                "ganador" to rival,
                "actualizadoEn" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    private fun cierre(duelo: Duelo, ganador: Actor?): Map<String, Any> = mapOf(
        "estado" to EstadoDuelo.FINALIZADO.clave,
        "motivo" to (if (ganador == null) MotivoDuelo.EMPATE else MotivoDuelo.VICTORIA).clave,
        "ganador" to ReglasDuelo.claveGanador(duelo, ganador),
        "actualizadoEn" to FieldValue.serverTimestamp()
    )

    private fun aResultado(c: Map<String, Any>) = ResultadoDuelo(
        completado = c["completada"] == true,
        tiempoMs = (c["tiempoMs"] as Number).toLong(),
        movimientos = (c["movimientos"] as Number).toInt(),
        piezasEnSuLugar = 0,
        puntos = (c["puntos"] as Number).toInt()
    )

    private fun aResultado(d: DocumentSnapshot) = aResultado(d.data.orEmpty())
}

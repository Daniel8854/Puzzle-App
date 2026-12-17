package co.edu.univalle.puzzle.datos.ranking

import co.edu.univalle.puzzle.datos.nube.Nube
import co.edu.univalle.puzzle.datos.nube.Nube.Colecciones
import co.edu.univalle.puzzle.dominio.duelo.Duelo
import co.edu.univalle.puzzle.dominio.duelo.EstadoDuelo
import co.edu.univalle.puzzle.dominio.duelo.TrofeosDuelo
import co.edu.univalle.puzzle.dominio.partidas.PartidaNube
import co.edu.univalle.puzzle.dominio.ranking.Clasificacion
import co.edu.univalle.puzzle.dominio.ranking.FilaRanking
import co.edu.univalle.puzzle.dominio.ranking.Posicion
import co.edu.univalle.puzzle.dominio.ranking.Temporada
import co.edu.univalle.puzzle.dominio.ranking.TotalTemporada
import com.google.firebase.firestore.DocumentSnapshot
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.Query
import kotlinx.coroutines.tasks.await

/**
 * Sube las partidas y los trofeos al ranking de la temporada (T-79, T-83). Cada suma va en la misma
 * transacción que crea la partida o la marca del duelo, como piden las reglas de Firestore.
 */
class RankingNube {

    companion object {
        /** Los trofeos se suman aunque se cierre la pantalla. */
        private val escopo = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        fun trofeosEnSegundoPlano(dueloId: String, uid: String) {
            escopo.launch { runCatching { RankingNube().sumarTrofeos(dueloId, uid) } }
        }
    }
    private val db get() = Nube.firestore

    private fun totalDe(temporada: String, uid: String) =
        db.collection(Colecciones.TEMPORADAS).document(temporada).collection(Colecciones.JUGADORES).document(uid)

    /** Sube la partida y suma sus puntos a su temporada. Si ya estaba subida, no hace nada. */
    suspend fun subir(p: PartidaNube) {
        val partida = db.collection(Colecciones.PARTIDAS).document(p.id)
        val total = totalDe(p.temporada, p.uid)
        db.runTransaction { tx ->
            if (tx.get(partida).exists()) return@runTransaction
            val nuevo = leer(tx.get(total)).conPartida(p.puntos)
            tx.set(partida, p.campos() + ("subidaEn" to FieldValue.serverTimestamp()))
            tx.set(total, campos(p.uid, nuevo, TotalTemporada.origenPartida(p.id)))
        }.await()
    }

    /** Suma los trofeos de un duelo terminado (SRS 3.2.4) a la temporada en que terminó. Una sola vez. */
    suspend fun sumarTrofeos(dueloId: String, uid: String) {
        val ref = db.collection(Colecciones.DUELOS).document(dueloId)
        db.runTransaction { tx ->
            val d = tx.get(ref)
            if (d.getString("estado") != EstadoDuelo.FINALIZADO.clave) return@runTransaction
            val terminoMs = d.getTimestamp("actualizadoEn")?.toDate()?.time ?: return@runTransaction
            val temporada = Temporada.clave(terminoMs)
            val total = totalDe(temporada, uid)
            val marca = total.collection(Colecciones.CONTADOS).document(dueloId)
            if (tx.get(marca).exists()) return@runTransaction
            val duelo = Duelo(
                dueloId, d.getString("retador").orEmpty(), d.getString("retado").orEmpty(), EstadoDuelo.FINALIZADO,
                0, "", 0, terminoMs, ganador = d.getString("ganador")
            )
            // Una derrota suma 0: no se escribe nada y no cambia quién llegó primero al total.
            val trofeos = TrofeosDuelo.para(uid, duelo)
            if (trofeos == 0) return@runTransaction
            val nuevo = leer(tx.get(total)).conDuelo(trofeos)
            tx.set(total, campos(uid, nuevo, TotalTemporada.origenDuelo(dueloId)))
            tx.set(marca, mapOf("uid" to uid))
        }.await()
    }

    /**
     * Tabla de una temporada ordenada como pide SRS 3.2.6: por puntos (Global) o por trofeos (Duelos
     * VS) y, con el mismo total, quien llegó primero. Con [Temporada.anterior] se lee la archivada (T-56).
     */
    suspend fun tabla(temporada: String, porTrofeos: Boolean, limite: Long = 100): List<Posicion> {
        val campo = if (porTrofeos) "trofeos" else "puntos"
        val filas = db.collection(Colecciones.TEMPORADAS).document(temporada).collection(Colecciones.JUGADORES)
            .orderBy(campo, Query.Direction.DESCENDING)
            .orderBy("alcanzadoEn", Query.Direction.ASCENDING)
            .limit(limite)
            .get().await().documents
            .map { d ->
                FilaRanking(
                    d.getString("uid") ?: d.id,
                    d.getLong(campo)?.toInt() ?: 0,
                    d.getTimestamp("alcanzadoEn")?.toDate()?.time ?: 0
                )
            }
        return Clasificacion.ordenar(filas)
    }

    private fun leer(d: DocumentSnapshot) = TotalTemporada(
        puntos = d.getLong("puntos")?.toInt() ?: 0,
        trofeos = d.getLong("trofeos")?.toInt() ?: 0
    )

    private fun campos(uid: String, t: TotalTemporada, origen: String): Map<String, Any> = mapOf(
        "uid" to uid, "puntos" to t.puntos, "trofeos" to t.trofeos, "origen" to origen,
        "alcanzadoEn" to FieldValue.serverTimestamp()
    )
}

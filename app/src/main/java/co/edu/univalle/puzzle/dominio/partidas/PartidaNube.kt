package co.edu.univalle.puzzle.dominio.partidas

import co.edu.univalle.puzzle.dominio.ranking.Temporada
import co.edu.univalle.puzzle.motor.Dificultad
import co.edu.univalle.puzzle.motor.MotivoInvalida
import co.edu.univalle.puzzle.motor.Partida
import co.edu.univalle.puzzle.motor.Pistas
import co.edu.univalle.puzzle.motor.Puntaje
import co.edu.univalle.puzzle.motor.Reproduccion
import co.edu.univalle.puzzle.motor.Veredicto

/**
 * Partida que se sube a «partidas/{uid}_{jugadaEn}» para el ranking (T-79, RNF-16).
 * Con el plan Spark no hay servidor que la reproduzca: la app la reproduce antes de subirla y las
 * reglas de Firestore revisan los mismos datos (fórmula, tiempo mínimo, límite, pistas y temporada).
 */
data class PartidaNube(
    val uid: String,
    val modo: String,
    val dificultad: Int,
    val imagenId: String,
    val semilla: Long,
    val registro: String,
    val movimientos: Int,
    val tiempoMs: Long,
    val pistas: Int,
    val puntos: Int,
    /** Cuándo se jugó (ms): define la temporada (RF-44). */
    val jugadaEn: Long
) {
    val id: String get() = "${uid}_$jugadaEn"
    val temporada: String get() = Temporada.clave(jugadaEn)

    /** Campos tal como se guardan en Firestore; «subidaEn» lo pone el servidor. */
    fun campos(): Map<String, Any> = mapOf(
        "uid" to uid, "modo" to modo, "dificultad" to dificultad, "imagenId" to imagenId,
        "semilla" to semilla, "registro" to registro, "movimientos" to movimientos, "tiempoMs" to tiempoMs,
        "pistas" to pistas, "puntos" to puntos, "temporada" to temporada, "jugadaEn" to jugadaEn
    )
}

/** Por qué una partida no se sube al ranking. */
enum class NoSube {
    /** Partidas del invitado, con fotos propias o sin completar: no cuentan (SRS 3.2.6). */
    NO_CUENTA,
    /** La reproducción no coincide con lo que dice el resultado. */
    INVALIDA
}

sealed interface Validacion {
    data class Lista(val partida: PartidaNube) : Validacion
    data class Rechazada(val motivo: NoSube, val detalle: MotivoInvalida? = null) : Validacion
}

object ValidacionPartida {
    val MODOS = setOf("clasico", "contrarreloj")

    /**
     * Reproduce la partida desde su semilla y revisa que todo cuadre antes de subirla (RNF-16).
     * Los puntos se recalculan aquí: nunca se confía en el número guardado.
     */
    fun validar(
        uid: String?,
        modo: String,
        dificultad: Int,
        imagenId: String,
        completada: Boolean,
        semilla: Long,
        registro: String,
        movimientos: Int,
        tiempoMs: Long,
        pistas: Int,
        jugadaEn: Long
    ): Validacion {
        if (uid == null || !completada || imagenId.isBlank() || imagenId.startsWith("foto:") || modo !in MODOS) {
            return Validacion.Rechazada(NoSube.NO_CUENTA)
        }
        val nivel = Dificultad.entries.firstOrNull { it.tamano == dificultad } ?: return Validacion.Rechazada(NoSube.INVALIDA)
        if (pistas !in 0..Pistas.maximo(dificultad)) return Validacion.Rechazada(NoSube.INVALIDA)
        val limite = if (modo == "contrarreloj") Partida.limiteContrarreloj(nivel) else null
        return when (val v = Reproduccion.reproducir(dificultad, semilla, registro, tiempoMs, limite)) {
            is Veredicto.Invalida -> Validacion.Rechazada(NoSube.INVALIDA, v.motivo)
            is Veredicto.Valida -> {
                val r = v.partida
                if (!r.completada || r.movimientos != movimientos) {
                    Validacion.Rechazada(NoSube.INVALIDA)
                } else {
                    val puntos = Puntaje.calcular(dificultad, completada = true, tiempoMs = tiempoMs, movimientos = movimientos, pistas = pistas)
                    Validacion.Lista(PartidaNube(uid, modo, dificultad, imagenId, semilla, registro, movimientos, tiempoMs, pistas, puntos, jugadaEn))
                }
            }
        }
    }
}

package co.edu.univalle.puzzle.dominio.ranking

import java.time.Instant
import java.time.ZoneOffset

/**
 * Temporadas mensuales del ranking (RF-44). Se cuentan en hora de Colombia (UTC−5, sin horario de
 * verano), igual que las reglas de Firestore, que restan 5 horas a la hora del servidor.
 */
object Temporada {
    val ZONA: ZoneOffset = ZoneOffset.ofHours(-5)

    /** Temporada de un instante: «AAAA-MM». */
    fun clave(ms: Long): String {
        val fecha = Instant.ofEpochMilli(ms).atOffset(ZONA)
        return "%04d-%02d".format(fecha.year, fecha.monthValue)
    }
}

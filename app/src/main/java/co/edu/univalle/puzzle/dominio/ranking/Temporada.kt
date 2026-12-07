package co.edu.univalle.puzzle.dominio.ranking

import java.time.Instant
import java.time.YearMonth
import java.time.ZoneOffset

/**
 * Temporadas mensuales del ranking (RF-44). Se cuentan en hora de Colombia (UTC−5, sin horario de
 * verano), igual que las reglas de Firestore, que restan 5 horas a la hora del servidor.
 *
 * T-56: la temporada cierra el último día del mes a las 23:59:59 de Colombia. Desde ese momento las
 * reglas no dejan sumar nada a ese mes: sus totales quedan archivados como «temporada anterior» y la
 * nueva empieza en 0, porque cada mes tiene sus propios documentos.
 */
object Temporada {
    val ZONA: ZoneOffset = ZoneOffset.ofHours(-5)

    private val MESES = listOf(
        "Enero", "Febrero", "Marzo", "Abril", "Mayo", "Junio",
        "Julio", "Agosto", "Septiembre", "Octubre", "Noviembre", "Diciembre"
    )

    /** Temporada de un instante: «AAAA-MM». */
    fun clave(ms: Long): String {
        val fecha = Instant.ofEpochMilli(ms).atOffset(ZONA)
        return "%04d-%02d".format(fecha.year, fecha.monthValue)
    }

    private fun mes(clave: String): YearMonth = YearMonth.parse(clave)

    /** La temporada anterior: la que ya cerró y se consulta archivada. */
    fun anterior(clave: String): String = mes(clave).minusMonths(1).toString()

    /** Primer instante (ms) de la temporada siguiente: ahí cierra esta. */
    fun cierreMs(clave: String): Long =
        mes(clave).plusMonths(1).atDay(1).atStartOfDay().toInstant(ZONA).toEpochMilli()

    /** Cuánto falta para que cierre la temporada actual. */
    fun restanteMs(ahoraMs: Long): Long = cierreMs(clave(ahoraMs)) - ahoraMs

    /** «Diciembre 2025». */
    fun nombre(clave: String): String = mes(clave).let { "${MESES[it.monthValue - 1]} ${it.year}" }

    /** «Cierra en 3 días» o «Cierra en 5 h» para el ranking. */
    fun textoCierre(ahoraMs: Long): String {
        val horas = restanteMs(ahoraMs) / 3_600_000
        return when {
            horas >= 48 -> "Cierra en ${horas / 24} días"
            horas >= 1 -> "Cierra en $horas h"
            else -> "Cierra en menos de 1 h"
        }
    }
}

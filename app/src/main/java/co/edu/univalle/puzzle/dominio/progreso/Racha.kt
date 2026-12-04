package co.edu.univalle.puzzle.dominio.progreso

import co.edu.univalle.puzzle.dominio.ranking.Temporada
import java.time.Instant
import java.time.LocalDate

/**
 * Racha de días seguidos jugando (T-33, RF-22). Completar al menos una partida en un día suma 1;
 * si pasa un día calendario completo sin partidas completadas, vuelve a 0. Los días se cuentan en
 * hora de Colombia, igual que las temporadas.
 *
 * Hoy todavía no cuenta como día perdido: si jugaste ayer y aún no juegas hoy, la racha sigue.
 */
object Racha {
    /** Días para el logro «Constante» (SRS 3.2.7). */
    const val DIAS_CONSTANTE = 7

    fun dia(ms: Long): LocalDate = Instant.ofEpochMilli(ms).atOffset(Temporada.ZONA).toLocalDate()

    /** Días seguidos con partidas completadas hasta hoy, a partir de la fecha de cada partida completada. */
    fun dias(fechasCompletadas: List<Long>, ahoraMs: Long): Int {
        val jugados = fechasCompletadas.map(::dia).toSet()
        val hoy = dia(ahoraMs)
        var dia = if (hoy in jugados) hoy else hoy.minusDays(1)
        var racha = 0
        while (dia in jugados) {
            racha++
            dia = dia.minusDays(1)
        }
        return racha
    }

    /** Si ya jugó hoy: la racha de hoy está asegurada. */
    fun jugoHoy(fechasCompletadas: List<Long>, ahoraMs: Long): Boolean =
        fechasCompletadas.any { dia(it) == dia(ahoraMs) }

    /** Texto de Inicio: «🔥 3 días seguidos» o la invitación a empezarla. */
    fun texto(dias: Int): String = when (dias) {
        0 -> "Completa un puzzle hoy para empezar tu racha"
        1 -> "🔥 1 día seguido"
        else -> "🔥 $dias días seguidos"
    }
}

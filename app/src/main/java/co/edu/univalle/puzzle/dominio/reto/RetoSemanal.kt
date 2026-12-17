package co.edu.univalle.puzzle.dominio.reto

import co.edu.univalle.puzzle.dominio.ranking.Temporada
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
import kotlin.random.Random

/**
 * Reto semanal: el mismo puzzle para todos, de lunes a domingo en hora de Colombia (como las temporadas).
 *
 * No necesita servidor: cada teléfono saca de la fecha del lunes la misma semilla, el mismo tamaño (6×6 o
 * 7×7, más grandes que los de los otros modos) y el mismo tema para buscar la imagen. Se juega en modo Clásico.
 * No suma al ranking del mes: las reglas de Firestore solo aceptan partidas de 3×3 a 5×5.
 */
data class RetoSemanal(val lunes: LocalDate) {

    private val semana: Long get() = Math.floorDiv(lunes.toEpochDay(), 7L)

    /** Semilla de la mezcla: igual para todos y distinta cada semana. Nunca es 0. */
    val semilla: Long get() = lunes.toEpochDay() * 1_000_003L + 7_919L

    /** 6×6 o 7×7, al azar según la semana: a todos les sale el mismo. */
    val tamano: Int get() = TAMANOS[Random(semilla).nextInt(TAMANOS.size)]

    /** Tema con el que se busca la imagen de la semana en la API. */
    val tema: String get() = TEMAS[Math.floorMod(semana, TEMAS.size.toLong()).toInt()]

    /**
     * Sortea la imagen entre los [ids] que devolvió la API. Cada id saca un número que depende de la semana y
     * gana el menor, así el orden de los resultados no importa y, aunque la API agregue o quite algunas
     * imágenes durante la semana, casi siempre gana la misma en todos los teléfonos.
     */
    fun sortear(ids: Collection<String>): String? = ids.minWithOrNull(compareBy({ numeroDe(it) }, { it }))

    private fun numeroDe(id: String): Long {
        var h = semilla
        for (c in id) h = (h xor c.code.toLong()) * 1_099_511_628_211L
        h = (h xor (h ushr 30)) * -4_658_895_280_553_007_687L
        return h xor (h ushr 31)
    }

    /** Imagen para jugar sin conexión: una de las [incluidas] en la app. null si no hay ninguna. */
    fun respaldo(incluidas: List<String>): String? {
        if (incluidas.isEmpty()) return null
        return incluidas.sorted()[Math.floorMod(semana, incluidas.size.toLong()).toInt()]
    }

    /** «Termina hoy», «Queda 1 día» o «Quedan 4 días». */
    fun textoCierre(ahoraMs: Long): String =
        when (val dias = ChronoUnit.DAYS.between(dia(ahoraMs), lunes.plusDays(6))) {
            in Long.MIN_VALUE..0L -> "Termina hoy"
            1L -> "Queda 1 día"
            else -> "Quedan $dias días"
        }

    companion object {
        val TAMANOS = listOf(6, 7)
        private val TEMAS = listOf("animales", "paisaje", "ciudad", "comida", "arte", "espacio", "playa", "naturaleza", "montañas")

        private fun dia(ms: Long): LocalDate = Instant.ofEpochMilli(ms).atOffset(Temporada.ZONA).toLocalDate()

        /** El reto de la semana en que cae [ahoraMs]. */
        fun de(ahoraMs: Long): RetoSemanal =
            RetoSemanal(dia(ahoraMs).with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)))
    }
}

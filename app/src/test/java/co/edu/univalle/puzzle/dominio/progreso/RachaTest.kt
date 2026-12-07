package co.edu.univalle.puzzle.dominio.progreso

import co.edu.univalle.puzzle.dominio.ranking.Temporada
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime

/** T-33 (RF-22): racha de días seguidos con partidas completadas, en hora de Colombia. */
class RachaTest {

    /** Instante de una hora de Colombia. */
    private fun col(dia: Int, hora: Int, mes: Int = 12) =
        LocalDateTime.of(2026, mes, dia, hora, 0).toInstant(Temporada.ZONA).toEpochMilli()

    @Test
    fun `sin partidas la racha es 0`() {
        assertEquals(0, Racha.dias(emptyList(), col(5, 10)))
    }

    @Test
    fun `una partida hoy cuenta 1 y varias el mismo dia siguen siendo 1`() {
        assertEquals(1, Racha.dias(listOf(col(5, 9)), col(5, 20)))
        assertEquals(1, Racha.dias(listOf(col(5, 9), col(5, 11), col(5, 19)), col(5, 20)))
    }

    @Test
    fun `dias seguidos suman uno por dia`() {
        val fechas = listOf(col(1, 8), col(2, 22), col(3, 7), col(4, 12), col(5, 9))
        assertEquals(5, Racha.dias(fechas, col(5, 23)))
    }

    @Test
    fun `si jugaste ayer y aun no hoy la racha sigue`() {
        val fechas = listOf(col(3, 8), col(4, 21))
        assertEquals(2, Racha.dias(fechas, col(5, 8)))
        assertFalse(Racha.jugoHoy(fechas, col(5, 8)))
    }

    @Test
    fun `si pasa un dia entero sin jugar vuelve a 0`() {
        val fechas = listOf(col(1, 8), col(2, 8), col(3, 8))
        assertEquals(0, Racha.dias(fechas, col(5, 8)))
    }

    @Test
    fun `un hueco corta la racha aunque antes hubiera mas dias`() {
        val fechas = listOf(col(1, 8), col(2, 8), col(4, 8), col(5, 8))
        assertEquals(2, Racha.dias(fechas, col(5, 18)))
    }

    @Test
    fun `el dia cambia a medianoche de Colombia y no de UTC`() {
        // 23:30 del 4 en Colombia ya es el 5 en UTC, pero cuenta como día 4.
        val fechas = listOf(col(4, 23) + 30 * 60_000)
        assertEquals(1, Racha.dias(fechas, col(5, 1)))
        assertTrue(Racha.jugoHoy(fechas, col(4, 23) + 50 * 60_000))
        assertFalse(Racha.jugoHoy(fechas, col(5, 0) + 60_000))
    }

    @Test
    fun `la racha cruza el cambio de mes`() {
        val fechas = listOf(col(29, 9, mes = 11), col(30, 9, mes = 11), col(1, 9), col(2, 9))
        assertEquals(4, Racha.dias(fechas, col(2, 10)))
    }

    @Test
    fun `textos de Inicio`() {
        assertEquals("Completa un puzzle hoy para empezar tu racha", Racha.texto(0))
        assertEquals("🔥 1 día seguido", Racha.texto(1))
        assertEquals("🔥 7 días seguidos", Racha.texto(Racha.DIAS_CONSTANTE))
    }
}

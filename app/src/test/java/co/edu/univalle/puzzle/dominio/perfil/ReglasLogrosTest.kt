package co.edu.univalle.puzzle.dominio.perfil

import co.edu.univalle.puzzle.motor.FinPartida
import co.edu.univalle.puzzle.motor.ResultadoPartida
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-59 (RF-46): catálogo de logros de SRS 3.2.7. */
class ReglasLogrosTest {
    private fun completa(tiempoMs: Long, pistas: Int = 0, total: Int = 8) =
        ResultadoPartida(FinPartida.COMPLETADA, 30, tiempoMs, total, total, pistas)

    @Test
    fun `la primera partida completada da Primer paso`() {
        val l = ReglasLogros.porPartida("clasico", 4, completa(90_000, pistas = 1), racha = 1)
        assertEquals(setOf(Logro.PRIMER_PASO), l)
    }

    @Test
    fun `un 3x3 en menos de 60 s da Relampago`() {
        assertTrue(Logro.RELAMPAGO in ReglasLogros.porPartida("clasico", 3, completa(59_999), 1))
        assertTrue(Logro.RELAMPAGO !in ReglasLogros.porPartida("clasico", 3, completa(60_000), 1))
        assertTrue(Logro.RELAMPAGO !in ReglasLogros.porPartida("clasico", 4, completa(30_000), 1))
    }

    @Test
    fun `4x4 sin pistas, 5x5 y contrarreloj completado`() {
        assertTrue(Logro.SIN_AYUDA in ReglasLogros.porPartida("clasico", 4, completa(200_000), 1))
        assertTrue(Logro.SIN_AYUDA !in ReglasLogros.porPartida("clasico", 4, completa(200_000, pistas = 1), 1))
        assertTrue(Logro.GRAN_RETO in ReglasLogros.porPartida("clasico", 5, completa(400_000, total = 24), 1))
        assertTrue(Logro.CONTRA_EL_RELOJ in ReglasLogros.porPartida("contrarreloj", 3, completa(80_000), 1))
    }

    @Test
    fun `si se agota el tiempo no hay logros de partida`() {
        val agotada = ResultadoPartida(FinPartida.TIEMPO_AGOTADO, 40, 90_000, 5, 8)
        assertEquals(emptySet<Logro>(), ReglasLogros.porPartida("contrarreloj", 3, agotada, 1))
    }

    @Test
    fun `7 dias seguidos dan Constante`() {
        assertTrue(Logro.CONSTANTE !in ReglasLogros.porPartida("clasico", 3, completa(90_000), 6))
        assertTrue(Logro.CONSTANTE in ReglasLogros.porPartida("clasico", 3, completa(90_000), 7))
    }

    @Test
    fun `logros de duelo por victorias`() {
        assertEquals(emptySet<Logro>(), ReglasLogros.porVictorias(0))
        assertEquals(setOf(Logro.PRIMERA_VICTORIA), ReglasLogros.porVictorias(1))
        assertEquals(setOf(Logro.PRIMERA_VICTORIA, Logro.RIVAL_TEMIBLE), ReglasLogros.porVictorias(10))
    }

    @Test
    fun `repetir la condicion no lo otorga de nuevo`() {
        val cumplidos = setOf(Logro.PRIMER_PASO, Logro.RELAMPAGO)
        assertEquals(listOf(Logro.RELAMPAGO), ReglasLogros.nuevos(cumplidos, setOf("primer_paso")))
        assertEquals(emptyList<Logro>(), ReglasLogros.nuevos(cumplidos, setOf("primer_paso", "relampago")))
    }

    @Test
    fun `el catalogo tiene los 8 logros del SRS con id unico`() {
        assertEquals(8, Logro.entries.size)
        assertEquals(8, Logro.entries.map { it.id }.toSet().size)
        Logro.entries.forEach { assertEquals(it, Logro.desde(it.id)) }
    }
}

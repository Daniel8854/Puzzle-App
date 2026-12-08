package co.edu.univalle.puzzle.dominio.duelo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** T-81 (RF-29, SRS 3.2.4): quién gana o si se cancela cuando alguien pierde la señal. */
class ReglasDesconexionTest {
    private fun desenlace(a: Long, b: Long, ca: Boolean = false, cb: Boolean = false, ahora: Long) =
        ReglasDesconexion.desenlace(a, b, ca, cb, ahora)

    @Test
    fun `con los dos conectados el duelo sigue`() {
        assertNull(desenlace(100_000, 99_000, ahora = 101_000))
    }

    @Test
    fun `antes de 20 s sin senal no pasa nada`() {
        assertNull(desenlace(80_000, 100_000, ahora = 100_000))
    }

    @Test
    fun `quien pasa 20 s sin senal pierde si el otro seguia conectado`() {
        assertEquals(Desenlace.GANA_RETADO, desenlace(80_000, 100_000, ahora = 100_001))
        assertEquals(Desenlace.GANA_RETADOR, desenlace(100_000, 80_000, ahora = 100_001))
    }

    @Test
    fun `si los dos se desconectaron a la vez se cancela sin ganador`() {
        assertEquals(Desenlace.CANCELADO, desenlace(80_000, 82_000, ahora = 110_000))
    }

    @Test
    fun `quien ya completo no abandona por perder la senal y gana si el otro se va`() {
        assertNull(desenlace(10_000, 100_000, ca = true, ahora = 100_001))
        assertEquals(Desenlace.GANA_RETADOR, desenlace(10_000, 20_000, ca = true, ahora = 100_000))
    }
}

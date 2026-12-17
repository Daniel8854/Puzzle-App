package co.edu.univalle.puzzle.dominio.duelo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-40 (RNF-12, SRS 3.2.4): señal cada 2 s, sin señal a los 5 s y abandono tras 15 s más. */
class SenalDeVidaTest {

    @Test
    fun `con senal reciente esta conectado`() {
        assertEquals(Conexion.CONECTADO, SenalDeVida.estado(10_000, 10_000).conexion)
        assertEquals(Conexion.CONECTADO, SenalDeVida.estado(10_000, 14_999).conexion)
    }

    @Test
    fun `a los 5 s sin senal empieza la ventana de 15 s`() {
        val e = SenalDeVida.estado(10_000, 15_000)
        assertEquals(Conexion.SIN_SENAL, e.conexion)
        assertEquals(15_000, e.restanteMs)
        assertEquals(15, e.restanteS)
        val luego = SenalDeVida.estado(10_000, 24_500)
        assertEquals(5_500, luego.restanteMs)
        assertEquals(6, luego.restanteS)
    }

    @Test
    fun `a los 20 s sin senal es abandono`() {
        assertEquals(Conexion.SIN_SENAL, SenalDeVida.estado(10_000, 29_999).conexion)
        assertEquals(Conexion.VENCIDA, SenalDeVida.estado(10_000, 30_000).conexion)
        assertEquals(20_000, SenalDeVida.ABANDONO_MS)
    }

    @Test
    fun `si vuelve la senal antes de vencer vuelve a estar conectado`() {
        assertEquals(Conexion.SIN_SENAL, SenalDeVida.estado(10_000, 20_000).conexion)
        assertEquals(Conexion.CONECTADO, SenalDeVida.estado(21_000, 22_000).conexion)
    }

    @Test
    fun `se late cada 2 s`() {
        assertFalse(SenalDeVida.tocaLatido(1_000, 2_999))
        assertTrue(SenalDeVida.tocaLatido(1_000, 3_000))
    }
}

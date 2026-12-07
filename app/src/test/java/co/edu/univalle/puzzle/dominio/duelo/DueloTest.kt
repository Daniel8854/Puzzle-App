package co.edu.univalle.puzzle.dominio.duelo

import co.edu.univalle.puzzle.dominio.duelo.EstadoDuelo.CANCELADO
import co.edu.univalle.puzzle.dominio.duelo.EstadoDuelo.EN_CURSO
import co.edu.univalle.puzzle.dominio.duelo.EstadoDuelo.ESPERANDO
import co.edu.univalle.puzzle.dominio.duelo.EstadoDuelo.FINALIZADO
import co.edu.univalle.puzzle.dominio.duelo.EstadoDuelo.SALA
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DueloTest {

    private fun duelo(estado: EstadoDuelo, actualizado: Long = 0) =
        Duelo("d", "r", "t", estado, 4, "img", 7, actualizado)

    private fun r(completado: Boolean, tiempo: Long = 0, movimientos: Int = 0, piezas: Int = 0, puntos: Int = 0) =
        ResultadoDuelo(completado, tiempo, movimientos, piezas, puntos)

    @Test
    fun `camino normal del duelo`() {
        assertTrue(ReglasDuelo.permitida(ESPERANDO, SALA, Actor.RETADO))
        assertTrue(ReglasDuelo.permitida(SALA, EN_CURSO, Actor.RETADOR))
        assertTrue(ReglasDuelo.permitida(EN_CURSO, FINALIZADO, Actor.RETADOR))
    }

    @Test
    fun `solo el retado acepta y cualquiera de los dos finaliza con plan Spark`() {
        assertFalse(ReglasDuelo.permitida(ESPERANDO, SALA, Actor.RETADOR))
        assertTrue(ReglasDuelo.permitida(EN_CURSO, FINALIZADO, Actor.RETADOR))
        assertTrue(ReglasDuelo.permitida(EN_CURSO, FINALIZADO, Actor.RETADO))
        assertFalse(ReglasDuelo.permitida(EN_CURSO, FINALIZADO, Actor.SERVIDOR))
    }

    @Test
    fun `rechazar, cancelar o vencer lleva a cancelado`() {
        assertTrue(ReglasDuelo.permitida(ESPERANDO, CANCELADO, Actor.RETADO))
        assertTrue(ReglasDuelo.permitida(ESPERANDO, CANCELADO, Actor.RETADOR))
        assertTrue(ReglasDuelo.permitida(SALA, CANCELADO, Actor.SERVIDOR))
    }

    @Test
    fun `los estados finales no cambian y no se salta ningun paso`() {
        for (a in EstadoDuelo.entries) for (actor in Actor.entries) {
            assertFalse(ReglasDuelo.permitida(FINALIZADO, a, actor))
            assertFalse(ReglasDuelo.permitida(CANCELADO, a, actor))
        }
        assertFalse(ReglasDuelo.permitida(ESPERANDO, EN_CURSO, Actor.RETADO))
        assertFalse(ReglasDuelo.permitida(ESPERANDO, FINALIZADO, Actor.SERVIDOR))
        assertFalse(ReglasDuelo.permitida(SALA, ESPERANDO, Actor.RETADO))
        assertFalse(ReglasDuelo.permitida(EN_CURSO, CANCELADO, Actor.RETADOR))
    }

    @Test
    fun `sin respuesta en 2 minutos o 30 segundos en la sala se vence`() {
        assertNull(ReglasDuelo.vencido(duelo(ESPERANDO), 119_999))
        assertEquals(MotivoDuelo.SIN_RESPUESTA, ReglasDuelo.vencido(duelo(ESPERANDO), 120_000))
        assertNull(ReglasDuelo.vencido(duelo(SALA, 1_000), 30_999))
        assertEquals(MotivoDuelo.SALA_VENCIDA, ReglasDuelo.vencido(duelo(SALA, 1_000), 31_000))
        assertNull(ReglasDuelo.vencido(duelo(EN_CURSO), 10_000_000))
    }

    @Test
    fun `quien completa gana aunque tenga menos puntos`() {
        assertEquals(Actor.RETADO, ReglasDuelo.ganador(r(false, piezas = 14), r(true, 90_000, puntos = 100)))
        assertEquals(Actor.RETADOR, ReglasDuelo.ganador(r(true, 300_000, puntos = 5), null))
    }

    @Test
    fun `entre dos completos gana mas puntos y con los mismos puntos el menor tiempo`() {
        assertEquals(Actor.RETADO, ReglasDuelo.ganador(r(true, 60_000, 50, puntos = 1800), r(true, 61_000, 30, puntos = 1810)))
        assertEquals(Actor.RETADOR, ReglasDuelo.ganador(r(true, 60_000, 50, puntos = 1800), r(true, 61_000, 30, puntos = 1800)))
        assertNull(ReglasDuelo.ganador(r(true, 60_000, 40, puntos = 1800), r(true, 60_000, 30, puntos = 1800)))
    }

    @Test
    fun `si nadie completa es empate aunque uno tenga mas piezas`() {
        assertNull(ReglasDuelo.ganador(r(false, piezas = 10), r(false, piezas = 8)))
        assertNull(ReglasDuelo.ganador(null, null))
    }

    @Test
    fun `trofeos victoria 30, empate 10, derrota 0 y cancelado nada`() {
        val fin = duelo(EN_CURSO).copy(estado = FINALIZADO, ganador = "ana")
        assertEquals(30, TrofeosDuelo.para("ana", fin))
        assertEquals(0, TrofeosDuelo.para("luis", fin))
        assertEquals(10, TrofeosDuelo.para("luis", fin.copy(ganador = ReglasDuelo.EMPATE)))
        assertEquals(0, TrofeosDuelo.para("ana", fin.copy(estado = CANCELADO)))
    }

    @Test
    fun `sin el resultado del rival se cierra solo pasado el limite y el margen`() {
        val d = duelo(EN_CURSO)
        assertFalse(ReglasDuelo.tiempoAgotado(d, d.actualizadoEnMs + 360_000 + 15_000, 360_000))
        assertTrue(ReglasDuelo.tiempoAgotado(d, d.actualizadoEnMs + 360_000 + 15_001, 360_000))
        assertEquals(d.retador, ReglasDuelo.claveGanador(d, Actor.RETADOR))
        assertEquals("empate", ReglasDuelo.claveGanador(d, null))
    }

    @Test
    fun `quien abandona pierde`() {
        assertEquals(Actor.RETADO, ReglasDuelo.ganadorPorAbandono(Actor.RETADOR))
    }

    @Test
    fun `las claves se leen de vuelta`() {
        for (e in EstadoDuelo.entries) assertEquals(e, EstadoDuelo.desde(e.clave))
        assertTrue(FINALIZADO.esFinal && CANCELADO.esFinal && !SALA.esFinal)
    }
}

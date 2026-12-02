package co.edu.univalle.puzzle.motor

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PuntajeTest {

    @Test
    fun `ejemplo del SRS - 3x3 en 90 s con 60 movimientos y 1 pista da 695`() {
        assertEquals(695, Puntaje.calcular(3, completada = true, tiempoMs = 90_000, movimientos = 60, pistas = 1))
    }

    @Test
    fun `cada dificultad usa sus coeficientes`() {
        // 4×4: 2000 − 72 − 1,5·48 = 1856
        assertEquals(1856, Puntaje.calcular(4, true, 72_000, 48, 0))
        // 5×5: 3000 − 0,5·300 − 200 − 2·150 = 2350
        assertEquals(2350, Puntaje.calcular(5, true, 300_000, 200, 2))
    }

    @Test
    fun `se redondea hacia abajo y nunca es negativo`() {
        // 1000 − 1,5·0,5 − 2 = 997,25 → 997
        assertEquals(997, Puntaje.calcular(3, true, 500, 1, 0))
        assertEquals(0, Puntaje.calcular(3, true, 3_600_000, 900, 2))
    }

    @Test
    fun `una partida no completada vale 0`() {
        assertEquals(0, Puntaje.calcular(3, completada = false, tiempoMs = 10_000, movimientos = 5, pistas = 0))
        val agotado = ResultadoPartida(FinPartida.TIEMPO_AGOTADO, 40, 180_000, 6, 8)
        assertEquals(0, Puntaje.de(3, agotado))
    }

    @Test
    fun `el resultado de la partida lleva sus pistas al puntaje`() {
        val r = ResultadoPartida(FinPartida.COMPLETADA, 60, 90_000, 8, 8, pistas = 1)
        assertEquals(695, Puntaje.de(3, r))
    }

    @Test
    fun `record personal - el primero no es nuevo y despues solo si supera estrictamente`() {
        assertFalse(Puntaje.esNuevoRecord(null, 900))
        assertFalse(Puntaje.esNuevoRecord(900, 900))
        assertTrue(Puntaje.esNuevoRecord(900, 901))
    }
}

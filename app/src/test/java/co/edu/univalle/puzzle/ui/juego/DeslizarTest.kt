package co.edu.univalle.puzzle.ui.juego

import co.edu.univalle.puzzle.motor.Tablero
import co.edu.univalle.puzzle.motor.mover
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DeslizarTest {

    private val resuelto = Tablero.resuelto(3) // hueco en la esquina inferior derecha (posición 8)
    private val centro = resuelto.mover(7)!!.mover(4)!! // hueco en el centro (posición 4)

    @Test
    fun `cada pieza vecina se desliza hacia el hueco`() {
        assertEquals(Direccion.ABAJO, centro.direccionAlHueco(1))
        assertEquals(Direccion.DERECHA, centro.direccionAlHueco(3))
        assertEquals(Direccion.IZQUIERDA, centro.direccionAlHueco(5))
        assertEquals(Direccion.ARRIBA, centro.direccionAlHueco(7))
    }

    @Test
    fun `las piezas lejos del hueco y el hueco no se deslizan`() {
        for (posicion in listOf(0, 2, 4, 6, 8)) assertNull(centro.direccionAlHueco(posicion))
    }

    @Test
    fun `toda pieza con direccion es un movimiento legal`() {
        for (posicion in 0 until centro.totalCasillas) {
            if (centro.direccionAlHueco(posicion) != null) assertNotNull(centro.mover(posicion))
            else assertNull(centro.mover(posicion))
        }
    }

    @Test
    fun `la pieza sigue el dedo solo hacia el hueco y sin pasarse`() {
        assertEquals(40f, Direccion.DERECHA.avance(40f, 15f, 100f), 0f)
        assertEquals(40f, Direccion.ARRIBA.avance(15f, -40f, 100f), 0f)
        assertEquals(0f, Direccion.DERECHA.avance(-40f, 0f, 100f), 0f)
        assertEquals(0f, Direccion.DERECHA.avance(0f, 80f, 100f), 0f)
        assertEquals(100f, Direccion.ABAJO.avance(0f, 250f, 100f), 0f)
    }

    @Test
    fun `al soltar llega al hueco desde un cuarto de casilla`() {
        assertFalse(llegaAlHueco(24f, 100f))
        assertTrue(llegaAlHueco(25f, 100f))
    }
}

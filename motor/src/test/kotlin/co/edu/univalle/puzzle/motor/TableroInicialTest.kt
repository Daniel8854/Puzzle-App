package co.edu.univalle.puzzle.motor

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TableroInicialTest {

    @Test
    fun `1000 tableros iniciales por dificultad son validos (RF-09)`() {
        for (dificultad in Dificultad.entries) {
            for (semilla in 0L until 1000L) {
                val tablero = TableroInicial.generar(dificultad, semilla).tablero
                assertTrue(Mezcla.tieneSolucion(tablero))
                assertFalse(tablero.estaResuelto())
                assertTrue(tablero.piezasEnSuLugar() <= TableroInicial.piezasEnSuLugarPermitidas(dificultad.tamano))
            }
        }
    }

    @Test
    fun `la misma semilla da el mismo tablero en los dos telefonos (RF-25)`() {
        val uno = TableroInicial.generar(Dificultad.DIFICIL, 123L)
        val otro = TableroInicial.generar(Dificultad.DIFICIL, 123L)
        assertEquals(uno, otro)
        assertTrue(TableroInicial.coincide(5, 123L, otro.tablero.comoLista()))
        assertFalse(TableroInicial.coincide(5, 124L, otro.tablero.comoLista()))
    }

    @Test
    fun `deshacer el camino de la mezcla resuelve el tablero`() {
        val mezclado = TableroInicial.generar(Dificultad.MEDIO, 9L)
        var tablero = mezclado.tablero
        // Cada paso del camino movió una pieza hacia el hueco; la casilla vacía de antes es donde vuelve.
        val vacias = ArrayList<Int>()
        var recorrido = Tablero.resuelto(4)
        for (posicion in mezclado.camino) {
            vacias += recorrido.posicionVacia
            recorrido = recorrido.mover(posicion)!!
        }
        assertEquals(mezclado.tablero, recorrido)
        for (vacia in vacias.asReversed()) tablero = tablero.mover(vacia)!!
        assertTrue(tablero.estaResuelto())
    }

    @Test
    fun `rechaza un tablero recibido sin solucion, resuelto o mal armado`() {
        assertNull(TableroInicial.validarRecibido(3, listOf(2, 1, 3, 4, 5, 6, 7, 8, 0)))
        assertNull(TableroInicial.validarRecibido(3, Tablero.resuelto(3).comoLista()))
        assertNull(TableroInicial.validarRecibido(3, listOf(1, 2, 3)))
        assertNull(TableroInicial.validarRecibido(3, listOf(1, 1, 3, 4, 5, 6, 7, 8, 0)))
        // Casi resuelto: solo dos movimientos desde el final.
        val casi = Tablero.resuelto(3).mover(7)!!.mover(6)!!
        assertNull(TableroInicial.validarRecibido(3, casi.comoLista()))
    }

    @Test
    fun `acepta un tablero recibido bien mezclado`() {
        val tablero = TableroInicial.generar(Dificultad.FACIL, 5L).tablero
        assertNotNull(TableroInicial.validarRecibido(3, tablero.comoLista()))
    }
}

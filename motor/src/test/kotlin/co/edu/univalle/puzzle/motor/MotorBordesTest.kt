package co.edu.univalle.puzzle.motor

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MotorBordesTest {

    @Test(expected = IllegalArgumentException::class)
    fun `no hay tableros de 1x1`() {
        Tablero.resuelto(1)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `un tablero con casillas de menos se rechaza`() {
        Tablero.desde(3, listOf(1, 2, 3, 0))
    }

    @Test(expected = IllegalArgumentException::class)
    fun `un tablero con piezas repetidas se rechaza`() {
        Tablero.desde(2, listOf(1, 1, 2, 0))
    }

    @Test(expected = IllegalArgumentException::class)
    fun `pedir una casilla fuera del tablero falla`() {
        Tablero.resuelto(3).piezaEn(3, 0)
    }

    @Test
    fun `el tablero se imprime por filas con un punto en el hueco`() {
        assertEquals(" 1  2  3\n 4  5  6\n 7  8  .", Tablero.resuelto(3).toString())
    }

    @Test
    fun `tableros iguales son iguales aunque se armen por caminos distintos`() {
        val a = Tablero.resuelto(3).mover(7)!!.mover(8)!!
        assertEquals(Tablero.resuelto(3), a)
        assertEquals(Tablero.resuelto(3).hashCode(), a.hashCode())
        assertNotEquals(Tablero.resuelto(3), Tablero.resuelto(4))
    }

    @Test
    fun `la paridad reconoce tableros sin solucion en tamanos pares e impares`() {
        assertFalse(Mezcla.tieneSolucion(Tablero.desde(3, listOf(2, 1, 3, 4, 5, 6, 7, 8, 0))))
        assertFalse(Mezcla.tieneSolucion(Tablero.desde(4, listOf(2, 1) + (3..15).toList() + 0)))
        for (n in 2..5) assertTrue(Mezcla.tieneSolucion(Mezcla.mezclar(n, 3L, 60)))
    }

    @Test
    fun `la misma semilla da la misma mezcla y el camino la reproduce`() {
        val a = Mezcla.mezclarConCamino(4, 42L)
        assertEquals(a, Mezcla.mezclarConCamino(4, 42L))
        assertEquals(a.tablero, a.camino.fold(Tablero.resuelto(4)) { t, p -> t.mover(p)!! })
        assertNotEquals(a.tablero, Mezcla.mezclarConCamino(4, 43L).tablero)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `una mezcla demasiado corta no se acepta`() {
        Mezcla.mezclar(3, 1L, movimientos = 10)
    }

    @Test
    fun `un tablero recibido sin solucion o ya resuelto se rechaza`() {
        assertNull(TableroInicial.validarRecibido(3, listOf(2, 1, 3, 4, 5, 6, 7, 8, 0)))
        assertNull(TableroInicial.validarRecibido(3, Tablero.resuelto(3).comoLista()))
        assertNull(TableroInicial.validarRecibido(3, listOf(1, 2, 3)))
        val bueno = TableroInicial.generar(3, 5L).tablero
        assertEquals(bueno, TableroInicial.validarRecibido(3, bueno.comoLista()))
        assertTrue(TableroInicial.coincide(3, 5L, bueno.comoLista()))
        assertFalse(TableroInicial.coincide(3, 6L, bueno.comoLista()))
    }

    @Test(expected = IllegalArgumentException::class)
    fun `no hay puntaje para tableros de otros tamanos`() {
        Puntaje.coeficientes(6)
    }

    @Test
    fun `las pistas rechazan un camino imposible`() {
        val error = runCatching { Pistas.siguiente(3, camino = listOf(0), jugadas = emptyList()) }.exceptionOrNull()
        assertTrue(error is IllegalArgumentException)
    }
}

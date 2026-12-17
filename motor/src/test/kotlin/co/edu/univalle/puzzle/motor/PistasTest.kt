package co.edu.univalle.puzzle.motor

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PistasTest {
    private fun resolverConPistas(mezclado: Mezclado, jugadas: MutableList<Int>, maximo: Int): Int {
        var tablero = jugadas.fold(mezclado.tablero) { t, p -> t.mover(p)!! }
        var pasos = 0
        while (!tablero.estaResuelto() && pasos < maximo) {
            val pista = Pistas.siguiente(mezclado.tablero.tamano, mezclado.camino, jugadas)!!
            assertTrue("La pista debe ser una pieza movible", tablero.esMovible(pista))
            tablero = tablero.mover(pista)!!
            jugadas += pista
            pasos++
        }
        assertTrue(tablero.estaResuelto())
        return pasos
    }

    @Test
    fun `seguir las pistas resuelve cualquier tablero inicial (RF-15)`() {
        for (tamano in 3..7) for (semilla in 1L..5L) {
            val mezclado = TableroInicial.generar(tamano, semilla)
            val pasos = resolverConPistas(mezclado, mutableListOf(), mezclado.camino.size)
            assertTrue(pasos <= mezclado.camino.size)
        }
    }

    @Test
    fun `tambien despues de que el jugador movio piezas, sin rodeos`() {
        val mezclado = TableroInicial.generar(4, 11L)
        val jugadas = mutableListOf<Int>()
        var t = mezclado.tablero
        val ida = t.posicionesMovibles().first()
        val vacia = t.posicionVacia
        t = t.mover(ida)!!; jugadas += ida
        t = t.mover(vacia)!!; jugadas += vacia
        val sinRodeo = Pistas.siguiente(4, mezclado.camino, emptyList())
        assertEquals(sinRodeo, Pistas.siguiente(4, mezclado.camino, jugadas))
        repeat(20) { i ->
            val opciones = t.posicionesMovibles()
            val p = opciones[i % opciones.size]
            t = t.mover(p)!!; jugadas += p
        }
        resolverConPistas(mezclado, jugadas, mezclado.camino.size + 20)
    }

    @Test
    fun `con el tablero resuelto no hay pista`() {
        assertNull(Pistas.siguiente(3, camino = listOf(7), jugadas = listOf(8)))
        assertEquals(8, Pistas.siguiente(3, camino = listOf(7), jugadas = emptyList()))
    }

    @Test
    fun `maximo de pistas segun el tamano y no en pausa`() {
        assertEquals(3, Pistas.maximo(3))
        assertEquals(5, Pistas.maximo(4))
        assertEquals(8, Pistas.maximo(5))
        assertEquals(10, Pistas.maximo(6))
        assertEquals(12, Pistas.maximo(7))
        var p = Partida.nueva(Mezcla.mezclar(3, 2L), 0)
        repeat(3) { p = p.usarPista() }
        assertEquals(3, p.pistas)
        assertFalse(p.puedePedirPista)
        assertEquals(3, p.usarPista().pistas)
        assertFalse(Partida.nueva(Mezcla.mezclar(3, 2L), 0).pausar(10).puedePedirPista)
        assertEquals(3, p.mover(p.tablero.posicionesMovibles().first(), 100).pistas)
        var grande = Partida.nueva(Mezcla.mezclar(4, 2L), 0)
        repeat(5) { grande = grande.usarPista() }
        assertFalse(grande.puedePedirPista)
        assertEquals(5, grande.pistas)
    }
}

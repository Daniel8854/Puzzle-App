package co.edu.univalle.puzzle.dominio.duelo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class EmparejamientoTest {
    private val ahora = 100_000L

    @Test
    fun `se elige al que lleva mas tiempo buscando la misma dificultad`() {
        val c = listOf(Busqueda("b", 4, 95_000), Busqueda("c", 4, 90_000), Busqueda("d", 5, 80_000))
        assertEquals("c", Emparejamiento.elegir("a", 4, c, ahora)?.uid)
    }

    @Test
    fun `no se empareja consigo mismo, con alguien ya emparejado ni con una busqueda vencida`() {
        val c = listOf(Busqueda("a", 4, 90_000), Busqueda("b", 4, 91_000, "d9"), Busqueda("c", 4, 70_000))
        assertNull(Emparejamiento.elegir("a", 4, c, ahora))
    }

    @Test
    fun `la cuenta regresiva va de 30 a 0`() {
        assertEquals(30, Emparejamiento.restanteS(0, 0))
        assertEquals(1, Emparejamiento.restanteS(0, 29_500))
        assertEquals(0, Emparejamiento.restanteS(0, 30_000))
    }
}

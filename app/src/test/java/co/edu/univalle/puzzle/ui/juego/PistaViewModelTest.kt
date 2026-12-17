package co.edu.univalle.puzzle.ui.juego

import co.edu.univalle.puzzle.motor.TableroInicial
import co.edu.univalle.puzzle.motor.esMovible
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PistaViewModelTest {

    @Test
    fun `la pista resalta una pieza movible, se apaga al mover y en 3×3 solo hay tres`() = runTest {
        val mezclado = TableroInicial.generar(3, 4L)
        var ahora = 0L
        val vm = PartidaViewModel(mezclado.tablero, null, reloj = { ahora }, escopoReloj = TestScope(), mezclado = mezclado)

        vm.pedirPista()
        val pista = vm.estado.value.pista
        assertNotNull(pista)
        assertTrue(vm.estado.value.partida.tablero.esMovible(pista!!))
        assertEquals(1, vm.estado.value.partida.pistas)

        vm.pedirPista()
        assertEquals(1, vm.estado.value.partida.pistas)

        ahora = 1_000
        vm.mover(pista)
        assertNull(vm.estado.value.pista)

        vm.pedirPista()
        ahora = 2_000
        vm.mover(vm.estado.value.pista!!)
        vm.pedirPista()
        ahora = 3_000
        vm.mover(vm.estado.value.pista!!)
        vm.pedirPista()
        assertEquals(3, vm.estado.value.partida.pistas)
        assertNull(vm.estado.value.pista)
    }

    @Test
    fun `sin la mezcla no hay pistas`() = runTest {
        val vm = PartidaViewModel(TableroInicial.generar(3, 4L).tablero, null, reloj = { 0L }, escopoReloj = TestScope())
        vm.pedirPista()
        assertNull(vm.estado.value.pista)
        assertEquals(0, vm.estado.value.partida.pistas)
    }
}

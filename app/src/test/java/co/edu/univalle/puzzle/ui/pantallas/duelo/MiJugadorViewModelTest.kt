package co.edu.univalle.puzzle.ui.pantallas.duelo

import co.edu.univalle.puzzle.dominio.amigos.JugadorEncontrado
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

/** «Tú» en duelos y perfil: el ViewModel pide el perfil propio y descarta el de otra cuenta. */
@OptIn(ExperimentalCoroutinesApi::class)
class MiJugadorViewModelTest {
    private val despachador = StandardTestDispatcher()

    @Before fun antes() = Dispatchers.setMain(despachador)
    @After fun despues() = Dispatchers.resetMain()

    @Test
    fun `pide cargar el perfil al crearse y muestra al jugador cuando llega`() = runTest(despachador) {
        val actual = MutableStateFlow<JugadorEncontrado?>(null)
        var cargas = 0
        val vm = MiJugadorViewModel(actual, { cargas++; actual.value = JugadorEncontrado("ana", "Ana", 3) }) { "ana" }
        assertNull(vm.jugador.value)
        advanceUntilIdle()
        assertEquals(1, cargas)
        assertEquals("Ana", vm.jugador.value?.nombre)
    }

    @Test
    fun `ignora el jugador de otra cuenta`() = runTest(despachador) {
        val actual = MutableStateFlow<JugadorEncontrado?>(JugadorEncontrado("luis", "Luis", 1))
        val vm = MiJugadorViewModel(actual, {}) { "ana" }
        advanceUntilIdle()
        assertNull(vm.jugador.value)
    }

    @Test
    fun `se actualiza cuando se edita el perfil`() = runTest(despachador) {
        val actual = MutableStateFlow<JugadorEncontrado?>(JugadorEncontrado("ana", "Ana", 3))
        val vm = MiJugadorViewModel(actual, {}) { "ana" }
        advanceUntilIdle()
        actual.value = JugadorEncontrado("ana", "Ana María", 5)
        advanceUntilIdle()
        assertEquals("Ana María", vm.jugador.value?.nombre)
    }
}

package co.edu.univalle.puzzle.ui.juego

import co.edu.univalle.puzzle.datos.local.Preferencias
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** Sonido y vibración del juego salen de Configuración a través del ViewModel (RF-49). */
@OptIn(ExperimentalCoroutinesApi::class)
class AjustesJuegoViewModelTest {
    private val despachador = StandardTestDispatcher()

    @Before fun antes() = Dispatchers.setMain(despachador)
    @After fun despues() = Dispatchers.resetMain()

    @Test
    fun `empieza con las opciones por defecto y sigue los cambios de Configuracion`() = runTest(despachador) {
        val fuente = MutableStateFlow(Preferencias(sonidos = false, vibracion = true))
        val vm = AjustesJuegoViewModel(fuente)
        assertTrue(vm.preferencias.value.sonidos)
        val trabajo = launch { vm.preferencias.collect { } }
        advanceUntilIdle()
        assertFalse(vm.preferencias.value.sonidos)
        fuente.value = Preferencias(sonidos = true, vibracion = false)
        advanceUntilIdle()
        assertEquals(Preferencias(sonidos = true, vibracion = false), vm.preferencias.value)
        trabajo.cancel()
    }
}

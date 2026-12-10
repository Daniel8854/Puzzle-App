package co.edu.univalle.puzzle.ui.navegacion

import co.edu.univalle.puzzle.datos.local.SesionLocal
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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** La navegación pregunta por la sesión al ViewModel en vez de leer los datos directamente. */
@OptIn(ExperimentalCoroutinesApi::class)
class SesionViewModelTest {
    private val despachador = StandardTestDispatcher()

    @Before fun antes() = Dispatchers.setMain(despachador)
    @After fun despues() = Dispatchers.resetMain()

    @Test
    fun `sabe si la sesion es de invitado y se actualiza al iniciar sesion`() = runTest(despachador) {
        val cuenta = MutableStateFlow(SesionLocal.INVITADO)
        val vm = SesionViewModel({ false }, { true }, {}, cuenta)
        assertTrue(vm.esInvitado.value)
        cuenta.value = "ana"
        advanceUntilIdle()
        assertFalse(vm.esInvitado.value)
    }

    @Test
    fun `entrega el perfil pendiente y la nube al momento de preguntar`() = runTest(despachador) {
        var pendiente = false
        var nube = false
        val vm = SesionViewModel({ pendiente }, { nube }, {}, MutableStateFlow("ana"))
        assertFalse(vm.perfilPendiente)
        assertFalse(vm.nubeDisponible)
        pendiente = true
        nube = true
        assertTrue(vm.perfilPendiente)
        assertTrue(vm.nubeDisponible)
    }

    @Test
    fun `jugar como invitado lo hace una sola vez`() = runTest(despachador) {
        var veces = 0
        val vm = SesionViewModel({ false }, { true }, { veces++ }, MutableStateFlow("ana"))
        vm.jugarComoInvitado()
        assertEquals(1, veces)
    }
}

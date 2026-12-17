package co.edu.univalle.puzzle.ui.bienvenida

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** T-21 (RF-06): splash y bienvenida de 2 pantallas solo en el primer uso, con «Saltar». */
@OptIn(ExperimentalCoroutinesApi::class)
class BienvenidaViewModelTest {

    private val despachador = StandardTestDispatcher()

    @Before fun antes() = Dispatchers.setMain(despachador)
    @After fun despues() = Dispatchers.resetMain()

    private class AlmacenFalso(var vista: Boolean = false) : AlmacenBienvenida {
        var marcas = 0
        override suspend fun vista() = vista
        override suspend fun marcarVista() { marcas++; vista = true }
    }

    @Test
    fun `con la sesion abierta el splash va directo a Inicio aunque no se haya visto la bienvenida`() = runTest(despachador) {
        val vm = SplashViewModel(AlmacenFalso(vista = false), haySesion = { true })
        advanceUntilIdle()
        assertEquals(DestinoInicial.INICIO, vm.destino.value)
    }

    @Test
    fun `si se eligio jugar como invitado el splash va a Inicio sin pasar por el login`() = runTest(despachador) {
        val vm = SplashViewModel(AlmacenFalso(vista = true), eraInvitado = { true })
        advanceUntilIdle()
        assertEquals(DestinoInicial.INICIO, vm.destino.value)
    }

    @Test
    fun `si revisar la sesion falla el splash sigue al acceso`() = runTest(despachador) {
        val vm = SplashViewModel(AlmacenFalso(vista = true), haySesion = { error("sin Firebase") })
        advanceUntilIdle()
        assertEquals(DestinoInicial.ACCESO, vm.destino.value)
    }

    @Test
    fun `en la primera apertura el splash lleva a la bienvenida`() = runTest(despachador) {
        val vm = SplashViewModel(AlmacenFalso(vista = false))
        assertNull(vm.destino.value)
        advanceUntilIdle()
        assertEquals(DestinoInicial.BIENVENIDA, vm.destino.value)
    }

    @Test
    fun `en las siguientes aperturas va directo al acceso`() = runTest(despachador) {
        val vm = SplashViewModel(AlmacenFalso(vista = true))
        advanceUntilIdle()
        assertEquals(DestinoInicial.ACCESO, vm.destino.value)
    }

    @Test
    fun `el splash dura menos de un segundo (RNF-04)`() = runTest(despachador) {
        val vm = SplashViewModel(AlmacenFalso(vista = true))
        advanceTimeBy(SplashViewModel.ESPERA_MS + 1)
        assertEquals(DestinoInicial.ACCESO, vm.destino.value)
        assertTrue(SplashViewModel.ESPERA_MS < 1000)
    }

    @Test
    fun `son dos pantallas y la ultima dice Empezar`() = runTest(despachador) {
        val almacen = AlmacenFalso()
        val vm = BienvenidaViewModel(almacen)
        assertEquals(2, BienvenidaViewModel.PAGINAS.size)
        assertEquals("Convierte cualquier imagen en un reto", vm.estado.value.actual.titulo)
        assertEquals("Siguiente", vm.estado.value.actual.boton)
        vm.siguiente()
        assertEquals("Reta a tus amigos en duelos VS", vm.estado.value.actual.titulo)
        assertEquals("Empezar", vm.estado.value.actual.boton)
        assertFalse(vm.estado.value.terminada)
        vm.siguiente()
        advanceUntilIdle()
        assertTrue(vm.estado.value.terminada)
        assertEquals(1, almacen.marcas)
    }

    @Test
    fun `Saltar termina desde la primera pantalla y queda guardado`() = runTest(despachador) {
        val almacen = AlmacenFalso()
        val vm = BienvenidaViewModel(almacen)
        vm.saltar()
        vm.saltar()
        advanceUntilIdle()
        assertTrue(vm.estado.value.terminada)
        assertEquals(1, almacen.marcas)
        // Al abrir de nuevo la app ya no se muestra.
        val splash = SplashViewModel(almacen)
        advanceUntilIdle()
        assertEquals(DestinoInicial.ACCESO, splash.destino.value)
    }

    @Test
    fun `deslizar no sale de las dos pantallas`() {
        val vm = BienvenidaViewModel(AlmacenFalso())
        vm.irA(-1)
        assertEquals(0, vm.estado.value.pagina)
        vm.irA(5)
        assertEquals(1, vm.estado.value.pagina)
    }
}

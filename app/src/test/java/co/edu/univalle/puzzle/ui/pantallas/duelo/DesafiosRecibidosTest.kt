package co.edu.univalle.puzzle.ui.pantallas.duelo

import co.edu.univalle.puzzle.dominio.duelo.Duelo
import co.edu.univalle.puzzle.dominio.duelo.EstadoDuelo
import co.edu.univalle.puzzle.dominio.duelo.MotivoDuelo
import co.edu.univalle.puzzle.dominio.duelo.NoDisponible
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** T-37 (RF-24): recibir, aceptar o rechazar un desafío; expira a los 2 minutos. */
@OptIn(ExperimentalCoroutinesApi::class)
class DesafiosRecibidosTest {
    private val despachador = StandardTestDispatcher()
    private val pulsos = MutableSharedFlow<Unit>()
    private var ahora = 15_000L

    @Before fun antes() = Dispatchers.setMain(despachador)
    @After fun despues() = Dispatchers.resetMain()

    private val recibido = Duelo("r1", "luis", "ana", EstadoDuelo.ESPERANDO, 4, "img", 7, 0)

    @Test
    fun `mis duelos muestra el recibido y al aceptar abre la sala`() = runTest(despachador) {
        val fuente = FuenteDuelosFalsa(duelos = listOf(recibido))
        val vm = MisDuelosViewModel(fuente, { ahora }, pulsos)
        advanceUntilIdle()
        assertEquals(listOf("r1"), vm.estado.value.lista.recibidos.map { it.id })
        assertEquals("Luis", vm.estado.value.rival(recibido)?.nombre)
        assertEquals(1, vm.estado.value.totalDesafios)
        vm.aceptar(recibido)
        advanceUntilIdle()
        assertEquals(EstadoDuelo.SALA, fuente.cambios.single().second)
        assertEquals("r1", vm.estado.value.abrirSala)
    }

    @Test
    fun `un desafio vencido no se acepta`() = runTest(despachador) {
        val fuente = FuenteDuelosFalsa(duelos = listOf(recibido))
        val vm = MisDuelosViewModel(fuente, { ahora }, pulsos)
        advanceUntilIdle()
        ahora = 121_000
        vm.aceptar(recibido)
        advanceUntilIdle()
        assertTrue(fuente.cambios.isEmpty())
        assertEquals("El desafío ya no está disponible.", vm.estado.value.mensaje)
        // Al siguiente segundo desaparece de la lista.
        pulsos.emit(Unit)
        advanceUntilIdle()
        assertTrue(vm.estado.value.lista.recibidos.isEmpty())
    }

    @Test
    fun `en el detalle se rechaza y se cierra`() = runTest(despachador) {
        val fuente = FuenteDuelosFalsa(duelos = listOf(recibido))
        val vm = DesafioRecibidoViewModel("r1", fuente, { ahora }, pulsos)
        advanceUntilIdle()
        assertEquals(105_000, vm.estado.value.restanteMs)
        assertNull(vm.estado.value.noDisponible)
        vm.rechazar()
        advanceUntilIdle()
        assertEquals(MotivoDuelo.RECHAZADO, fuente.cambios.single().third)
        assertTrue(vm.estado.value.cerrar)
    }

    @Test
    fun `pasados los 2 minutos se ve como expirado (15c)`() = runTest(despachador) {
        val fuente = FuenteDuelosFalsa(duelos = listOf(recibido))
        val vm = DesafioRecibidoViewModel("r1", fuente, { ahora }, pulsos)
        advanceUntilIdle()
        ahora = 130_000
        pulsos.emit(Unit)
        advanceUntilIdle()
        assertEquals(NoDisponible.EXPIRO, vm.estado.value.noDisponible)
        assertEquals(10_000, vm.estado.value.expiroHaceMs)
        vm.aceptar()
        advanceUntilIdle()
        assertTrue(fuente.cambios.isEmpty())
    }

    @Test
    fun `historial contra el rival`() {
        val fin = Duelo("f", "luis", "ana", EstadoDuelo.FINALIZADO, 4, "img", 1, 0)
        val h = DesafioRecibidoViewModel.historialContra(
            listOf(fin.copy(id = "1", ganador = "ana", actualizadoEnMs = 3), fin.copy(id = "2", ganador = "luis", actualizadoEnMs = 2), fin.copy(id = "3", ganador = "ana", actualizadoEnMs = 1)),
            "ana", "luis"
        )
        assertEquals(Historial(2, 1, "ganaste"), h)
    }
}

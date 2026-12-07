package co.edu.univalle.puzzle.ui.pantallas.duelo

import co.edu.univalle.puzzle.dominio.duelo.Duelo
import co.edu.univalle.puzzle.dominio.duelo.EstadoDuelo
import co.edu.univalle.puzzle.dominio.duelo.MotivoDuelo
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
import org.junit.Before
import org.junit.Test

/** T-36 (RF-24): la sala espera 2 minutos, se puede cancelar y avisa «Desafío cancelado». */
@OptIn(ExperimentalCoroutinesApi::class)
class SalaDueloViewModelTest {
    private val despachador = StandardTestDispatcher()
    private val pulsos = MutableSharedFlow<Unit>()
    private var ahora = 0L

    @Before fun antes() = Dispatchers.setMain(despachador)
    @After fun despues() = Dispatchers.resetMain()

    private val desafio = Duelo("d1", "ana", "luis", EstadoDuelo.ESPERANDO, 4, "img", 7, 0)

    @Test
    fun `cuenta los 2 minutos y el retador puede cancelar`() = runTest(despachador) {
        val fuente = FuenteDuelosFalsa(duelos = listOf(desafio))
        val vm = SalaDueloViewModel("d1", fuente, { ahora }, pulsos)
        advanceUntilIdle()
        assertEquals("Luis", vm.estado.value.rival?.nombre)
        ahora = 15_000
        pulsos.emit(Unit)
        advanceUntilIdle()
        assertEquals(105_000, vm.estado.value.restanteMs)
        assertNull(vm.estado.value.cancelado)
        vm.cancelar()
        advanceUntilIdle()
        assertEquals(MotivoDuelo.CANCELADO_POR_RETADOR, fuente.cambios.single().third)
        assertEquals("Cancelaste el desafío.", vm.estado.value.cancelado)
    }

    @Test
    fun `sin respuesta en 2 minutos el desafio se vence`() = runTest(despachador) {
        val fuente = FuenteDuelosFalsa(duelos = listOf(desafio))
        val vm = SalaDueloViewModel("d1", fuente, { ahora }, pulsos)
        advanceUntilIdle()
        ahora = 120_000
        pulsos.emit(Unit)
        advanceUntilIdle()
        assertEquals(MotivoDuelo.SIN_RESPUESTA, fuente.cambios.single().third)
        assertEquals("Luis no respondió a tiempo.", vm.estado.value.cancelado)
    }

    @Test
    fun `si el retado rechaza el retador lo ve`() = runTest(despachador) {
        val fuente = FuenteDuelosFalsa(duelos = listOf(desafio))
        val vm = SalaDueloViewModel("d1", fuente, { ahora }, pulsos)
        advanceUntilIdle()
        fuente.duelosFlujo.value = listOf(desafio.copy(estado = EstadoDuelo.CANCELADO, motivo = MotivoDuelo.RECHAZADO))
        advanceUntilIdle()
        assertEquals("Luis rechazó tu desafío.", vm.estado.value.cancelado)
    }
}

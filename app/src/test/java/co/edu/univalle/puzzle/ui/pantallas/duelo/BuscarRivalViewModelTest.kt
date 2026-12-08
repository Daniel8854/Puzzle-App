package co.edu.univalle.puzzle.ui.pantallas.duelo

import co.edu.univalle.puzzle.datos.duelo.FuenteEmparejamiento
import co.edu.univalle.puzzle.dominio.duelo.Busqueda
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class BuscarRivalViewModelTest {
    private val despachador = StandardTestDispatcher()
    private val pulsos = MutableSharedFlow<Unit>()
    private var ahora = 0L

    @Before fun antes() = Dispatchers.setMain(despachador)
    @After fun despues() = Dispatchers.resetMain()

    private class NubeFalsa : FuenteEmparejamiento {
        val esperando = mutableListOf<Busqueda>()
        val mia = MutableStateFlow<Busqueda?>(null)
        val hechos = mutableListOf<String>()
        var falla = false
        override fun miUid() = "ana"
        override suspend fun candidatos(dificultad: Int) = esperando.filter { it.dificultad == dificultad }
        override suspend fun emparejar(rival: String, dificultad: Int): String? {
            hechos += "emparejar:$rival"
            return if (esperando.removeIf { it.uid == rival && it.dueloId == null }) "duelo-$rival" else null
        }
        override suspend fun publicar(dificultad: Int) {
            if (falla) error("sin red")
            hechos += "publicar:$dificultad"
            mia.value = Busqueda("ana", dificultad, 0)
        }
        override fun miBusqueda(): Flow<Busqueda?> = mia
        override suspend fun cancelar() { hechos += "cancelar"; mia.value = null }
    }

    private suspend fun TestScope.segundos(n: Int) = repeat(n) {
        ahora += 1_000
        pulsos.emit(Unit)
        advanceUntilIdle()
    }

    @Test
    fun `si alguien ya espera en la misma dificultad se empareja enseguida`() = runTest(despachador) {
        val nube = NubeFalsa().apply { esperando += Busqueda("luis", 3, 0); esperando += Busqueda("sofia", 4, 0) }
        val vm = BuscarRivalViewModel(nube, { ahora }, pulsos)
        vm.elegirDificultad(3)
        vm.buscar()
        advanceUntilIdle()
        assertEquals(FaseBusqueda.EMPAREJADO, vm.estado.value.fase)
        assertEquals("duelo-luis", vm.estado.value.dueloId)
        assertEquals(listOf("emparejar:luis"), nube.hechos)
    }

    @Test
    fun `si no hay nadie publica su busqueda y lo empareja quien llegue despues`() = runTest(despachador) {
        val nube = NubeFalsa()
        val vm = BuscarRivalViewModel(nube, { ahora }, pulsos)
        vm.buscar()
        advanceUntilIdle()
        assertEquals(FaseBusqueda.BUSCANDO, vm.estado.value.fase)
        assertEquals(listOf("publicar:4"), nube.hechos)
        segundos(5)
        assertEquals(25, vm.estado.value.restanteS)
        nube.mia.value = Busqueda("ana", 4, 0, "d7")
        advanceUntilIdle()
        assertEquals("d7", vm.estado.value.dueloId)
        assertEquals("cancelar", nube.hechos.last())
    }

    @Test
    fun `mientras espera vuelve a mirar cada 3 s por si llego alguien`() = runTest(despachador) {
        val nube = NubeFalsa()
        val vm = BuscarRivalViewModel(nube, { ahora }, pulsos)
        vm.buscar()
        advanceUntilIdle()
        nube.esperando += Busqueda("luis", 4, 2_000)
        segundos(3)
        assertEquals("duelo-luis", vm.estado.value.dueloId)
    }

    @Test
    fun `a los 30 s sin rival se detiene y se informa`() = runTest(despachador) {
        val nube = NubeFalsa()
        val vm = BuscarRivalViewModel(nube, { ahora }, pulsos)
        vm.buscar()
        advanceUntilIdle()
        segundos(29)
        assertEquals(FaseBusqueda.BUSCANDO, vm.estado.value.fase)
        segundos(1)
        assertEquals(FaseBusqueda.SIN_RIVAL, vm.estado.value.fase)
        assertEquals("cancelar", nube.hechos.last())
        assertNull(nube.mia.value)
    }

    @Test
    fun `se puede cancelar la busqueda`() = runTest(despachador) {
        val nube = NubeFalsa()
        val vm = BuscarRivalViewModel(nube, { ahora }, pulsos)
        vm.buscar()
        advanceUntilIdle()
        vm.cancelar()
        advanceUntilIdle()
        assertEquals(FaseBusqueda.ELIGIENDO, vm.estado.value.fase)
        assertEquals("cancelar", nube.hechos.last())
    }

    @Test
    fun `sin red se avisa y no queda buscando`() = runTest(despachador) {
        val nube = NubeFalsa().apply { falla = true }
        val vm = BuscarRivalViewModel(nube, { ahora }, pulsos)
        vm.buscar()
        advanceUntilIdle()
        assertEquals(FaseBusqueda.ELIGIENDO, vm.estado.value.fase)
        assertNotNull(vm.estado.value.error)
    }
}

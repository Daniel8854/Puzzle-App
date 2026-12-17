package co.edu.univalle.puzzle.ui.pantallas.amigos

import co.edu.univalle.puzzle.dominio.amigos.JugadorEncontrado
import co.edu.univalle.puzzle.dominio.duelo.CaraACara
import co.edu.univalle.puzzle.dominio.duelo.Duelo
import co.edu.univalle.puzzle.dominio.duelo.EstadoDuelo
import co.edu.univalle.puzzle.ui.pantallas.duelo.FuenteDuelosFalsa
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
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

/** Perfil de un amigo: el ViewModel entrega el amigo y el cara a cara sin que la pantalla toque la nube. */
@OptIn(ExperimentalCoroutinesApi::class)
class PerfilAmigoViewModelTest {
    private val despachador = StandardTestDispatcher()

    @Before fun antes() = Dispatchers.setMain(despachador)
    @After fun despues() = Dispatchers.resetMain()

    private fun duelo(id: String, ganador: String?, retador: String = "ana", retado: String = "luis", estado: EstadoDuelo = EstadoDuelo.FINALIZADO) =
        Duelo(id, retador, retado, estado, 4, "img", 1, 0, null, ganador)

    @Test
    fun `empieza sin cargar y luego muestra al amigo`() = runTest(despachador) {
        val vm = PerfilAmigoViewModel(FuenteDuelosFalsa(), "luis")
        assertFalse(vm.estado.value.cargado)
        advanceUntilIdle()
        assertTrue(vm.estado.value.cargado)
        assertEquals("Luis", vm.estado.value.amigo?.nombre)
    }

    @Test
    fun `si ya no es amigo queda cargado y sin amigo`() = runTest(despachador) {
        val vm = PerfilAmigoViewModel(FuenteDuelosFalsa(amigos = listOf(JugadorEncontrado("sofia", "Sofía", 2))), "luis")
        advanceUntilIdle()
        assertTrue(vm.estado.value.cargado)
        assertNull(vm.estado.value.amigo)
    }

    @Test
    fun `cuenta solo los duelos terminados contra ese amigo`() = runTest(despachador) {
        val fuente = FuenteDuelosFalsa(
            duelos = listOf(
                duelo("1", ganador = "ana"),
                duelo("2", ganador = "luis", retador = "luis", retado = "ana"),
                duelo("3", ganador = "ana"),
                duelo("4", ganador = null, estado = EstadoDuelo.EN_CURSO),
                duelo("5", ganador = "ana", retado = "sofia")
            )
        )
        val vm = PerfilAmigoViewModel(fuente, "luis")
        advanceUntilIdle()
        assertEquals(CaraACara(ganados = 2, empates = 0, perdidos = 1), vm.estado.value.cara)
    }

    @Test
    fun `el marcador se actualiza cuando termina otro duelo`() = runTest(despachador) {
        val fuente = FuenteDuelosFalsa()
        val vm = PerfilAmigoViewModel(fuente, "luis")
        advanceUntilIdle()
        assertEquals(0, vm.estado.value.cara.total)
        fuente.duelosFlujo.value = listOf(duelo("1", ganador = "ana"))
        advanceUntilIdle()
        assertEquals(1, vm.estado.value.cara.ganados)
    }
}

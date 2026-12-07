package co.edu.univalle.puzzle.ui.pantallas.partida

import androidx.compose.ui.graphics.ImageBitmap
import androidx.datastore.preferences.core.mutablePreferencesOf
import co.edu.univalle.puzzle.datos.catalogo.ImagenCatalogo
import co.edu.univalle.puzzle.datos.local.Opcion
import co.edu.univalle.puzzle.datos.local.leerPreferencias
import co.edu.univalle.puzzle.datos.progreso.ResumenPartida
import co.edu.univalle.puzzle.ui.pantallas.modos.CatalogoJuego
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

/** T-28: «Cómo se juega» sale una sola vez, antes de la primera partida (RF-18). */
@OptIn(ExperimentalCoroutinesApi::class)
class TutorialTest {

    private val despachador = StandardTestDispatcher()

    @Before fun antes() = Dispatchers.setMain(despachador)
    @After fun despues() = Dispatchers.resetMain()

    private object SinCatalogo : CatalogoJuego {
        override suspend fun todas() = emptyList<ImagenCatalogo>()
        override suspend fun descargar(imagen: ImagenCatalogo) = imagen
        override suspend fun buscarLocal(id: String): ImagenCatalogo? = null
        override suspend fun cargar(imagen: ImagenCatalogo): ImageBitmap? = null
    }

    private fun entorno(visto: Boolean, marcas: MutableList<Unit>) = EntornoPartidaViewModel(
        "gato", "clasico", 3, SinCatalogo, { _, _, _, _, r -> ResumenPartida(r, 0, false) },
        tutorialVisto = { visto },
        marcarTutorialVisto = { marcas += Unit }
    )

    @Test
    fun `la primera vez sale el tutorial y con la casilla ya no vuelve`() = runTest(despachador) {
        val marcas = mutableListOf<Unit>()
        val vm = entorno(visto = false, marcas)
        assertNull(vm.estado.value.tutorial) // todavía se está averiguando
        advanceUntilIdle()
        assertEquals(true, vm.estado.value.tutorial)
        vm.cerrarTutorial(noVolverAMostrar = true)
        advanceUntilIdle()
        assertEquals(false, vm.estado.value.tutorial)
        assertEquals(1, marcas.size)
    }

    @Test
    fun `sin la casilla se cierra pero vuelve a salir la proxima vez`() = runTest(despachador) {
        val marcas = mutableListOf<Unit>()
        val vm = entorno(visto = false, marcas)
        advanceUntilIdle()
        vm.cerrarTutorial(noVolverAMostrar = false)
        advanceUntilIdle()
        assertEquals(false, vm.estado.value.tutorial)
        assertTrue(marcas.isEmpty())
    }

    @Test
    fun `si ya lo vio no sale`() = runTest(despachador) {
        val vm = entorno(visto = true, mutableListOf())
        advanceUntilIdle()
        assertEquals(false, vm.estado.value.tutorial)
    }

    @Test
    fun `la preferencia empieza sin ver y se guarda por cuenta`() {
        assertFalse(leerPreferencias(mutablePreferencesOf(), "ana").tutorialVisto)
        val guardado = mutablePreferencesOf(Opcion.TUTORIAL_VISTO.clave("ana") to true)
        assertTrue(leerPreferencias(guardado, "ana").tutorialVisto)
        assertFalse(leerPreferencias(guardado, "luis").tutorialVisto)
    }
}

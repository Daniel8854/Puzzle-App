package co.edu.univalle.puzzle.ui.pantallas.modos

import androidx.compose.ui.graphics.ImageBitmap
import co.edu.univalle.puzzle.datos.catalogo.ImagenCatalogo
import co.edu.univalle.puzzle.datos.catalogo.Ubicacion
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
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

private fun nube(n: Int) =
    ImagenCatalogo("pixabay:$n", "Foto $n", "Autor", "https://pixabay.com", "Pixabay", Ubicacion.EN_LA_NUBE, "https://pixabay.com/$n.jpg", "https://pixabay.com/v$n.jpg")

/** Elegir imagen: pestaña «En línea» (Pixabay) con búsqueda, paginación y descarga al jugar. */
@OptIn(ExperimentalCoroutinesApi::class)
class ImagenesEnLineaTest {
    private val despachador = StandardTestDispatcher()

    @Before fun antes() = Dispatchers.setMain(despachador)
    @After fun despues() = Dispatchers.resetMain()

    private class Catalogo(
        override val enLineaDisponible: Boolean = true,
        var sinRed: Boolean = false
    ) : CatalogoJuego {
        val incluida = ImagenCatalogo("gato", "Gato", "A", "", "", Ubicacion.INCLUIDA, "gato.jpg")
        val busquedas = mutableListOf<Pair<String, Int>>()
        val descargadas = mutableListOf<String>()
        override suspend fun todas() = listOf(incluida)
        override suspend fun descargar(imagen: ImagenCatalogo): ImagenCatalogo {
            if (sinRed && imagen.ubicacion == Ubicacion.EN_LA_NUBE) error("sin red")
            descargadas += imagen.id
            return imagen.copy(ubicacion = Ubicacion.DESCARGADA)
        }
        override suspend fun buscarLocal(id: String) = null
        override suspend fun cargar(imagen: ImagenCatalogo): ImageBitmap? = null
        override suspend fun buscarEnLinea(consulta: String, pagina: Int): List<ImagenCatalogo> {
            if (sinRed) error("sin red")
            busquedas += consulta to pagina
            if (consulta == "nada") return emptyList()
            return (1..24).map { nube((pagina - 1) * 100 + it) }
        }
    }

    @Test
    fun `al abrir En linea busca la primera categoria`() = runTest(despachador) {
        val cat = Catalogo()
        val vm = ModosViewModel(cat)
        advanceUntilIdle()
        vm.elegirFuente(FuenteImagenes.EN_LINEA)
        advanceUntilIdle()
        assertEquals(listOf("naturaleza" to 1), cat.busquedas)
        assertEquals(24, vm.estado.value.visibles.size)
        assertTrue(vm.estado.value.hayMas)
    }

    @Test
    fun `ver mas agrega la siguiente pagina sin repetir`() = runTest(despachador) {
        val cat = Catalogo()
        val vm = ModosViewModel(cat)
        advanceUntilIdle()
        vm.buscar("gatos")
        advanceUntilIdle()
        vm.verMas()
        advanceUntilIdle()
        assertEquals(listOf("gatos" to 1, "gatos" to 2), cat.busquedas)
        assertEquals(48, vm.estado.value.resultadosEnLinea.size)
    }

    @Test
    fun `sin resultados o sin red avisa`() = runTest(despachador) {
        val cat = Catalogo()
        val vm = ModosViewModel(cat)
        advanceUntilIdle()
        vm.buscar("nada")
        advanceUntilIdle()
        assertNotNull(vm.estado.value.errorEnLinea)
        cat.sinRed = true
        vm.buscar("perros")
        advanceUntilIdle()
        assertEquals("No se pudo buscar. Revisa tu conexión.", vm.estado.value.errorEnLinea)
        assertFalse(vm.estado.value.buscando)
    }

    @Test
    fun `sin clave no busca`() = runTest(despachador) {
        val cat = Catalogo(enLineaDisponible = false)
        val vm = ModosViewModel(cat)
        advanceUntilIdle()
        vm.elegirFuente(FuenteImagenes.EN_LINEA)
        advanceUntilIdle()
        assertFalse(vm.estado.value.enLineaDisponible)
        assertTrue(cat.busquedas.isEmpty())
    }

    @Test
    fun `jugar con una imagen en linea la descarga antes`() = runTest(despachador) {
        val cat = Catalogo()
        val vm = ModosViewModel(cat)
        advanceUntilIdle()
        vm.buscar("mar")
        advanceUntilIdle()
        vm.elegirImagen("pixabay:3")
        assertEquals("pixabay:3", vm.estado.value.imagenElegida?.id)
        vm.jugar()
        advanceUntilIdle()
        assertEquals(listOf("pixabay:3"), cat.descargadas)
        assertEquals("pixabay:3", vm.estado.value.jugada?.imagenId)
    }

    @Test
    fun `si no hay red al jugar no navega y avisa`() = runTest(despachador) {
        val cat = Catalogo()
        val vm = ModosViewModel(cat)
        advanceUntilIdle()
        vm.buscar("mar")
        advanceUntilIdle()
        vm.elegirImagen("pixabay:3")
        cat.sinRed = true
        vm.jugar()
        advanceUntilIdle()
        assertNull(vm.estado.value.jugada)
        assertNotNull(vm.estado.value.error)
    }
}

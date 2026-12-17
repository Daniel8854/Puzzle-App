package co.edu.univalle.puzzle.ui.pantallas.misfotos

import androidx.compose.ui.graphics.ImageBitmap
import co.edu.univalle.puzzle.datos.local.FotoPropia
import co.edu.univalle.puzzle.datos.local.JugadaFoto
import co.edu.univalle.puzzle.ui.pantallas.modos.Jugada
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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** T-49 (RF-37): pestañas Mis fotos, Completados y Favoritos, con estado vacío. */
@OptIn(ExperimentalCoroutinesApi::class)
class MisFotosViewModelTest {

    private val despachador = StandardTestDispatcher()

    @Before fun antes() = Dispatchers.setMain(despachador)
    @After fun despues() = Dispatchers.resetMain()

    private fun foto(id: Long, fecha: Long, favorito: Boolean = false, guardado: Boolean = true) =
        FotoPropia(id = id, cuentaId = "ana", rutaLocal = "$id.jpg", cuadricula = 4, fechaMs = fecha, nombre = "Foto $id",
            modo = "contrarreloj", guardado = guardado, favorito = favorito)

    private val id: (FotoPropia) -> String = { "foto:${it.id}" }

    private class Fuente(fotos: List<FotoPropia>, jugadas: List<JugadaFoto> = emptyList()) : FuenteMisFotos {
        val lasFotos = MutableStateFlow(fotos)
        val lasJugadas = MutableStateFlow(jugadas)
        override fun fotos() = lasFotos
        override fun jugadas() = lasJugadas
        override suspend fun miniatura(foto: FotoPropia): ImageBitmap? = null
        override suspend fun guardar(foto: FotoPropia) { lasFotos.value = lasFotos.value.map { if (it.id == foto.id) foto else it } }
        override suspend fun borrar(foto: FotoPropia) { lasFotos.value = lasFotos.value.filter { it.id != foto.id } }
        override fun idDeJuego(foto: FotoPropia) = "foto:${foto.id}"
    }

    @Test
    fun `cada pestana muestra lo suyo, del mas nuevo al mas viejo`() {
        val fotos = listOf(foto(1, 10), foto(2, 30, favorito = true), foto(3, 20), foto(4, 40, guardado = false))
        val jugadas = listOf(JugadaFoto("foto:1", true, 102_000), JugadaFoto("foto:3", false, null))
        assertEquals(listOf(2L, 3L, 1L), armarLista(fotos, jugadas, Pestana.MIS_FOTOS, id).map { it.id })
        assertEquals(listOf(1L), armarLista(fotos, jugadas, Pestana.COMPLETADOS, id).map { it.id })
        assertEquals(listOf(2L), armarLista(fotos, jugadas, Pestana.FAVORITOS, id).map { it.id })
        val lista = armarLista(fotos, jugadas, Pestana.MIS_FOTOS, id).associateBy { it.id }
        assertEquals(102_000L, lista[1]!!.mejorMs)
        assertTrue(lista[3]!!.jugada)
        assertFalse(lista[3]!!.completada)
        assertFalse(lista[2]!!.jugada) // «Nuevo»
    }

    @Test
    fun `sin puzzles queda la galeria vacia`() = runTest(despachador) {
        val vm = MisFotosViewModel(Fuente(listOf(foto(1, 1, guardado = false))))
        advanceUntilIdle()
        assertFalse(vm.estado.value.cargando)
        assertEquals(0, vm.estado.value.total)
        assertTrue(vm.estado.value.puzzles.isEmpty())
    }

    @Test
    fun `tocar un puzzle lo juega con su modo y dificultad`() = runTest(despachador) {
        val vm = MisFotosViewModel(Fuente(listOf(foto(5, 1))))
        advanceUntilIdle()
        vm.jugar(vm.estado.value.puzzles.single())
        assertEquals(Jugada("contrarreloj", 4, "foto:5"), vm.estado.value.jugada)
        vm.navegacionHecha()
        assertNull(vm.estado.value.jugada)
    }

    @Test
    fun `marcar favorito lo pasa a Favoritos y borrar lo quita`() = runTest(despachador) {
        val vm = MisFotosViewModel(Fuente(listOf(foto(1, 1), foto(2, 2))))
        advanceUntilIdle()
        vm.elegirPestana(Pestana.FAVORITOS)
        advanceUntilIdle()
        assertTrue(vm.estado.value.puzzles.isEmpty())

        vm.elegirPestana(Pestana.MIS_FOTOS)
        advanceUntilIdle()
        vm.abrirMenu(vm.estado.value.puzzles.first { it.id == 1L })
        vm.cambiarFavorito()
        advanceUntilIdle()
        vm.elegirPestana(Pestana.FAVORITOS)
        advanceUntilIdle()
        assertEquals(listOf(1L), vm.estado.value.puzzles.map { it.id })

        vm.abrirMenu(vm.estado.value.puzzles.single())
        vm.borrar()
        advanceUntilIdle()
        assertTrue(vm.estado.value.puzzles.isEmpty())
        assertEquals(1, vm.estado.value.total)
        assertNull(vm.estado.value.elegido)
    }
}

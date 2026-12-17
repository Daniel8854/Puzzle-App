package co.edu.univalle.puzzle.ui.pantallas.fotos

import androidx.compose.ui.graphics.ImageBitmap
import co.edu.univalle.puzzle.datos.local.FotoPropia
import co.edu.univalle.puzzle.motor.Dificultad
import co.edu.univalle.puzzle.ui.pantallas.modos.Jugada
import co.edu.univalle.puzzle.ui.pantallas.modos.ModoJuego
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

/** T-48 (RF-36): crear el puzzle con nombre, dificultad y modo, y jugarlo o guardarlo. */
@OptIn(ExperimentalCoroutinesApi::class)
class NuevoPuzzleViewModelTest {

    private val despachador = StandardTestDispatcher()

    @Before fun antes() = Dispatchers.setMain(despachador)
    @After fun despues() = Dispatchers.resetMain()

    private class PuzzlesFalsos(var foto: FotoPropia?, var falla: Boolean = false) : PuzzlesDeFotos {
        val guardados = mutableListOf<FotoPropia>()
        override suspend fun porId(id: Long) = foto?.takeIf { it.id == id }
        override suspend fun imagen(foto: FotoPropia): ImageBitmap? = null
        override suspend fun guardar(foto: FotoPropia) {
            if (falla) error("disco lleno")
            guardados += foto
        }
        override fun idDeJuego(foto: FotoPropia) = "foto:${foto.id}"
    }

    private val recortada = FotoPropia(id = 7, cuentaId = "ana", rutaLocal = "a.jpg", rutaRecorte = "a_recorte.jpg", cuadricula = 4, fechaMs = 1)

    @Test
    fun `el nombre debe tener de 1 a 30 caracteres`() {
        assertNotNull(NombrePuzzle.error(""))
        assertNotNull(NombrePuzzle.error("   "))
        assertNull(NombrePuzzle.error("Max"))
        assertNull(NombrePuzzle.error("a".repeat(30)))
        assertNotNull(NombrePuzzle.error("a".repeat(31)))
    }

    @Test
    fun `empieza con la cuadricula del recorte y no guarda sin nombre`() = runTest(despachador) {
        val fotos = PuzzlesFalsos(recortada)
        val vm = NuevoPuzzleViewModel(7, fotos)
        advanceUntilIdle()
        assertEquals(Dificultad.MEDIO, vm.estado.value.dificultad)
        vm.guardar()
        advanceUntilIdle()
        assertNotNull(vm.estado.value.errorNombre)
        assertTrue(fotos.guardados.isEmpty())
    }

    @Test
    fun `guardar en Mis fotos deja el puzzle con nombre, dificultad y modo`() = runTest(despachador) {
        val fotos = PuzzlesFalsos(recortada)
        val vm = NuevoPuzzleViewModel(7, fotos)
        advanceUntilIdle()
        vm.cambiarNombre("  Mi perro Max ")
        vm.elegirDificultad(Dificultad.DIFICIL)
        vm.elegirModo(ModoJuego.CONTRARRELOJ)
        vm.guardar()
        advanceUntilIdle()
        val g = fotos.guardados.single()
        assertEquals("Mi perro Max", g.nombre)
        assertEquals(5, g.cuadricula)
        assertEquals("contrarreloj", g.modo)
        assertTrue(g.guardado)
        assertTrue(vm.estado.value.guardado)
        assertNull(vm.estado.value.jugada)
    }

    @Test
    fun `jugar ahora guarda y abre la partida con la foto`() = runTest(despachador) {
        val vm = NuevoPuzzleViewModel(7, PuzzlesFalsos(recortada))
        advanceUntilIdle()
        vm.cambiarNombre("Playa")
        vm.jugarAhora()
        advanceUntilIdle()
        assertEquals(Jugada("clasico", 4, "foto:7"), vm.estado.value.jugada)
        vm.navegacionHecha()
        assertNull(vm.estado.value.jugada)
    }

    @Test
    fun `si no se puede guardar lo dice y no abre nada`() = runTest(despachador) {
        val vm = NuevoPuzzleViewModel(7, PuzzlesFalsos(recortada, falla = true))
        advanceUntilIdle()
        vm.cambiarNombre("Playa")
        vm.jugarAhora()
        advanceUntilIdle()
        assertNotNull(vm.estado.value.error)
        assertNull(vm.estado.value.jugada)
        assertFalse(vm.estado.value.guardando)
    }

    @Test
    fun `una foto que no existe o es de otra cuenta muestra error`() = runTest(despachador) {
        val vm = NuevoPuzzleViewModel(99, PuzzlesFalsos(recortada))
        advanceUntilIdle()
        assertNull(vm.estado.value.foto)
        assertNotNull(vm.estado.value.error)
    }
}

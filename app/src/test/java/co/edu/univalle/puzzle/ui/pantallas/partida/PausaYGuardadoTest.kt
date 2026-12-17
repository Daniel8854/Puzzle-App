package co.edu.univalle.puzzle.ui.pantallas.partida

import androidx.compose.ui.graphics.ImageBitmap
import co.edu.univalle.puzzle.datos.catalogo.ImagenCatalogo
import co.edu.univalle.puzzle.datos.local.PartidaGuardada
import co.edu.univalle.puzzle.datos.progreso.ResumenPartida
import co.edu.univalle.puzzle.motor.Partida
import co.edu.univalle.puzzle.motor.TableroInicial
import co.edu.univalle.puzzle.motor.posicionesMovibles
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
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** T-26: pausa, reinicio y guardado para continuar la partida después (RF-14, RF-17, RNF-11). */
@OptIn(ExperimentalCoroutinesApi::class)
class PausaYGuardadoTest {

    private val despachador = StandardTestDispatcher()

    @Before fun antes() = Dispatchers.setMain(despachador)
    @After fun despues() = Dispatchers.resetMain()

    private object SinCatalogo : CatalogoJuego {
        override suspend fun todas() = emptyList<ImagenCatalogo>()
        override suspend fun descargar(imagen: ImagenCatalogo) = imagen
        override suspend fun buscarLocal(id: String): ImagenCatalogo? = null
        override suspend fun cargar(imagen: ImagenCatalogo): ImageBitmap? = null
    }

    private class Guardadas(var fila: PartidaGuardada? = null) : PartidasGuardadas {
        override suspend fun cargar() = fila
        override suspend fun guardar(partida: PartidaGuardada) { fila = partida }
    }

    private fun entorno(guardadas: Guardadas, continuar: Boolean = false, semillas: Iterator<Long> = generateSequence(1L) { it + 1 }.iterator()) =
        EntornoPartidaViewModel(
            "gato", "clasico", 3, SinCatalogo, { _, _, _, _, r -> ResumenPartida(r, 0, false) },
            continuar = continuar, guardadas = guardadas, nuevaSemilla = { semillas.next() }
        )

    @Test
    fun `reiniciar da otra mezcla y una ronda nueva`() = runTest(despachador) {
        val vm = entorno(Guardadas())
        val antes = vm.estado.value.inicio!!
        vm.reiniciar()
        val despues = vm.estado.value.inicio!!
        assertNotEquals(antes.semilla, despues.semilla)
        assertEquals(antes.ronda + 1, despues.ronda)
        assertNull(despues.restaurada)
    }

    @Test
    fun `al salir se guarda y al continuar sigue donde quedo, con su semilla`() = runTest(despachador) {
        val guardadas = Guardadas()
        val primera = entorno(guardadas)
        val inicio = primera.estado.value.inicio!!
        var partida = Partida.nueva(inicio.mezclado.tablero, ahoraMs = 0)
        partida = partida.mover(partida.tablero.posicionesMovibles().first(), 4_000).pausar(10_000)
        primera.guardar(partida, ahoraMs = 10_000)
        advanceUntilIdle()

        val segunda = entorno(guardadas, continuar = true)
        assertNull(segunda.estado.value.inicio) // mientras se busca la guardada
        advanceUntilIdle()
        val retomada = segunda.estado.value.inicio!!
        assertEquals(inicio.semilla, retomada.semilla)
        val r = retomada.restaurada!!
        assertEquals(1, r.movimientos)
        assertEquals(10_000, r.tiempoMs(99_000)) // sigue en pausa hasta que se reanude
        assertEquals(partida.tablero, r.tablero)
        assertEquals(partida.registro, r.registro)
        assertTrue(r.enPausa)
    }

    @Test
    fun `si la guardada es de otra imagen se empieza una nueva`() = runTest(despachador) {
        val otra = PartidaGuardada.desde("invitado", "clasico", "playa", Partida.nueva(TableroInicial.generar(3, 9L).tablero, 0), 0, 9L)
        val vm = entorno(Guardadas(otra), continuar = true)
        advanceUntilIdle()
        assertNull(vm.estado.value.inicio!!.restaurada)
    }

    @Test
    fun `una partida terminada no se guarda`() = runTest(despachador) {
        val guardadas = Guardadas()
        val vm = entorno(guardadas)
        val rendida = Partida.nueva(vm.estado.value.inicio!!.mezclado.tablero, 0).rendirse(5_000)
        vm.guardar(rendida)
        advanceUntilIdle()
        assertNull(guardadas.fila)
    }
}

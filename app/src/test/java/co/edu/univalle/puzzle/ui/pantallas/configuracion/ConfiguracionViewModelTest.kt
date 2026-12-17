package co.edu.univalle.puzzle.ui.pantallas.configuracion

import androidx.compose.ui.graphics.ImageBitmap
import co.edu.univalle.puzzle.datos.catalogo.ImagenCatalogo
import co.edu.univalle.puzzle.datos.local.Opcion
import co.edu.univalle.puzzle.datos.local.Preferencias
import co.edu.univalle.puzzle.datos.progreso.ResumenPartida
import co.edu.univalle.puzzle.motor.Tablero
import co.edu.univalle.puzzle.motor.mover
import co.edu.univalle.puzzle.ui.juego.flechaHaciaHueco
import co.edu.univalle.puzzle.ui.pantallas.modos.CatalogoJuego
import co.edu.univalle.puzzle.ui.pantallas.partida.EntornoPartidaViewModel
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

/** T-61 (RF-49): cada interruptor se guarda al instante y la partida lo aplica. */
@OptIn(ExperimentalCoroutinesApi::class)
class ConfiguracionViewModelTest {

    private val despachador = StandardTestDispatcher()

    @Before fun antes() = Dispatchers.setMain(despachador)
    @After fun despues() = Dispatchers.resetMain()

    /** Preferencias en memoria, como DataStore. */
    private class Fuente(val invitado: Boolean = false) : FuenteConfiguracion {
        val guardadas = MutableStateFlow(Preferencias())
        override fun preferencias() = guardadas
        override suspend fun cambiar(opcion: Opcion, activa: Boolean) {
            guardadas.value = when (opcion) {
                Opcion.SONIDOS -> guardadas.value.copy(sonidos = activa)
                Opcion.VIBRACION -> guardadas.value.copy(vibracion = activa)
                Opcion.FLECHAS_AYUDA -> guardadas.value.copy(flechasAyuda = activa)
                Opcion.NUMEROS_EN_PIEZAS -> guardadas.value.copy(numerosEnPiezas = activa)
                Opcion.NOTIF_DESAFIOS -> guardadas.value.copy(notifDesafios = activa)
                Opcion.NOTIF_SOLICITUDES -> guardadas.value.copy(notifSolicitudes = activa)
                Opcion.NOTIF_RESULTADOS -> guardadas.value.copy(notifResultados = activa)
                Opcion.TUTORIAL_VISTO -> guardadas.value.copy(tutorialVisto = activa)
            }
        }
        override fun esInvitado() = invitado
    }

    @Test
    fun `cada interruptor cambia su opcion y se ve de inmediato`() = runTest(despachador) {
        val fuente = Fuente()
        val vm = ConfiguracionViewModel(fuente)
        advanceUntilIdle()
        assertTrue(vm.estado.value.preferencias.sonidos)
        vm.cambiar(Opcion.SONIDOS, false)
        vm.cambiar(Opcion.NUMEROS_EN_PIEZAS, true)
        vm.cambiar(Opcion.NOTIF_DESAFIOS, false)
        advanceUntilIdle()
        val p = vm.estado.value.preferencias
        assertFalse(p.sonidos)
        assertTrue(p.numerosEnPiezas)
        assertFalse(p.notifDesafios)
        assertTrue(p.vibracion)
    }

    @Test
    fun `el invitado no ve opciones de avisos`() = runTest(despachador) {
        assertTrue(ConfiguracionViewModel(Fuente(invitado = true)).estado.value.esInvitado)
        assertFalse(ConfiguracionViewModel(Fuente(invitado = false)).estado.value.esInvitado)
    }

    @Test
    fun `la partida recibe los cambios mientras se juega`() = runTest(despachador) {
        val preferencias = MutableStateFlow(Preferencias())
        val catalogo = object : CatalogoJuego {
            override suspend fun todas() = emptyList<ImagenCatalogo>()
            override suspend fun descargar(imagen: ImagenCatalogo) = imagen
            override suspend fun buscarLocal(id: String): ImagenCatalogo? = null
            override suspend fun cargar(imagen: ImagenCatalogo): ImageBitmap? = null
        }
        val vm = EntornoPartidaViewModel("gato", "clasico", 3, catalogo, { _, _, _, _, r -> ResumenPartida(r, 0, false) }, preferencias = preferencias)
        advanceUntilIdle()
        assertTrue(vm.estado.value.preferencias.flechasAyuda)
        preferencias.value = Preferencias(flechasAyuda = false, vibracion = false)
        advanceUntilIdle()
        assertFalse(vm.estado.value.preferencias.flechasAyuda)
        assertFalse(vm.estado.value.preferencias.vibracion)
    }

    @Test
    fun `las flechas senalan hacia el hueco y solo en piezas movibles`() {
        val t = Tablero.resuelto(3) // hueco en la posición 8 (abajo a la derecha)
        assertEquals("→", t.flechaHaciaHueco(7))
        assertEquals("↓", t.flechaHaciaHueco(5))
        assertNull(t.flechaHaciaHueco(0))
        assertNull(t.flechaHaciaHueco(8))
        val arriba = t.mover(5)!! // hueco en 5
        assertEquals("↑", arriba.flechaHaciaHueco(8))
        assertEquals("←", Tablero.resuelto(3).mover(7)!!.flechaHaciaHueco(8))
    }
}

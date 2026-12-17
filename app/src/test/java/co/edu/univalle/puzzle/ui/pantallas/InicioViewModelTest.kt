package co.edu.univalle.puzzle.ui.pantallas

import co.edu.univalle.puzzle.dominio.juego.ImagenAutomatica
import co.edu.univalle.puzzle.dominio.reto.RetoSemanal
import co.edu.univalle.puzzle.motor.Dificultad
import co.edu.univalle.puzzle.ui.pantallas.modos.Jugada
import co.edu.univalle.puzzle.ui.pantallas.modos.ModoJuego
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
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import kotlin.random.Random

@OptIn(ExperimentalCoroutinesApi::class)
class InicioViewModelTest {

    private val despachador = StandardTestDispatcher()

    @Before fun antes() = Dispatchers.setMain(despachador)
    @After fun despues() = Dispatchers.resetMain()

    private class FuenteFalsa(
        val disponibles: List<String>,
        val recientes: List<String> = emptyList(),
        val nombreJugador: String? = null
    ) : FuenteInicio {
        val hechas = MutableStateFlow(3)
        override suspend fun nombre() = nombreJugador
        override fun completadas() = hechas
        val dias = MutableStateFlow(0)
        override fun racha() = dias
        val mejores = MutableStateFlow(mapOf(3 to 900))
        override fun records() = mejores
        val guardada = MutableStateFlow<PartidaEnCurso?>(null)
        override fun enCurso() = guardada
        val mejorReto = MutableStateFlow<Int?>(null)
        override fun mejorDelReto(reto: RetoSemanal) = mejorReto
        var imagenApi: String? = null
        override suspend fun imagenDelReto(reto: RetoSemanal) = imagenApi
        override suspend fun imagenesDisponibles() = disponibles
        override suspend fun imagenesRecientes() = recientes
    }

    // ---------- Racha (T-33, RF-22) ----------

    @Test
    fun `Inicio muestra la racha y se actualiza al completar partidas`() = runTest(despachador) {
        val fuente = FuenteFalsa(listOf("a"))
        val vm = InicioViewModel(fuente)
        advanceUntilIdle()
        assertEquals(0, vm.estado.value.racha)
        fuente.dias.value = 3
        advanceUntilIdle()
        assertEquals(3, vm.estado.value.racha)
    }

    // ---------- Imagen automática (RF-52) ----------

    @Test
    fun `no repite ninguna de las ultimas imagenes jugadas`() {
        val disponibles = (1..12).map { "img$it" }
        val recientes = (1..10).map { "img$it" }
        repeat(50) { semilla ->
            val elegida = ImagenAutomatica.elegir(disponibles, recientes, Random(semilla))
            assertTrue(elegida in listOf("img11", "img12"))
        }
    }

    @Test
    fun `si todas se jugaron hace poco elige la que lleva mas tiempo sin salir`() {
        val elegida = ImagenAutomatica.elegir(listOf("a", "b", "c"), listOf("b", "a", "c", "b"))
        assertEquals("c", elegida)
    }

    @Test
    fun `sin imagenes no elige nada`() {
        assertNull(ImagenAutomatica.elegir(emptyList(), listOf("a")))
    }

    @Test
    fun `muestra el nombre y las partidas completadas`() = runTest(despachador) {
        val fuente = FuenteFalsa(listOf("gato"), nombreJugador = "Laura")
        val vm = InicioViewModel(fuente)
        advanceUntilIdle()
        assertEquals("Laura", vm.estado.value.nombre)
        assertEquals(3, vm.estado.value.completadas)
        fuente.hechas.value = 4
        advanceUntilIdle()
        assertEquals(4, vm.estado.value.completadas)
        assertEquals(900, vm.estado.value.records[3])
    }

    @Test
    fun `el invitado se saluda como Jugador`() = runTest(despachador) {
        val vm = InicioViewModel(FuenteFalsa(listOf("gato")))
        advanceUntilIdle()
        assertEquals("Jugador", vm.estado.value.nombre)
    }

    @Test
    fun `Clasico empieza con la dificultad elegida y una imagen nueva (RF-19)`() = runTest(despachador) {
        val vm = InicioViewModel(FuenteFalsa(listOf("gato", "playa"), recientes = listOf("gato")))
        advanceUntilIdle()
        vm.elegirDificultad(Dificultad.MEDIO)
        vm.jugar(ModoJuego.CLASICO)
        advanceUntilIdle()
        assertEquals(Jugada("clasico", 4, "playa"), vm.estado.value.jugada)
        vm.navegacionHecha()
        assertNull(vm.estado.value.jugada)
    }

    @Test
    fun `sin imagenes avisa y no abre la partida`() = runTest(despachador) {
        val vm = InicioViewModel(FuenteFalsa(emptyList()))
        advanceUntilIdle()
        vm.jugar(ModoJuego.CONTRARRELOJ)
        advanceUntilIdle()
        assertNull(vm.estado.value.jugada)
        assertNotNull(vm.estado.value.error)
    }

    @Test
    fun `continuar partida abre la guardada donde quedo (T-26)`() = runTest(despachador) {
        val fuente = FuenteFalsa(listOf("gato"))
        val vm = InicioViewModel(fuente)
        vm.continuar()
        advanceUntilIdle()
        assertNull(vm.estado.value.jugada)
        fuente.guardada.value = PartidaEnCurso("contrarreloj", 4, "playa", 12, 40_000, 9, 15)
        advanceUntilIdle()
        assertEquals(12, vm.estado.value.enCurso?.movimientos)
        vm.continuar()
        assertEquals(Jugada("contrarreloj", 4, "playa", continuar = true), vm.estado.value.jugada)
    }

    // ---------- Reto semanal ----------

    @Test
    fun `el reto se juega en Clasico con su semilla, su tamano y la imagen de la API`() = runTest(despachador) {
        val vm = InicioViewModel(FuenteFalsa(listOf("a", "b")).apply { imagenApi = "pixabay:9" })
        advanceUntilIdle()
        val reto = vm.estado.value.reto!!
        vm.jugarReto()
        advanceUntilIdle()
        assertEquals(
            Jugada(ModoJuego.CLASICO.clave, reto.tamano, "pixabay:9", semillaReto = reto.semilla),
            vm.estado.value.jugada
        )
    }

    @Test
    fun `sin conexion el reto usa una imagen incluida con el mismo tablero`() = runTest(despachador) {
        val vm = InicioViewModel(FuenteFalsa(listOf("a", "b")))
        advanceUntilIdle()
        val reto = vm.estado.value.reto!!
        vm.jugarReto()
        advanceUntilIdle()
        assertEquals(reto.respaldo(listOf("a", "b")), vm.estado.value.jugada!!.imagenId)
        assertEquals(reto.semilla, vm.estado.value.jugada!!.semillaReto)
    }

    @Test
    fun `si el reto estaba en curso lo continua`() = runTest(despachador) {
        val fuente = FuenteFalsa(listOf("a"))
        val vm = InicioViewModel(fuente)
        advanceUntilIdle()
        val reto = vm.estado.value.reto!!
        fuente.guardada.value = PartidaEnCurso("clasico", reto.tamano, "a", 4, 9_000, 2, 35, reto.semilla)
        advanceUntilIdle()
        vm.jugarReto()
        advanceUntilIdle()
        assertTrue(vm.estado.value.jugada!!.continuar)
        assertEquals(reto.semilla, vm.estado.value.jugada!!.semillaReto)
    }

    @Test
    fun `el lunes cambia el reto y muestra el mejor puntaje`() = runTest(despachador) {
        var ahora = 1_797_000_000_000L
        val fuente = FuenteFalsa(listOf("a"))
        val vm = InicioViewModel(fuente, reloj = { ahora })
        fuente.mejorReto.value = 1_850
        advanceUntilIdle()
        assertEquals(1_850, vm.estado.value.mejorReto)
        val primero = vm.estado.value.reto!!
        ahora += 7 * 86_400_000L
        vm.actualizarReto()
        assertEquals(primero.lunes.plusWeeks(1), vm.estado.value.reto!!.lunes)
    }
}

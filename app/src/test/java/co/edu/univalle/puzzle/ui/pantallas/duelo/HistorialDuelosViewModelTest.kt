package co.edu.univalle.puzzle.ui.pantallas.duelo

import co.edu.univalle.puzzle.dominio.amigos.JugadorEncontrado
import co.edu.univalle.puzzle.dominio.duelo.Duelo
import co.edu.univalle.puzzle.dominio.duelo.EstadoDuelo
import co.edu.univalle.puzzle.dominio.duelo.HistorialDuelos
import co.edu.univalle.puzzle.dominio.duelo.MotivoDuelo
import co.edu.univalle.puzzle.dominio.duelo.ResultadoHistorial
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

/** T-60 (RF-47): historial de los últimos 20 duelos. */
@OptIn(ExperimentalCoroutinesApi::class)
class HistorialDuelosViewModelTest {
    private val despachador = StandardTestDispatcher()

    @Before fun antes() = Dispatchers.setMain(despachador)
    @After fun despues() = Dispatchers.resetMain()

    private val dia = 86_400_000L
    // 15 nov 2026, 12:00 en Colombia (17:00 UTC).
    private val ahora = 1_794_762_000_000L

    private fun duelo(id: String, estado: EstadoDuelo, cuando: Long, ganador: String? = null, motivo: MotivoDuelo? = null, retador: String = "ana", retado: String = "laura") =
        Duelo(id, retador, retado, estado, 4, "img", 1, cuando, motivo, ganador)

    @Test
    fun `lista del mas reciente al mas antiguo con resultado, marcador y trofeos`() = runTest(despachador) {
        val fuente = FuenteDuelosFalsa(
            amigos = listOf(JugadorEncontrado("laura", "Laura M.", 1), JugadorEncontrado("andres", "Andrés R.", 2)),
            duelos = listOf(
                duelo("viejo", EstadoDuelo.FINALIZADO, ahora - dia, ganador = "andres", motivo = MotivoDuelo.VICTORIA, retador = "andres", retado = "ana"),
                duelo("nuevo", EstadoDuelo.FINALIZADO, ahora, ganador = "ana", motivo = MotivoDuelo.VICTORIA),
                duelo("rechazado", EstadoDuelo.CANCELADO, ahora, motivo = MotivoDuelo.RECHAZADO),
                duelo("en_curso", EstadoDuelo.EN_CURSO, ahora)
            )
        )
        fuente.puntosPorDuelo["nuevo"] = mapOf("ana" to 1808, "laura" to 1779)
        fuente.puntosPorDuelo["viejo"] = mapOf("ana" to 1640, "andres" to 1702)
        val vm = HistorialDuelosViewModel(fuente) { ahora }
        advanceUntilIdle()
        val filas = vm.estado.value.filas
        assertEquals(listOf("nuevo", "viejo"), filas.map { it.duelo.id })
        assertEquals(ResultadoHistorial.VICTORIA, filas[0].resultado)
        assertEquals("1.808 – 1.779", HistorialDuelos.marcador(filas[0]))
        assertEquals("Hoy · 4×4 · +30 🏆", HistorialDuelos.detalle(filas[0], ahora))
        assertEquals(ResultadoHistorial.DERROTA, filas[1].resultado)
        assertEquals("Ayer · 4×4", HistorialDuelos.detalle(filas[1], ahora))
        assertEquals("Andrés R.", vm.estado.value.jugadores["andres"]?.nombre)
    }

    @Test
    fun `solo los 20 mas recientes y los puntos se leen una vez`() = runTest(despachador) {
        val muchos = (1..25).map { duelo("d$it", EstadoDuelo.FINALIZADO, ahora - it * dia, ganador = "empate", motivo = MotivoDuelo.EMPATE) }
        val fuente = FuenteDuelosFalsa(duelos = muchos)
        val vm = HistorialDuelosViewModel(fuente) { ahora }
        advanceUntilIdle()
        assertEquals(HistorialDuelos.LIMITE, vm.estado.value.filas.size)
        assertEquals("d1", vm.estado.value.filas.first().duelo.id)
        assertEquals(10, vm.estado.value.filas.first().trofeos)
        assertEquals(20, fuente.lecturasPuntos)
        fuente.duelosFlujo.value = muchos + duelo("d0", EstadoDuelo.FINALIZADO, ahora, ganador = "laura")
        advanceUntilIdle()
        assertEquals(21, fuente.lecturasPuntos)
    }

    @Test
    fun `cancelado por falta de senal sale como cancelado sin trofeos`() {
        val d = duelo("x", EstadoDuelo.CANCELADO, ahora, motivo = MotivoDuelo.SIN_SENAL)
        val f = HistorialDuelos.fila("ana", d, emptyMap())
        assertEquals(ResultadoHistorial.CANCELADO, f.resultado)
        assertEquals(0, f.trofeos)
        assertEquals("— – —", HistorialDuelos.marcador(f))
        assertEquals("8 nov", HistorialDuelos.fecha(ahora - 7 * dia, ahora))
    }
}

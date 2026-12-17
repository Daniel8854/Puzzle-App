package co.edu.univalle.puzzle.ui.pantallas.perfil

import co.edu.univalle.puzzle.datos.perfil.FuentePerfil
import co.edu.univalle.puzzle.dominio.perfil.PerfilNube
import co.edu.univalle.puzzle.dominio.perfil.TextosPerfil
import co.edu.univalle.puzzle.dominio.perfil.Trofeos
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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneOffset

/** T-57 (RF-45): cada valor del perfil sale de los registros del jugador. */
@OptIn(ExperimentalCoroutinesApi::class)
open class PerfilViewModelTest {
    protected val despachador = StandardTestDispatcher()
    protected val ahora = LocalDateTime.of(2026, 12, 15, 12, 0).toInstant(ZoneOffset.ofHours(-5)).toEpochMilli()
    private val septiembre = LocalDateTime.of(2026, 9, 3, 10, 0).toInstant(ZoneOffset.ofHours(-5)).toEpochMilli()

    @Before fun antes() = Dispatchers.setMain(despachador)
    @After fun despues() = Dispatchers.resetMain()

    open class PerfilFalso : FuentePerfil {
        val puzzles = MutableStateFlow(24)
        val rachaFlujo = MutableStateFlow(3)
        val recordsFlujo = MutableStateFlow(mapOf(3 to 660, 4 to 1808, 5 to 3120))
        var perfilNube = PerfilNube("Jugador", 2, "K7QX2M9B", null)
        var falla = false
        val temporadasPedidas = mutableListOf<String>()
        override fun miUid() = "ana"
        override fun completadas() = puzzles
        override fun racha() = rachaFlujo
        override fun records() = recordsFlujo
        override suspend fun perfil(): PerfilNube { if (falla) error("sin red"); return perfilNube }
        override suspend fun victorias(): Int { if (falla) error("sin red"); return 9 }
        override suspend fun trofeos(temporada: String): Trofeos {
            if (falla) error("sin red")
            temporadasPedidas += temporada
            return Trofeos(60, 210)
        }
    }

    @Test
    fun `muestra puzzles, victorias, trofeos de la temporada y totales, racha y records`() = runTest(despachador) {
        val nube = PerfilFalso()
        val vm = PerfilViewModel(nube) { ahora }
        advanceUntilIdle()
        val e = vm.estado.value
        assertEquals(24, e.puzzles)
        assertEquals(9, e.victorias)
        assertEquals(Trofeos(60, 210), e.trofeos)
        assertEquals(3, e.racha)
        assertEquals(1808, e.records[4])
        assertEquals("K7QX2M9B", e.perfil?.codigo)
        assertEquals(listOf("2026-12"), nube.temporadasPedidas)
        assertFalse(e.sinConexion)
    }

    @Test
    fun `el progreso del telefono se actualiza solo al jugar`() = runTest(despachador) {
        val nube = PerfilFalso()
        val vm = PerfilViewModel(nube) { ahora }
        advanceUntilIdle()
        nube.puzzles.value = 25
        nube.rachaFlujo.value = 4
        advanceUntilIdle()
        assertEquals(25, vm.estado.value.puzzles)
        assertEquals(4, vm.estado.value.racha)
    }

    @Test
    fun `sin conexion se ve el progreso local y un aviso`() = runTest(despachador) {
        val vm = PerfilViewModel(PerfilFalso().apply { falla = true }) { ahora }
        advanceUntilIdle()
        assertTrue(vm.estado.value.sinConexion)
        assertEquals(24, vm.estado.value.puzzles)
        assertEquals(null, vm.estado.value.victorias)
    }

    @Test
    fun `textos del encabezado`() {
        assertEquals("@jugador_07", TextosPerfil.usuario("Jugador_07"))
        assertEquals("Se unió en sep 2026", TextosPerfil.unido(septiembre))
        assertEquals("1 día", TextosPerfil.racha(1))
        assertEquals("5 días", TextosPerfil.racha(5))
    }
}

package co.edu.univalle.puzzle.datos.local

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import co.edu.univalle.puzzle.dominio.partidas.EstadoNube
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith

/**
 * T-68 (RNF-13, RNF-11): lo que se juega sin conexión queda en el teléfono, se sube una sola vez y la
 * partida en curso sobrevive a cerrar la app. Usa una base en un archivo, como la app real.
 */
@RunWith(AndroidJUnit4::class)
class SinConexionTest {
    private val contexto = InstrumentationRegistry.getInstrumentation().targetContext
    private val nombre = "prueba-sin-conexion.db"
    private var bd = abrir()

    private fun abrir() = Room.databaseBuilder(contexto, BaseDatosPuzzle::class.java, nombre).build()

    @After fun borrar() {
        bd.close()
        contexto.deleteDatabase(nombre)
    }

    private fun partida(fechaMs: Long) = ResultadoLocal(
        cuentaId = "ana", modo = "clasico", dificultad = 3, completada = true,
        movimientos = 40, tiempoMs = 60_000, fechaMs = fechaMs
    )

    @Test fun lasPartidasSinConexionQuedanPendientesEnOrdenYSeSubenUnaSolaVez() = runBlocking {
        val primera = bd.resultados().insertar(partida(1))
        bd.resultados().insertar(partida(2))
        assertEquals(listOf(1L, 2L), bd.resultados().pendientes("ana").map { it.fechaMs })
        // Se sube la primera y se corta la red antes de la segunda.
        bd.resultados().marcarNube(primera, EstadoNube.SUBIDA)
        assertEquals(listOf(2L), bd.resultados().pendientes("ana").map { it.fechaMs })
        // Al reabrir la app la pendiente sigue ahí y la subida no se repite.
        bd.close()
        bd = abrir()
        assertEquals(listOf(2L), bd.resultados().pendientes("ana").map { it.fechaMs })
        assertEquals(2, bd.resultados().deCuenta("ana").first().size)
    }

    @Test fun laPartidaEnCursoSeRetomaTrasCerrarLaApp() = runBlocking {
        bd.partidas().guardar(PartidaGuardada("ana", "clasico", "img", 3, "1,2,3,4,5,6,7,0,8", 12, 45_000, null))
        bd.close()
        bd = abrir()
        val p = bd.partidas().deCuenta("ana")
        assertNotNull(p)
        checkNotNull(p)
        assertEquals(12, p.movimientos)
        assertEquals("1,2,3,4,5,6,7,0,8", p.casillas)
    }

    @Test fun losLogrosSeOtorganUnaSolaVezPorCuenta() = runBlocking {
        assertEquals(true, bd.logros().insertar(LogroObtenido("ana", "primer_paso", 1)) != -1L)
        assertEquals(-1L, bd.logros().insertar(LogroObtenido("ana", "primer_paso", 2)))
        assertEquals(true, bd.logros().insertar(LogroObtenido("luis", "primer_paso", 3)) != -1L)
        assertEquals(listOf("primer_paso"), bd.logros().deCuenta("ana").first().map { it.logroId })
    }
}

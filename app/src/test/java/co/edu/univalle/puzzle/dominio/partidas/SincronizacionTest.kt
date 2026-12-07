package co.edu.univalle.puzzle.dominio.partidas

import co.edu.univalle.puzzle.motor.Movimiento
import co.edu.univalle.puzzle.motor.Pistas
import co.edu.univalle.puzzle.motor.RegistroMovimientos
import co.edu.univalle.puzzle.motor.TableroInicial
import co.edu.univalle.puzzle.motor.mover
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-35 (RNF-13): qué pasa con cada partida jugada sin conexión al recuperar la red. */
class SincronizacionTest {

    private val registro: String
    private val tiempo: Long

    init {
        val mezclado = TableroInicial.generar(3, 9L)
        var t = mezclado.tablero
        val jugadas = mutableListOf<Int>()
        while (!t.estaResuelto()) {
            val p = Pistas.siguiente(3, mezclado.camino, jugadas)!!
            t = t.mover(p)!!
            jugadas += p
        }
        val movimientos = jugadas.mapIndexed { i, p -> Movimiento(p, (i + 1) * 900L) }
        registro = RegistroMovimientos.codificar(movimientos)
        tiempo = movimientos.last().enMs
    }

    // 15 de diciembre de 2025 al mediodía en Colombia.
    private val jugada = 1_765_818_000_000L

    private fun decidir(
        cuenta: String = "ana", imagenId: String = "montanas", completada: Boolean = true,
        ahora: Long = jugada + 3_600_000, semilla: Long = 9L
    ) = Sincronizacion.decidir(
        "ana", cuenta, "clasico", 3, imagenId, completada, semilla, registro,
        registro.split(';').size, tiempo, 0, jugada, ahora
    )

    @Test
    fun `una partida sin conexion de la misma temporada se sube`() {
        val d = decidir() as Decision.Subir
        assertEquals("2025-12", d.partida.temporada)
        assertEquals("ana_$jugada", d.partida.id)
    }

    @Test
    fun `si la temporada ya cerro no suma`() {
        // 2 de enero de 2026: diciembre ya cerró (SRS 3.2.6).
        assertEquals(Decision.Descartar, decidir(ahora = 1_767_355_200_000))
    }

    @Test
    fun `las que no cuentan o no cuadran se descartan`() {
        assertEquals(Decision.Descartar, decidir(imagenId = "foto:3"))
        assertEquals(Decision.Descartar, decidir(completada = false))
        assertEquals(Decision.Descartar, decidir(semilla = 10L))
    }

    @Test
    fun `las de otra cuenta esperan a que esa cuenta inicie sesion`() {
        assertEquals(Decision.Esperar, decidir(cuenta = "invitado"))
        assertTrue(decidir(cuenta = "luis") is Decision.Esperar)
    }
}

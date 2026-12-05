package co.edu.univalle.puzzle.motor

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReproduccionTest {

    /** Tablero a dos movimientos de resolverse: mover 7 y luego 8. */
    private val casi = Tablero.resuelto(3).mover(7)!!.mover(6)!!

    private fun invalida(v: Veredicto) = (v as Veredicto.Invalida).motivo

    @Test
    fun `el registro se codifica y se lee igual`() {
        val movimientos = listOf(Movimiento(7, 820), Movimiento(8, 1430))
        val texto = RegistroMovimientos.codificar(movimientos)
        assertEquals("7@820;8@1430", texto)
        assertEquals(movimientos, RegistroMovimientos.decodificar(texto))
        assertEquals(emptyList<Movimiento>(), RegistroMovimientos.decodificar(""))
        assertNull(RegistroMovimientos.decodificar("7@x;8"))
    }

    @Test
    fun `la partida anota cada movimiento valido con su instante`() {
        var p = Partida.nueva(casi, ahoraMs = 0)
        p = p.mover(0, 300)  // ilegal: no se anota
        p = p.mover(7, 1_000)
        p = p.mover(8, 2_500)
        assertEquals(listOf(Movimiento(7, 1_000), Movimiento(8, 2_500)), p.registro)
        assertTrue(p.terminada)
    }

    @Test
    fun `reproducir una partida real da el mismo resultado`() {
        var p = Partida.nueva(casi, ahoraMs = 0)
        p = p.mover(7, 1_000).mover(8, 2_500)
        val v = Reproduccion.reproducir(casi, p.registro, p.resultado!!.tiempoMs)
        val r = (v as Veredicto.Valida).partida
        assertTrue(r.completada)
        assertEquals(2, r.movimientos)
        assertEquals(2_500, r.tiempoMs)
    }

    @Test
    fun `una partida con pausa se reproduce con el tiempo de juego`() {
        var p = Partida.nueva(casi, ahoraMs = 0)
        p = p.mover(7, 1_000).pausar(1_500).reanudar(60_000).mover(8, 61_000)
        assertEquals(Movimiento(8, 2_500), p.registro.last())
        assertTrue(Reproduccion.reproducir(casi, p.registro, p.resultado!!.tiempoMs) is Veredicto.Valida)
    }

    @Test
    fun `rechaza movimientos ilegales y despues de terminar`() {
        assertEquals(MotivoInvalida.MOVIMIENTO_ILEGAL,
            invalida(Reproduccion.reproducir(casi, listOf(Movimiento(0, 500)), 500)))
        assertEquals(MotivoInvalida.MOVIMIENTOS_DESPUES_DE_TERMINAR,
            invalida(Reproduccion.reproducir(casi, listOf(Movimiento(7, 500), Movimiento(8, 900), Movimiento(7, 1300)), 1300)))
    }

    @Test
    fun `rechaza tiempos falsos`() {
        assertEquals(MotivoInvalida.TIEMPO_HACIA_ATRAS,
            invalida(Reproduccion.reproducir(casi, listOf(Movimiento(7, 900), Movimiento(8, 500)), 900)))
        assertEquals(MotivoInvalida.DEMASIADO_RAPIDO,
            invalida(Reproduccion.reproducir(casi, listOf(Movimiento(7, 500), Movimiento(8, 510)), 510)))
        assertEquals(MotivoInvalida.TIEMPO_FINAL_INCOHERENTE,
            invalida(Reproduccion.reproducir(casi, listOf(Movimiento(7, 500), Movimiento(8, 900)), 100)))
        assertEquals(MotivoInvalida.FUERA_DEL_LIMITE,
            invalida(Reproduccion.reproducir(casi, listOf(Movimiento(7, 500), Movimiento(8, 70_000)), 70_000, limiteMs = 60_000)))
    }

    @Test
    fun `una partida sin terminar se acepta como no completada`() {
        val v = Reproduccion.reproducir(casi, listOf(Movimiento(7, 500)), 60_000, limiteMs = 60_000)
        val r = (v as Veredicto.Valida).partida
        assertEquals(false, r.completada)
        assertEquals(1, r.movimientos)
    }

    @Test
    fun `se reproduce desde la semilla como en un duelo (RF-25)`() {
        val inicial = TableroInicial.generar(Dificultad.FACIL, 77L).tablero
        val pieza = inicial.posicionesMovibles().first()
        val registro = RegistroMovimientos.codificar(listOf(Movimiento(pieza, 400)))
        assertTrue(Reproduccion.reproducir(3, 77L, registro, 5_000) is Veredicto.Valida)
        assertEquals(MotivoInvalida.REGISTRO_ILEGIBLE, invalida(Reproduccion.reproducir(3, 77L, "basura", 5_000)))
    }
}

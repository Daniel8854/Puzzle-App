package co.edu.univalle.puzzle.ui.pantallas.partida

import co.edu.univalle.puzzle.datos.progreso.ResumenPartida
import co.edu.univalle.puzzle.datos.progreso.resultadoLocal
import co.edu.univalle.puzzle.motor.Dificultad
import co.edu.univalle.puzzle.motor.FinPartida
import co.edu.univalle.puzzle.motor.Mezcla
import co.edu.univalle.puzzle.motor.Partida
import co.edu.univalle.puzzle.motor.Puntaje
import co.edu.univalle.puzzle.motor.ResultadoPartida
import co.edu.univalle.puzzle.ui.pantallas.modos.ModoJuego
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TiempoAgotadoTest {

    private val agotada = ResultadoPartida(FinPartida.TIEMPO_AGOTADO, movimientos = 112, tiempoMs = 360_000, piezasEnSuLugar = 13, totalPiezas = 15)

    @Test
    fun `el limite depende de la dificultad y Clasico no tiene`() {
        assertEquals(300_000L, ModoJuego.CONTRARRELOJ.limiteMs(Dificultad.FACIL))
        assertEquals(600_000L, ModoJuego.CONTRARRELOJ.limiteMs(Dificultad.MEDIO))
        assertEquals(900_000L, ModoJuego.CONTRARRELOJ.limiteMs(Dificultad.DIFICIL))
        assertNull(ModoJuego.CLASICO.limiteMs(Dificultad.MEDIO))
    }

    @Test
    fun `al llegar a cero el tablero se bloquea y vale 0 puntos`() {
        val limite = ModoJuego.CONTRARRELOJ.limiteMs(Dificultad.FACIL)!!
        val p = Partida.nueva(Mezcla.mezclar(3, 8L), 0, limite).revisarTiempo(limite + 1)
        val r = p.resultado!!
        assertEquals(FinPartida.TIEMPO_AGOTADO, r.fin)
        assertEquals(limite, r.tiempoMs)
        assertEquals(0, Puntaje.de(3, r))
        assertEquals(0, p.mover(p.tablero.posicionVacia - 1, limite + 2).movimientos)
    }

    @Test
    fun `cuenta las piezas que faltaron`() {
        assertEquals(2, agotada.piezasFuera())
        assertEquals("Te faltaron 2 piezas", faltaron(2))
        assertEquals("Te faltó 1 pieza", faltaron(1))
    }

    @Test
    fun `el consejo muestra la mejor marca y un tamano mas facil`() {
        assertEquals(
            "¡Casi! Tu mejor marca es 13/15.\nTerminó con 0 puntos. Prueba 3×3 para practicar.",
            consejoTiempoAgotado(ResumenPartida(agotada, 0, false, mejorMarca = 13), 4)
        )
        val primera = ResultadoPartida(FinPartida.TIEMPO_AGOTADO, 40, 180_000, 5, 8)
        assertEquals(
            "Terminó con 0 puntos. Prueba el modo Clásico para practicar.",
            consejoTiempoAgotado(ResumenPartida(primera, 0, false), 3)
        )
    }

    @Test
    fun `cada resultado guarda las piezas en su lugar para la mejor marca`() {
        assertEquals(13, resultadoLocal("uid", "contrarreloj", 4, agotada, ahoraMs = 1).piezasEnSuLugar)
    }
}

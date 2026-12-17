package co.edu.univalle.puzzle.motor

import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/**
 * T-66: la parte del motor de RNF-01 y RNF-02 sin la pantalla ni la red. El presupuesto en el
 * teléfono es de 100 ms por movimiento (RNF-01) y 2 s hasta ver el tablero (RNF-02); el motor debe
 * gastar una fracción mínima de eso para dejar el resto al dibujo y a la descarga de la imagen.
 * Los límites son holgados para que la prueba no falle en un computador lento.
 */
class RendimientoMotorTest {

    private fun msDe(bloque: () -> Unit): Double {
        val inicio = System.nanoTime()
        bloque()
        return (System.nanoTime() - inicio) / 1_000_000.0
    }

    @Test
    fun `un movimiento en 5x5 tarda menos de 1 ms en promedio`() {
        val azar = Random(7)
        var p = Partida.nueva(TableroInicial.generar(5, 42L).tablero, 0)
        repeat(2_000) { p = p.mover(p.tablero.posicionesMovibles().random(azar), it.toLong()) } // calentamiento
        val n = 20_000
        val total = msDe {
            repeat(n) {
                if (p.terminada) p = Partida.nueva(TableroInicial.generar(5, it.toLong()).tablero, 0)
                p = p.mover(p.tablero.posicionesMovibles().random(azar), it.toLong())
            }
        }
        val promedio = total / n
        assertTrue("Promedio por movimiento: $promedio ms", promedio < 1.0)
    }

    @Test
    fun `generar un tablero 5x5 mezclado tarda menos de 50 ms`() {
        repeat(20) { TableroInicial.generar(5, it.toLong()) } // calentamiento
        val peor = (100L until 200L).maxOf { semilla -> msDe { TableroInicial.generar(5, semilla) } }
        assertTrue("Peor generación: $peor ms", peor < 50.0)
    }
}

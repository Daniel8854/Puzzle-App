package co.edu.univalle.puzzle.motor

import kotlin.math.floor

/** Coeficientes de la fórmula de puntaje para una dificultad (SRS 3.2.3, valores propuestos). */
data class Coeficientes(val base: Int, val porSegundo: Double, val porMovimiento: Double, val porPista: Int)

/**
 * Puntaje de una partida (T-32, SRS 3.2.3), igual en todos los modos:
 *
 *   Puntos = máx(0; Base − Ts·segundos − Tm·movimientos − Tp·pistas), redondeado hacia abajo.
 *
 * Una partida no completada (rendición, tiempo agotado o abandono) vale 0.
 */
object Puntaje {

    fun coeficientes(tamano: Int): Coeficientes = when (tamano) {
        3 -> Coeficientes(base = 1000, porSegundo = 1.5, porMovimiento = 2.0, porPista = 50)
        4 -> Coeficientes(base = 2000, porSegundo = 1.0, porMovimiento = 1.5, porPista = 100)
        5 -> Coeficientes(base = 3000, porSegundo = 0.5, porMovimiento = 1.0, porPista = 150)
        else -> throw IllegalArgumentException("No hay puntaje para $tamano×$tamano")
    }

    fun calcular(tamano: Int, completada: Boolean, tiempoMs: Long, movimientos: Int, pistas: Int): Int {
        if (!completada) return 0
        val c = coeficientes(tamano)
        val puntos = c.base - c.porSegundo * (tiempoMs / 1000.0) - c.porMovimiento * movimientos - c.porPista * pistas
        return maxOf(0, floor(puntos).toInt())
    }

    fun de(tamano: Int, resultado: ResultadoPartida): Int = calcular(
        tamano = tamano,
        completada = resultado.fin == FinPartida.COMPLETADA,
        tiempoMs = resultado.tiempoMs,
        movimientos = resultado.movimientos,
        pistas = resultado.pistas
    )

    /**
     * Récord personal (SRS 3.2.3): es nuevo récord solo si supera estrictamente al anterior.
     * La primera partida completada fija el récord inicial y no se marca como nuevo récord.
     */
    fun esNuevoRecord(recordAnterior: Int?, puntos: Int): Boolean = recordAnterior != null && puntos > recordAnterior
}

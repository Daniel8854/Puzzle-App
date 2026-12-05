package co.edu.univalle.puzzle.motor

import kotlin.random.Random

/**
 * Tablero mezclado y el camino que lo produjo: [camino] tiene, en orden, la posición de la pieza
 * que se movió en cada paso partiendo del tablero resuelto. Deshacer ese camino lo resuelve, por
 * eso las pistas (T-27) lo usan como solución conocida.
 */
data class Mezclado(val tablero: Tablero, val camino: List<Int>)

// Parte del tablero resuelto y aplica movimientos válidos, así siempre tiene solución.
// La misma semilla da siempre la misma mezcla (los duelos lo necesitan).
object Mezcla {
    const val MOVIMIENTOS_MINIMOS = 50

    fun mezclarConCamino(tamano: Int, semilla: Long, movimientos: Int = MOVIMIENTOS_MINIMOS * tamano): Mezclado {
        require(movimientos >= MOVIMIENTOS_MINIMOS) { "Se necesitan al menos $MOVIMIENTOS_MINIMOS movimientos" }
        val aleatorio = Random(semilla)
        var tablero = Tablero.resuelto(tamano)
        val camino = ArrayList<Int>(movimientos + 1)
        var anteriorVacia = -1
        repeat(movimientos) {
            // No se deshace el movimiento anterior, para que la mezcla avance.
            val opciones = tablero.posicionesMovibles().filter { it != anteriorVacia }
            val elegida = opciones[aleatorio.nextInt(opciones.size)]
            anteriorVacia = tablero.posicionVacia
            tablero = tablero.mover(elegida)!!
            camino += elegida
        }
        // Nunca se entrega un tablero ya resuelto.
        if (tablero.estaResuelto()) {
            val elegida = tablero.posicionesMovibles().first()
            tablero = tablero.mover(elegida)!!
            camino += elegida
        }
        return Mezclado(tablero, camino)
    }

    fun mezclar(tamano: Int, semilla: Long, movimientos: Int = MOVIMIENTOS_MINIMOS * tamano): Tablero =
        mezclarConCamino(tamano, semilla, movimientos).tablero

    /** Tablero inicial de una partida: mezclado y validado (T-23). */
    fun mezclar(dificultad: Dificultad, semilla: Long): Tablero = TableroInicial.generar(dificultad.tamano, semilla).tablero

    // Paridad de inversiones.
    fun tieneSolucion(tablero: Tablero): Boolean {
        val piezas = tablero.comoLista().filter { it != Tablero.VACIA }
        var inversiones = 0
        for (i in piezas.indices) for (j in i + 1 until piezas.size) if (piezas[i] > piezas[j]) inversiones++
        val n = tablero.tamano
        return if (n % 2 == 1) {
            inversiones % 2 == 0
        } else {
            val filaVaciaDesdeAbajo = n - tablero.filaDe(tablero.posicionVacia)
            (inversiones + filaVaciaDesdeAbajo) % 2 == 1
        }
    }
}

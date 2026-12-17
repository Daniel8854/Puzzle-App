package co.edu.univalle.puzzle.ui.juego

import co.edu.univalle.puzzle.motor.Tablero
import co.edu.univalle.puzzle.motor.esMovible

/** Dirección en la que se desliza una pieza; [dx] y [dy] apuntan como en la pantalla (abajo es positivo). */
enum class Direccion(val dx: Int, val dy: Int, val flecha: String) {
    ARRIBA(0, -1, "↑"),
    ABAJO(0, 1, "↓"),
    IZQUIERDA(-1, 0, "←"),
    DERECHA(1, 0, "→")
}

/** Parte de la casilla que hay que arrastrar para que la pieza se mueva al soltarla. */
private const val FRACCION_MINIMA = 0.25f

/** Hacia dónde se puede mover la pieza de [posicion]; null si no está junto al hueco. */
fun Tablero.direccionAlHueco(posicion: Int): Direccion? {
    if (!esMovible(posicion)) return null
    return when {
        filaDe(posicionVacia) < filaDe(posicion) -> Direccion.ARRIBA
        filaDe(posicionVacia) > filaDe(posicion) -> Direccion.ABAJO
        columnaDe(posicionVacia) < columnaDe(posicion) -> Direccion.IZQUIERDA
        else -> Direccion.DERECHA
    }
}

/** Flecha que señala hacia el hueco desde una pieza movible (ayuda visual, RF-49); null si no se mueve. */
fun Tablero.flechaHaciaHueco(posicion: Int): String? = direccionAlHueco(posicion)?.flecha

/**
 * Cuánto se corre la pieza con el dedo: solo cuenta el arrastre hacia el hueco y nunca se sale de él.
 * Arrastrar para otro lado no la mueve.
 */
fun Direccion.avance(arrastreX: Float, arrastreY: Float, ladoPieza: Float): Float =
    (arrastreX * dx + arrastreY * dy).coerceIn(0f, ladoPieza)

/** Al soltar: si la pieza avanzó lo suficiente llega al hueco; si no, vuelve a su lugar. */
fun llegaAlHueco(avance: Float, ladoPieza: Float): Boolean = avance >= ladoPieza * FRACCION_MINIMA

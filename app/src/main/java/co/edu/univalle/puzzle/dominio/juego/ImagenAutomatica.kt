package co.edu.univalle.puzzle.dominio.juego

import kotlin.random.Random

/**
 * Imagen de cada partida nueva en Clásico y Contrarreloj (T-30, RF-52): se elige sola, al azar,
 * sin repetir ninguna de las últimas [SIN_REPETIR] jugadas. Si todas se jugaron hace poco, se usa
 * la que lleva más tiempo sin salir.
 */
object ImagenAutomatica {

    const val SIN_REPETIR = 10

    /**
     * [disponibles]: ids que se pueden jugar ya. [recientes]: ids jugados, del más reciente al más
     * antiguo. Devuelve null si no hay ninguna imagen disponible.
     */
    fun elegir(disponibles: List<String>, recientes: List<String>, aleatorio: Random = Random.Default): String? {
        if (disponibles.isEmpty()) return null
        val ultimas = recientes.distinct().take(SIN_REPETIR)
        val nuevas = disponibles.filter { it !in ultimas }
        if (nuevas.isNotEmpty()) return nuevas[aleatorio.nextInt(nuevas.size)]
        return ultimas.lastOrNull { it in disponibles } ?: disponibles.first()
    }
}

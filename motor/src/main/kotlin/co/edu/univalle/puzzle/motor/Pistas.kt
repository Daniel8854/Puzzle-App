package co.edu.univalle.puzzle.motor

object Pistas {
    /** Pistas que se pueden pedir en una partida según el tamaño: 3 en 3×3, 5 en 4×4 y 8 en 5×5 (RF-15); 10 en 6×6 y 12 en 7×7 (reto semanal). */
    fun maximo(tamano: Int): Int = when (tamano) {
        3 -> 3
        4 -> 5
        6 -> 10
        7 -> 12
        else -> 8
    }

    fun siguiente(tamano: Int, camino: List<Int>, jugadas: List<Int>): Int? {
        val recorrido = ArrayList<Tablero>()
        val indice = HashMap<Tablero, Int>()
        fun pasarPor(t: Tablero) {
            val visto = indice[t]
            if (visto != null) {
                for (i in recorrido.size - 1 downTo visto + 1) indice.remove(recorrido.removeAt(i))
            } else {
                indice[t] = recorrido.size
                recorrido += t
            }
        }
        var tablero = Tablero.resuelto(tamano)
        pasarPor(tablero)
        for (posicion in camino + jugadas) {
            tablero = requireNotNull(tablero.mover(posicion)) { "Movimiento imposible en la posición $posicion" }
            pasarPor(tablero)
        }
        if (recorrido.size < 2) return null
        return recorrido[recorrido.size - 2].posicionVacia
    }

    fun siguiente(mezclado: Mezclado, registro: List<Movimiento>): Int? =
        siguiente(mezclado.tablero.tamano, mezclado.camino, registro.map { it.posicion })
}

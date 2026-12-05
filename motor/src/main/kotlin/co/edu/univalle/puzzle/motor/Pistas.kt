package co.edu.univalle.puzzle.motor

object Pistas {
    const val MAXIMO = 2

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

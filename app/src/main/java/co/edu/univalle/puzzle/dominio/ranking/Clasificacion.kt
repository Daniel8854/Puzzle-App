package co.edu.univalle.puzzle.dominio.ranking

/** Total de un jugador en la tabla de una temporada. */
data class FilaRanking(val uid: String, val total: Int, val alcanzadoEnMs: Long)

data class Posicion(val puesto: Int, val fila: FilaRanking)

/**
 * Orden del ranking (RF-42, SRS 3.2.6): mayor total primero y, con el mismo total, queda arriba quien
 * lo alcanzó primero. Sirve igual para la temporada actual y para la archivada (T-56).
 */
object Clasificacion {
    fun ordenar(filas: List<FilaRanking>): List<Posicion> = filas
        .sortedWith(compareByDescending<FilaRanking> { it.total }.thenBy { it.alcanzadoEnMs })
        .mapIndexed { i, f -> Posicion(i + 1, f) }

    /** Los 3 del podio. */
    fun podio(filas: List<FilaRanking>): List<Posicion> = ordenar(filas).take(3)
}

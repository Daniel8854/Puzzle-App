package co.edu.univalle.puzzle.dominio.ranking

/**
 * Totales de un jugador en una temporada (T-83, RF-42): puntos de Clásico y Contrarreloj y trofeos
 * de Duelo VS. Se guarda en «temporadas/{AAAA-MM}/jugadores/{uid}»; «origen» dice qué se sumó
 * («partida:{id}» o «duelo:{id}») para que las reglas de Firestore puedan revisarlo.
 */
data class TotalTemporada(val puntos: Int = 0, val trofeos: Int = 0) {

    fun conPartida(puntosPartida: Int) = copy(puntos = puntos + puntosPartida)

    fun conDuelo(trofeosDuelo: Int) = copy(trofeos = trofeos + trofeosDuelo)

    companion object {
        fun origenPartida(id: String) = "partida:$id"
        fun origenDuelo(id: String) = "duelo:$id"
    }
}

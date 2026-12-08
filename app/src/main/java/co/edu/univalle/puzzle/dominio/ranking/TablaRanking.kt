package co.edu.univalle.puzzle.dominio.ranking

enum class PestanaRanking(val titulo: String, val porTrofeos: Boolean, val unidad: String) {
    GLOBAL("Global", false, "pts"),
    AMIGOS("Amigos", false, "pts"),
    DUELOS("Duelos VS", true, "trofeos")
}

data class FilaVista(val puesto: Int, val uid: String, val nombre: String, val avatar: Int, val total: Int)

object TablaRanking {
    fun deAmigos(totales: Collection<FilaRanking>): List<Posicion> = Clasificacion.ordenar(totales.filter { it.total > 0 })

    fun miles(n: Int): String = String.format(java.util.Locale.US, "%,d", n).replace(',', '.')
}

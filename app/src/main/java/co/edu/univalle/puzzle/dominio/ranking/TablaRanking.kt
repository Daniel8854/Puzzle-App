package co.edu.univalle.puzzle.dominio.ranking

enum class PestanaRanking(val titulo: String, val porTrofeos: Boolean, val unidad: String) {
    GLOBAL("Global", false, "pts"),
    AMIGOS("Amigos", false, "pts"),
    DUELOS("Duelos VS", true, "trofeos")
}

data class FilaVista(val puesto: Int, val uid: String, val nombre: String, val avatar: Int, val total: Int, val foto: String? = null)

object TablaRanking {
    fun deAmigos(totales: Collection<FilaRanking>): List<Posicion> = Clasificacion.ordenar(totales.filter { it.total > 0 })

    fun miles(n: Int): String = String.format(java.util.Locale.US, "%,d", n).replace(',', '.')
}

object Top10 {
    const val PUESTOS = 10

    fun texto(puesto: Int, mio: Int, decimo: Int?, unidad: String): String = when {
        puesto <= PUESTOS || decimo == null -> "Estás en el top 10"
        else -> "Te faltan ${TablaRanking.miles(decimo - mio + 1)} $unidad para el top 10"
    }

    fun sinTotal(p: PestanaRanking): String =
        if (p.porTrofeos) "Gana o empata un duelo para entrar al ranking"
        else "Completa una partida de Clásico o Contrarreloj para entrar al ranking"
}

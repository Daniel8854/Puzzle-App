package co.edu.univalle.puzzle.dominio.duelo

data class Busqueda(
    val uid: String,
    val dificultad: Int,
    val creadaEnMs: Long,
    val dueloId: String? = null
)

object Emparejamiento {
    const val ESPERA_MS = 30_000L

    const val REINTENTO_MS = 3_000L

    fun elegir(yo: String, dificultad: Int, candidatos: List<Busqueda>, ahoraMs: Long): Busqueda? =
        candidatos
            .filter { it.uid != yo && it.dificultad == dificultad && it.dueloId == null && vigente(it, ahoraMs) }
            .minByOrNull { it.creadaEnMs }

    fun vigente(b: Busqueda, ahoraMs: Long): Boolean = ahoraMs - b.creadaEnMs < ESPERA_MS

    fun restanteS(inicioMs: Long, ahoraMs: Long): Long = ((ESPERA_MS - (ahoraMs - inicioMs)).coerceAtLeast(0) + 999) / 1000
}

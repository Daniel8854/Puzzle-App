package co.edu.univalle.puzzle.dominio.perfil

import co.edu.univalle.puzzle.dominio.ranking.Temporada
import java.time.Instant

/** Lo que el perfil lee de la nube: datos públicos de la cuenta (RF-45). */
data class PerfilNube(
    val nombre: String,
    val avatar: Int,
    val codigo: String?,
    val unidoEnMs: Long?,
    /** Foto propia del avatar (T-58): miniatura JPEG en base64, o null si usa un color. */
    val foto: String? = null
)

/** Trofeos de Duelo VS: los de la temporada actual y los de todas las temporadas (RF-45). */
data class Trofeos(val temporada: Int, val total: Int)

object TextosPerfil {
    private val MESES = listOf("ene", "feb", "mar", "abr", "may", "jun", "jul", "ago", "sep", "oct", "nov", "dic")

    /** «@jugador_07», como en el Figma. */
    fun usuario(nombre: String): String = "@" + nombre.trim().lowercase().replace(' ', '_')

    /** «Se unió en sep 2026», en hora de Colombia. */
    fun unido(ms: Long): String {
        val f = Instant.ofEpochMilli(ms).atOffset(Temporada.ZONA)
        return "Se unió en ${MESES[f.monthValue - 1]} ${f.year}"
    }

    /** «1 día» o «5 días» seguidos. */
    fun racha(dias: Int): String = if (dias == 1) "1 día" else "$dias días"
}

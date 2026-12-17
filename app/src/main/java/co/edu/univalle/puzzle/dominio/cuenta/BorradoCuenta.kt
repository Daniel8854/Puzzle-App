package co.edu.univalle.puzzle.dominio.cuenta

/** Por qué no se pudo eliminar la cuenta (T-20). */
enum class ErrorBorrado(val mensaje: String) {
    CONTRASENA("La contraseña no es correcta"),
    DUELO_ACTIVO("Tienes un duelo activo. Termínalo antes de eliminar tu cuenta."),
    SIN_CONEXION("Necesitas conexión a internet para eliminar tu cuenta"),
    GOOGLE_CANCELADO("Confirma con tu cuenta de Google para continuar"),
    DESCONOCIDO("No se pudo eliminar la cuenta. Intenta de nuevo.")
}

sealed interface ResultadoBorrado {
    data object Exito : ResultadoBorrado
    data class Error(val error: ErrorBorrado) : ResultadoBorrado
}

/** Lo que Configuración y Eliminar cuenta necesitan de la cuenta. Interfaz para probar sin Firebase. */
interface CuentaParaBorrar {
    /** La cuenta entra con Google: se confirma con Google en vez de contraseña. */
    fun usaGoogle(): Boolean

    /**
     * Vuelve a confirmar quién es (contraseña, o Google con [pedirTokenGoogle]), revisa que no tenga
     * duelos activos y borra todo (RF-07).
     */
    suspend fun eliminar(contrasena: String?, pedirTokenGoogle: suspend () -> String? = { null }): ResultadoBorrado

    /** RF-05: cierra la sesión y el teléfono vuelve a los datos del invitado. */
    fun cerrarSesion()
}

/** Estados de duelo en los que no se puede eliminar la cuenta (Figma 30). */
val ESTADOS_DUELO_ACTIVO = listOf("esperando", "sala", "en_curso")

/**
 * Documentos de Firestore que se borran al eliminar la cuenta, en orden: primero lo que depende del
 * perfil y al final el perfil. El nombre y el código quedan libres para otros jugadores.
 */
fun documentosABorrar(
    uid: String,
    nombreMinusculas: String?,
    codigo: String?,
    amigos: List<String>,
    solicitudes: List<String>,
    privados: List<String>,
    /** Partidas del ranking, totales de temporada y marcas de duelos (T-79, T-83), como rutas. */
    ranking: List<String> = emptyList()
): List<String> = buildList {
    amigos.forEach { amigo ->
        add("usuarios/$uid/amigos/$amigo")
        add("usuarios/$amigo/amigos/$uid")
    }
    solicitudes.distinct().forEach { add("solicitudes/$it") }
    codigo?.let { add("codigos/$it") }
    nombreMinusculas?.let { add("nombres/$it") }
    privados.forEach { add("usuarios/$uid/privado/$it") }
    // Las marcas van antes que su total, para no dejar subcolecciones sueltas.
    addAll(ranking.sortedByDescending { it.count { c -> c == '/' } })
    add("usuarios/$uid")
}

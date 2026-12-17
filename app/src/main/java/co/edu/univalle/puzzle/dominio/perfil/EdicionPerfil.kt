package co.edu.univalle.puzzle.dominio.perfil

import co.edu.univalle.puzzle.dominio.cuenta.ValidacionCuenta

/** Cambios que pide «Editar perfil» (T-58, RF-48). [foto] es la miniatura en base64 o null sin foto. */
data class CambiosPerfil(val nombre: String?, val avatar: Int, val foto: String?)

enum class ErrorEdicion(val mensaje: String) {
    NOMBRE_EN_USO("Ese nombre ya está en uso"),
    SIN_CONEXION("No se pudo guardar. Revisa tu conexión."),
    FOTO_GRANDE("La foto es demasiado grande")
}

/**
 * Editar nombre y avatar (T-58, RF-48). El nombre nuevo cumple las reglas de RF-01 (de 3 a 20
 * caracteres, letras, números, espacios o _, y único sin importar mayúsculas). El avatar es uno de
 * los colores predefinidos o una foto propia; con el plan Spark no hay Storage, así que la foto se
 * guarda como una miniatura JPEG en base64 dentro del perfil.
 */
object EdicionPerfil {
    /** Tamaño de la miniatura de la foto, en píxeles por lado. */
    const val LADO_FOTO = 128

    /** Máximo de caracteres de la foto en base64 (las reglas de Firestore lo revisan igual). */
    const val MAX_FOTO = 24_000

    /** Mensaje de error del nombre, o null si sirve. */
    fun errorNombre(nombre: String): String? = ValidacionCuenta.nombre(nombre)

    fun clave(nombre: String): String = nombre.trim().lowercase()

    /**
     * Lo que hay que guardar respecto al perfil actual; null si no cambió nada. El nombre solo va si
     * cambió (aunque sea en mayúsculas).
     */
    fun cambios(actual: PerfilNube, nombre: String, avatar: Int, foto: String?): CambiosPerfil? {
        val limpio = nombre.trim()
        val nuevoNombre = limpio.takeIf { it != actual.nombre }
        if (nuevoNombre == null && avatar == actual.avatar && foto == actual.foto) return null
        return CambiosPerfil(nuevoNombre, avatar, foto)
    }
}

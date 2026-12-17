package co.edu.univalle.puzzle.datos.fotos

import java.io.File

/**
 * Dónde viven las fotos propias (T-84, RNF-15). Con el plan Spark no hay Cloud Storage: las fotos
 * nunca salen del teléfono. Cada cuenta tiene su carpeta dentro del almacenamiento privado de la app
 * (`files/fotos/{cuenta}`), que otras apps no pueden leer y que no entra en las copias de seguridad.
 */
object CarpetaFotos {
    const val RAIZ = "fotos"

    fun de(base: File, cuentaId: String): File {
        require(cuentaId.isNotBlank() && cuentaId.none { it == '/' || it == '\\' } && cuentaId != "..") {
            "Cuenta no válida"
        }
        return File(File(base, RAIZ), cuentaId)
    }

    /** Una ruta solo se abre si está dentro de la carpeta de esa cuenta: nunca la foto de otra. */
    fun perteneceA(ruta: String, base: File, cuentaId: String): Boolean {
        val carpeta = runCatching { de(base, cuentaId).canonicalFile }.getOrNull() ?: return false
        val archivo = File(ruta).canonicalFile
        return archivo.path.startsWith(carpeta.path + File.separator)
    }
}

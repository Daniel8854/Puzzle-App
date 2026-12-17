package co.edu.univalle.puzzle.dominio.cuenta

object ValidacionCuenta {
    const val NOMBRE_MIN = 3
    const val NOMBRE_MAX = 20
    const val CONTRASENA_MIN = 8
    const val CONTRASENA_MAX = 64

    private val patronCorreo = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
    private val patronNombre = Regex("^[A-Za-z0-9ÁÉÍÓÚÜÑáéíóúüñ_ ]+$")

    fun nombre(valor: String): String? {
        val limpio = valor.trim()
        return when {
            limpio.length < NOMBRE_MIN || limpio.length > NOMBRE_MAX ->
                "De $NOMBRE_MIN a $NOMBRE_MAX caracteres"
            !patronNombre.matches(limpio) -> "Usa solo letras, números, espacios o _"
            else -> null
        }
    }

    fun correo(valor: String): String? =
        if (patronCorreo.matches(valor.trim())) null else ErrorCuenta.CORREO_INVALIDO.mensaje

    /**
     * Contraseña fuerte (RF-01, RNF-14): de 8 a 64 caracteres con mayúscula, minúscula, número y un
     * símbolo (cualquier carácter que no sea letra, número ni espacio). Solo se exige al crearla;
     * en el login no se revisa para no bloquear cuentas existentes.
     */
    fun contrasena(valor: String): String? {
        if (valor.length < CONTRASENA_MIN) return "Mínimo $CONTRASENA_MIN caracteres"
        if (valor.length > CONTRASENA_MAX) return "Máximo $CONTRASENA_MAX caracteres"
        val faltan = buildList {
            if (valor.none { it.isUpperCase() }) add("una mayúscula")
            if (valor.none { it.isLowerCase() }) add("una minúscula")
            if (valor.none { it.isDigit() }) add("un número")
            if (valor.none { !it.isLetterOrDigit() && !it.isWhitespace() }) add("un símbolo (como ! @ # \$ %)")
        }
        return if (faltan.isEmpty()) null else "Falta " + faltan.joinToString(", ")
    }

    fun confirmacion(contrasena: String, confirmacion: String): String? =
        if (contrasena == confirmacion) null else "Las contraseñas no coinciden"

    // En el login solo se revisa que los campos no estén vacíos.
    fun loginCompleto(correo: String, contrasena: String): Boolean =
        correo.isNotBlank() && contrasena.isNotEmpty()
}

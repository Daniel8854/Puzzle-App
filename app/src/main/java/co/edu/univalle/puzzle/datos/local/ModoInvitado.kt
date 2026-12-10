package co.edu.univalle.puzzle.datos.local

import android.content.Context

/**
 * Recuerda que la persona eligió «Jugar como invitado», para no pedirlo otra vez al volver a abrir
 * la app. Se borra al cerrar sesión o eliminar la cuenta.
 */
object ModoInvitado {
    private const val ARCHIVO = "modo_invitado"
    private const val CLAVE = "activo"

    fun activo(context: Context): Boolean =
        context.applicationContext.getSharedPreferences(ARCHIVO, Context.MODE_PRIVATE).getBoolean(CLAVE, false)

    fun fijar(context: Context, activo: Boolean) {
        context.applicationContext.getSharedPreferences(ARCHIVO, Context.MODE_PRIVATE).edit().putBoolean(CLAVE, activo).apply()
    }
}

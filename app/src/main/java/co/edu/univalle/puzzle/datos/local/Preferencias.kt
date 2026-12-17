package co.edu.univalle.puzzle.datos.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

data class Preferencias(
    val sonidos: Boolean = true,
    val vibracion: Boolean = true,
    val flechasAyuda: Boolean = true,
    val numerosEnPiezas: Boolean = false,
    val notifDesafios: Boolean = true,
    val notifSolicitudes: Boolean = true,
    val notifResultados: Boolean = true,
    /** Ya vio «Cómo se juega» antes de su primera partida (T-28, RF-18). */
    val tutorialVisto: Boolean = false
)

// Cada opción se guarda con el id de la cuenta delante: «uid.sonidos».
enum class Opcion { SONIDOS, VIBRACION, FLECHAS_AYUDA, NUMEROS_EN_PIEZAS, NOTIF_DESAFIOS, NOTIF_SOLICITUDES, NOTIF_RESULTADOS, TUTORIAL_VISTO;

    fun clave(cuentaId: String) = booleanPreferencesKey("$cuentaId.${name.lowercase()}")
}

fun leerPreferencias(guardado: Preferences, cuentaId: String): Preferencias {
    val porDefecto = Preferencias()
    fun valor(opcion: Opcion, defecto: Boolean) = guardado[opcion.clave(cuentaId)] ?: defecto
    return Preferencias(
        sonidos = valor(Opcion.SONIDOS, porDefecto.sonidos),
        vibracion = valor(Opcion.VIBRACION, porDefecto.vibracion),
        flechasAyuda = valor(Opcion.FLECHAS_AYUDA, porDefecto.flechasAyuda),
        numerosEnPiezas = valor(Opcion.NUMEROS_EN_PIEZAS, porDefecto.numerosEnPiezas),
        notifDesafios = valor(Opcion.NOTIF_DESAFIOS, porDefecto.notifDesafios),
        notifSolicitudes = valor(Opcion.NOTIF_SOLICITUDES, porDefecto.notifSolicitudes),
        notifResultados = valor(Opcion.NOTIF_RESULTADOS, porDefecto.notifResultados),
        tutorialVisto = valor(Opcion.TUTORIAL_VISTO, porDefecto.tutorialVisto)
    )
}

private val Context.almacen: DataStore<Preferences> by preferencesDataStore(name = "preferencias")

class RepositorioPreferencias(context: Context) {
    private val almacen = context.applicationContext.almacen

    fun de(cuentaId: String): Flow<Preferencias> = almacen.data.map { leerPreferencias(it, cuentaId) }

    suspend fun cambiar(cuentaId: String, opcion: Opcion, activa: Boolean) {
        almacen.edit { it[opcion.clave(cuentaId)] = activa }
    }

    /** Borra las opciones guardadas de una cuenta (eliminar cuenta, T-20). */
    suspend fun borrarCuenta(cuentaId: String) {
        almacen.edit { guardado -> Opcion.entries.forEach { guardado.remove(it.clave(cuentaId)) } }
    }
}

package co.edu.univalle.puzzle.datos.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import co.edu.univalle.puzzle.ui.bienvenida.AlmacenBienvenida
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.primerUso: DataStore<Preferences> by preferencesDataStore(name = "primer_uso")

/**
 * Recuerda si el teléfono ya vio la bienvenida (T-21, RF-06). Es del teléfono y no de la cuenta:
 * se muestra solo en la primera apertura de la app.
 */
class RepositorioPrimerUso(context: Context) : AlmacenBienvenida {
    private val almacen = context.applicationContext.primerUso
    private val vista = booleanPreferencesKey("bienvenida_vista")

    override suspend fun vista(): Boolean = almacen.data.map { it[vista] ?: false }.first()

    override suspend fun marcarVista() {
        almacen.edit { it[vista] = true }
    }
}

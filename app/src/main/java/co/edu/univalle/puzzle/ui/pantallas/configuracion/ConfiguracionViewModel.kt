package co.edu.univalle.puzzle.ui.pantallas.configuracion

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import co.edu.univalle.puzzle.datos.local.Opcion
import co.edu.univalle.puzzle.datos.local.Preferencias
import co.edu.univalle.puzzle.datos.local.RepositorioPreferencias
import co.edu.univalle.puzzle.datos.local.SesionLocal
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Lo que Configuración necesita de las preferencias. Interfaz para probar sin teléfono. */
interface FuenteConfiguracion {
    fun preferencias(): Flow<Preferencias>
    suspend fun cambiar(opcion: Opcion, activa: Boolean)
    fun esInvitado(): Boolean
}

data class EstadoConfiguracion(
    val preferencias: Preferencias = Preferencias(),
    /** El invitado no recibe avisos en línea: no se le muestran esas opciones. */
    val esInvitado: Boolean = true
)

/**
 * Pantalla 22 · Configuración (T-61, RF-49). Cada interruptor se guarda al instante por cuenta
 * (RNF-08) y la partida lo aplica en cuanto cambia.
 */
class ConfiguracionViewModel(private val fuente: FuenteConfiguracion) : ViewModel() {
    private val _estado = MutableStateFlow(EstadoConfiguracion(esInvitado = fuente.esInvitado()))
    val estado: StateFlow<EstadoConfiguracion> = _estado.asStateFlow()

    init {
        viewModelScope.launch {
            fuente.preferencias().collect { p -> _estado.update { it.copy(preferencias = p) } }
        }
    }

    fun cambiar(opcion: Opcion, activa: Boolean) {
        viewModelScope.launch { runCatching { fuente.cambiar(opcion, activa) } }
    }

    companion object {
        fun fabrica(context: Context): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val repo = RepositorioPreferencias(context.applicationContext)
                ConfiguracionViewModel(object : FuenteConfiguracion {
                    override fun preferencias() = repo.de(SesionLocal.cuentaId.value)
                    override suspend fun cambiar(opcion: Opcion, activa: Boolean) = repo.cambiar(SesionLocal.cuentaId.value, opcion, activa)
                    override fun esInvitado() = SesionLocal.esInvitado
                })
            }
        }
    }
}

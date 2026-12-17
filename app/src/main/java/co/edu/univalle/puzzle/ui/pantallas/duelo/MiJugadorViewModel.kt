package co.edu.univalle.puzzle.ui.pantallas.duelo

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import co.edu.univalle.puzzle.datos.nube.Nube
import co.edu.univalle.puzzle.datos.perfil.MiJugador
import co.edu.univalle.puzzle.dominio.amigos.JugadorEncontrado
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * El jugador de esta sesión (nombre, avatar y foto) para pintar «Tú» en duelos y perfil.
 * [jugador] es null mientras carga, si no se pudo leer el perfil o si el que está en memoria es de otra cuenta.
 */
class MiJugadorViewModel(
    actual: StateFlow<JugadorEncontrado?> = MiJugador.actual,
    private val cargar: suspend () -> Unit = { MiJugador.cargar() },
    uidActual: () -> String? = { Nube.uid }
) : ViewModel() {
    val jugador: StateFlow<JugadorEncontrado?> = actual
        .map { yo -> yo?.takeIf { it.uid == uidActual() } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, actual.value?.takeIf { it.uid == uidActual() })

    init {
        viewModelScope.launch { cargar() }
    }

    companion object {
        fun fabrica(): ViewModelProvider.Factory = viewModelFactory { initializer { MiJugadorViewModel() } }
    }
}

package co.edu.univalle.puzzle.ui.pantallas.amigos

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import co.edu.univalle.puzzle.datos.duelo.FuenteDuelos
import co.edu.univalle.puzzle.dominio.amigos.JugadorEncontrado
import co.edu.univalle.puzzle.dominio.duelo.CaraACara
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class EstadoPerfilAmigo(
    val cargado: Boolean = false,
    /** null cuando ya no está en la lista de amigos. */
    val amigo: JugadorEncontrado? = null,
    val cara: CaraACara = CaraACara()
)

/** Perfil de un amigo: lee su lugar en mi lista y mis duelos con él, y deja listo el cara a cara. */
class PerfilAmigoViewModel(private val fuente: FuenteDuelos, private val uid: String) : ViewModel() {
    private val _estado = MutableStateFlow(EstadoPerfilAmigo())
    val estado: StateFlow<EstadoPerfilAmigo> = _estado.asStateFlow()

    init {
        viewModelScope.launch {
            fuente.amigos().collect { lista ->
                _estado.update { it.copy(cargado = true, amigo = lista.firstOrNull { a -> a.uid == uid }) }
            }
        }
        viewModelScope.launch {
            fuente.duelos().collect { duelos ->
                val yo = fuente.miUid() ?: return@collect
                _estado.update { it.copy(cara = CaraACara.entre(duelos, yo, uid)) }
            }
        }
    }

    companion object {
        fun fabrica(fuente: FuenteDuelos, uid: String): ViewModelProvider.Factory = viewModelFactory {
            initializer { PerfilAmigoViewModel(fuente, uid) }
        }
    }
}

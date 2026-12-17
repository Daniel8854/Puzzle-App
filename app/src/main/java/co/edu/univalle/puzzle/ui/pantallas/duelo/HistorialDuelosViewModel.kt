package co.edu.univalle.puzzle.ui.pantallas.duelo

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import co.edu.univalle.puzzle.datos.duelo.FuenteDuelos

import co.edu.univalle.puzzle.dominio.amigos.JugadorEncontrado
import co.edu.univalle.puzzle.dominio.duelo.FilaHistorial
import co.edu.univalle.puzzle.dominio.duelo.HistorialDuelos
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class EstadoHistorial(
    val cargando: Boolean = true,
    val filas: List<FilaHistorial> = emptyList(),
    val jugadores: Map<String, JugadorEncontrado> = emptyMap()
)

/** «Últimos duelos» (T-60, RF-47): los 20 más recientes con el marcador de los dos. */
class HistorialDuelosViewModel(
    private val fuente: FuenteDuelos,
    val reloj: () -> Long = System::currentTimeMillis
) : ViewModel() {
    private val _estado = MutableStateFlow(EstadoHistorial())
    val estado: StateFlow<EstadoHistorial> = _estado.asStateFlow()

    /** Los puntos de un duelo terminado ya no cambian: se leen una sola vez. */
    private val puntos = mutableMapOf<String, Map<String, Int>>()

    init {
        viewModelScope.launch {
            fuente.duelos().collect { todos ->
                val yo = fuente.miUid() ?: return@collect
                val ultimos = HistorialDuelos.ultimos(todos)
                ultimos.filter { it.id !in puntos }.forEach { d ->
                    puntos[d.id] = runCatching { fuente.puntos(d.id) }.getOrDefault(emptyMap())
                }
                val filas = ultimos.map { HistorialDuelos.fila(yo, it, puntos[it.id].orEmpty()) }
                _estado.update { it.copy(cargando = false, filas = filas) }
                val faltan = filas.map { it.rivalUid }.toSet() - _estado.value.jugadores.keys
                faltan.forEach { uid ->
                    val j = runCatching { fuente.jugador(uid) }.getOrNull() ?: return@forEach
                    _estado.update { it.copy(jugadores = it.jugadores + (uid to j)) }
                }
            }
        }
    }

    companion object {
        fun fabrica(fuente: FuenteDuelos): ViewModelProvider.Factory = viewModelFactory {
            initializer { HistorialDuelosViewModel(fuente) }
        }
    }
}

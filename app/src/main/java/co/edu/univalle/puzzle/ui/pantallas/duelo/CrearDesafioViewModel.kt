package co.edu.univalle.puzzle.ui.pantallas.duelo

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import co.edu.univalle.puzzle.datos.amigos.RepositorioAmigos
import co.edu.univalle.puzzle.dominio.amigos.JugadorEncontrado
import co.edu.univalle.puzzle.dominio.duelo.Desafios
import co.edu.univalle.puzzle.dominio.duelo.Duelo
import co.edu.univalle.puzzle.datos.duelo.FuenteDuelos
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class EstadoCrearDesafio(
    /** null mientras cargan los amigos. */
    val amigos: List<JugadorEncontrado>? = null,
    val elegido: String? = null,
    val dificultad: Int = 4,
    /** Duelo vigente del jugador: mientras exista no puede retar a nadie más (RF-23). */
    val activo: Duelo? = null,
    val miCodigo: String? = null,
    val enviando: Boolean = false,
    /** Cuando deja de ser null la pantalla abre la sala de ese duelo. */
    val creado: String? = null,
    val mensaje: String? = null
) {
    val amigoElegido: JugadorEncontrado? get() = amigos?.firstOrNull { it.uid == elegido }
    val puedeEnviar: Boolean get() = amigoElegido != null && activo == null && !enviando
}

/**
 * Pantalla 07 · Crear desafío y 25b · Duelos sin amigos (T-36, RF-23): solo salen los amigos
 * aceptados; al enviar, el retador pasa a la sala de espera.
 */
class CrearDesafioViewModel(
    private val fuente: FuenteDuelos,
    miCodigo: Flow<String?>,
    private val reloj: () -> Long = System::currentTimeMillis,
    /** Amigo que llega ya elegido desde su perfil; si no está en la lista se elige el primero. */
    private val amigoInicial: String? = null
) : ViewModel() {
    private val _estado = MutableStateFlow(EstadoCrearDesafio())
    val estado: StateFlow<EstadoCrearDesafio> = _estado.asStateFlow()

    init {
        viewModelScope.launch {
            fuente.amigos().collect { lista ->
                _estado.update { e -> e.copy(amigos = lista, elegido = e.elegido ?: lista.firstOrNull { it.uid == amigoInicial }?.uid ?: lista.firstOrNull()?.uid) }
            }
        }
        viewModelScope.launch {
            fuente.duelos().collect { duelos ->
                val yo = fuente.miUid() ?: return@collect
                _estado.update { it.copy(activo = Desafios.activo(duelos, yo, reloj())) }
            }
        }
        viewModelScope.launch { miCodigo.collect { c -> _estado.update { it.copy(miCodigo = c) } } }
    }

    fun elegir(uid: String) = _estado.update { it.copy(elegido = uid) }

    fun cambiarDificultad(tamano: Int) = _estado.update { it.copy(dificultad = tamano) }

    fun enviar() {
        val e = _estado.value
        val amigo = e.amigoElegido ?: return
        if (!e.puedeEnviar) return
        _estado.update { it.copy(enviando = true) }
        viewModelScope.launch {
            // La imagen siempre es aleatoria (RF-25): la elige el repositorio, no el retador.
            val id = runCatching { fuente.crear(amigo.uid, e.dificultad, null) }.getOrNull()
            _estado.update {
                if (id == null) it.copy(enviando = false, mensaje = "No se pudo enviar el desafío. Revisa tu conexión.")
                else it.copy(enviando = false, creado = id)
            }
        }
    }

    fun navegacionHecha() = _estado.update { it.copy(creado = null) }
    fun mensajeMostrado() = _estado.update { it.copy(mensaje = null) }

    companion object {
        fun fabrica(fuente: FuenteDuelos, amigoInicial: String? = null): ViewModelProvider.Factory = viewModelFactory {
            initializer { CrearDesafioViewModel(fuente, RepositorioAmigos().miCodigo(), amigoInicial = amigoInicial) }
        }
    }
}

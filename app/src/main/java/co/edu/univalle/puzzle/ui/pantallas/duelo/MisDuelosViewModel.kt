package co.edu.univalle.puzzle.ui.pantallas.duelo

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import co.edu.univalle.puzzle.datos.duelo.FuenteDuelos
import co.edu.univalle.puzzle.dominio.amigos.JugadorEncontrado
import co.edu.univalle.puzzle.dominio.duelo.Desafios
import co.edu.univalle.puzzle.dominio.duelo.Duelo
import co.edu.univalle.puzzle.dominio.duelo.EstadoDuelo
import co.edu.univalle.puzzle.dominio.duelo.ListaDuelos
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class PestanaDuelos(val titulo: String) { DESAFIOS("Desafíos"), HISTORIAL("Historial") }

data class EstadoMisDuelos(
    val cargando: Boolean = true,
    val lista: ListaDuelos = ListaDuelos(),
    val jugadores: Map<String, JugadorEncontrado> = emptyMap(),
    val pestana: PestanaDuelos = PestanaDuelos.DESAFIOS,
    val ahoraMs: Long = 0,
    val miUid: String? = null,
    /** Cuando deja de ser null la pantalla abre la sala de ese duelo. */
    val abrirSala: String? = null,
    val mensaje: String? = null
) {
    val totalDesafios: Int get() = lista.recibidos.size + lista.enviados.size
    fun rival(d: Duelo): JugadorEncontrado? = jugadores[if (d.retador == miUid) d.retado else d.retador]
}

/**
 * Pantalla 17 · VS · Mis duelos (T-37, RF-24): desafíos recibidos con «Aceptar» y su cuenta de
 * 2 minutos, los enviados que esperan respuesta y el historial de duelos terminados.
 */
class MisDuelosViewModel(
    private val fuente: FuenteDuelos,
    private val reloj: () -> Long = System::currentTimeMillis,
    pulsos: Flow<Unit> = cadaSegundo()
) : ViewModel() {
    private val _estado = MutableStateFlow(EstadoMisDuelos(miUid = fuente.miUid()))
    val estado: StateFlow<EstadoMisDuelos> = _estado.asStateFlow()
    private var duelos: List<Duelo> = emptyList()

    init {
        viewModelScope.launch {
            fuente.duelos().collect {
                duelos = it
                armar()
                buscarNombres(it)
            }
        }
        viewModelScope.launch { pulsos.collect { armar() } }
    }

    private fun armar() {
        val yo = _estado.value.miUid ?: return
        val ahora = reloj()
        _estado.update { it.copy(cargando = false, ahoraMs = ahora, lista = Desafios.lista(duelos, yo, ahora)) }
    }

    private suspend fun buscarNombres(lista: List<Duelo>) {
        val yo = _estado.value.miUid
        val faltan = lista.flatMap { listOf(it.retador, it.retado) }.toSet() - setOfNotNull(yo) - _estado.value.jugadores.keys
        for (uid in faltan) {
            val j = runCatching { fuente.jugador(uid) }.getOrNull() ?: continue
            _estado.update { it.copy(jugadores = it.jugadores + (uid to j)) }
        }
    }

    fun elegirPestana(p: PestanaDuelos) = _estado.update { it.copy(pestana = p) }

    /** «Aceptar» (RF-24): el retado pasa a la sala, si el desafío sigue vigente. */
    fun aceptar(d: Duelo) {
        val yo = _estado.value.miUid ?: return
        if (Desafios.disponibilidad(d, yo, reloj()) != null) {
            _estado.update { it.copy(mensaje = "El desafío ya no está disponible.") }
            return
        }
        viewModelScope.launch {
            val ok = runCatching { fuente.cambiar(d, EstadoDuelo.SALA) }.isSuccess
            _estado.update { if (ok) it.copy(abrirSala = d.id) else it.copy(mensaje = "No se pudo aceptar. Revisa tu conexión.") }
        }
    }

    fun navegacionHecha() = _estado.update { it.copy(abrirSala = null) }
    fun mensajeMostrado() = _estado.update { it.copy(mensaje = null) }

    companion object {
        fun fabrica(fuente: FuenteDuelos): ViewModelProvider.Factory = viewModelFactory {
            initializer { MisDuelosViewModel(fuente) }
        }
    }
}

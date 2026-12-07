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
import co.edu.univalle.puzzle.dominio.duelo.MotivoDuelo
import co.edu.univalle.puzzle.dominio.duelo.NoDisponible
import co.edu.univalle.puzzle.dominio.duelo.ReglasDuelo
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Historial contra un rival: «Tú 2 · Laura 1 · Última: ganaste». */
data class Historial(val ganados: Int = 0, val perdidos: Int = 0, val ultima: String? = null)

data class EstadoDesafio(
    val duelo: Duelo? = null,
    val rival: JugadorEncontrado? = null,
    val restanteMs: Long = 0,
    /** null si se puede aceptar; si no, la pantalla 15c dice por qué. */
    val noDisponible: NoDisponible? = null,
    /** Hace cuánto expiró, para «Expiró hace 10 s». */
    val expiroHaceMs: Long = 0,
    val historial: Historial = Historial(),
    val respondiendo: Boolean = false,
    val abrirSala: String? = null,
    val cerrar: Boolean = false,
    val mensaje: String? = null
)

/**
 * Pantallas 15 · Desafío recibido y 15c · Desafío no disponible (T-37, RF-24, RF-25). El retado solo
 * puede aceptar o rechazar; no elige la imagen, que se revela al empezar.
 */
class DesafioRecibidoViewModel(
    private val id: String,
    private val fuente: FuenteDuelos,
    private val reloj: () -> Long = System::currentTimeMillis,
    pulsos: Flow<Unit> = cadaSegundo()
) : ViewModel() {
    private val _estado = MutableStateFlow(EstadoDesafio())
    val estado: StateFlow<EstadoDesafio> = _estado.asStateFlow()

    init {
        viewModelScope.launch {
            fuente.duelo(id).collect { d ->
                if (d == null) return@collect
                if (_estado.value.rival == null) {
                    val rival = runCatching { fuente.jugador(d.retador) }.getOrNull()
                    _estado.update { it.copy(rival = rival) }
                }
                _estado.update { it.copy(duelo = d) }
                revisar()
            }
        }
        viewModelScope.launch {
            fuente.duelos().collect { todos ->
                val d = _estado.value.duelo ?: todos.firstOrNull { it.id == id } ?: return@collect
                _estado.update { it.copy(historial = historialContra(todos, fuente.miUid(), d.retador)) }
            }
        }
        viewModelScope.launch { pulsos.collect { revisar() } }
    }

    private fun revisar() {
        val d = _estado.value.duelo ?: return
        val yo = fuente.miUid() ?: return
        val ahora = reloj()
        _estado.update {
            it.copy(
                restanteMs = Desafios.restanteMs(d, ahora),
                noDisponible = Desafios.disponibilidad(d, yo, ahora),
                expiroHaceMs = (ahora - d.actualizadoEnMs - ReglasDuelo.ESPERA_RESPUESTA_MS).coerceAtLeast(0)
            )
        }
    }

    fun aceptar() = responder(EstadoDuelo.SALA, null)

    fun rechazar() = responder(EstadoDuelo.CANCELADO, MotivoDuelo.RECHAZADO)

    private fun responder(estado: EstadoDuelo, motivo: MotivoDuelo?) {
        val e = _estado.value
        val d = e.duelo ?: return
        if (e.noDisponible != null || e.respondiendo) return
        _estado.update { it.copy(respondiendo = true) }
        viewModelScope.launch {
            val ok = runCatching { fuente.cambiar(d, estado, motivo) }.isSuccess
            _estado.update {
                when {
                    !ok -> it.copy(respondiendo = false, mensaje = "No se pudo responder. Revisa tu conexión.")
                    estado == EstadoDuelo.SALA -> it.copy(respondiendo = false, abrirSala = d.id)
                    else -> it.copy(respondiendo = false, cerrar = true)
                }
            }
        }
    }

    fun navegacionHecha() = _estado.update { it.copy(abrirSala = null, cerrar = false) }
    fun mensajeMostrado() = _estado.update { it.copy(mensaje = null) }

    companion object {
        fun historialContra(duelos: List<Duelo>, yo: String?, rival: String): Historial {
            val contra = duelos
                .filter { it.estado == EstadoDuelo.FINALIZADO && (it.retador == rival || it.retado == rival) }
                .sortedByDescending { it.actualizadoEnMs }
            val ultima = contra.firstOrNull()?.let {
                when (it.ganador) {
                    yo -> "ganaste"
                    rival -> "perdiste"
                    else -> "empataron"
                }
            }
            return Historial(contra.count { it.ganador == yo }, contra.count { it.ganador == rival }, ultima)
        }

        fun fabrica(id: String, fuente: FuenteDuelos): ViewModelProvider.Factory = viewModelFactory {
            initializer { DesafioRecibidoViewModel(id, fuente) }
        }
    }
}

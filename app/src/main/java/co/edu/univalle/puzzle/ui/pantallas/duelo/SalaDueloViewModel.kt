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
import co.edu.univalle.puzzle.dominio.duelo.ReglasDuelo
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class EstadoSala(
    val duelo: Duelo? = null,
    val rival: JugadorEncontrado? = null,
    val soyRetador: Boolean = true,
    /** Tiempo para que el retado responda (2 min) o para que la sala empiece (30 s). */
    val restanteMs: Long = 0,
    /** Por qué se canceló, para «Desafío cancelado» (RF-24); null si sigue en pie. */
    val cancelado: String? = null,
    /** Hora del teléfono en que termina la cuenta 3-2-1 (16b, RF-26); null antes de empezar. */
    val empiezaEnMs: Long? = null
)

/**
 * Pantalla 16 · Sala de espera (T-36, RF-24): el retador espera hasta 2 minutos a que el retado
 * acepte y puede cancelar. Si nadie responde, cualquiera de los dos vence el desafío y las reglas de
 * Firestore revisan que hayan pasado los 2 minutos.
 *
 * T-38 (RF-26): cuando el retado acepta, los dos están en la sala y el retador pasa el duelo a
 * «en curso». Cada teléfono lo ve casi al mismo tiempo y cuenta 3-2-1 desde ahí, así los dos
 * tableros se habilitan con menos de 1 s de diferencia (RNF-03).
 */
class SalaDueloViewModel(
    private val id: String,
    private val fuente: FuenteDuelos,
    private val reloj: () -> Long = System::currentTimeMillis,
    pulsos: Flow<Unit> = cadaSegundo()
) : ViewModel() {
    private val _estado = MutableStateFlow(EstadoSala())
    val estado: StateFlow<EstadoSala> = _estado.asStateFlow()
    private var venciendo = false

    init {
        viewModelScope.launch {
            fuente.duelo(id).collect { d ->
                if (d == null) return@collect
                val yo = fuente.miUid()
                val soyRetador = d.retador == yo
                if (_estado.value.rival == null) {
                    val rival = runCatching { fuente.jugador(if (soyRetador) d.retado else d.retador) }.getOrNull()
                    _estado.update { it.copy(rival = rival) }
                }
                _estado.update {
                    it.copy(duelo = d, soyRetador = soyRetador, cancelado = motivoCancelado(d, soyRetador, it.rival?.nombre))
                }
                revisarTiempo()
                empezar(d, soyRetador)
            }
        }
        viewModelScope.launch { pulsos.collect { revisarTiempo() } }
    }

    private var empezando = false

    private fun empezar(d: Duelo, soyRetador: Boolean) {
        when {
            d.estado == EstadoDuelo.SALA && soyRetador && !empezando -> {
                empezando = true
                viewModelScope.launch { runCatching { fuente.cambiar(d, EstadoDuelo.EN_CURSO) } }
            }
            d.estado == EstadoDuelo.EN_CURSO && _estado.value.empiezaEnMs == null ->
                _estado.update { it.copy(empiezaEnMs = reloj() + CUENTA_MS) }
        }
    }

    private fun revisarTiempo() {
        val d = _estado.value.duelo ?: return
        val ahora = reloj()
        _estado.update { it.copy(restanteMs = Desafios.restanteMs(d, ahora)) }
        val motivo = ReglasDuelo.vencido(d, ahora) ?: return
        if (venciendo) return
        venciendo = true
        viewModelScope.launch {
            runCatching { fuente.cambiar(d, EstadoDuelo.CANCELADO, motivo) }
            venciendo = false
        }
    }

    /** «Cancelar desafío»: el retador lo cancela; si sale el retado, cuenta como rechazo. */
    fun cancelar() {
        val e = _estado.value
        val d = e.duelo ?: return
        if (d.estado != EstadoDuelo.ESPERANDO && d.estado != EstadoDuelo.SALA) return
        val motivo = if (e.soyRetador) MotivoDuelo.CANCELADO_POR_RETADOR else MotivoDuelo.RECHAZADO
        viewModelScope.launch { runCatching { fuente.cambiar(d, EstadoDuelo.CANCELADO, motivo) } }
    }

    companion object {
        /** La cuenta 3-2-1 antes de habilitar el tablero (RF-26). */
        const val CUENTA_MS = 3_000L

        fun motivoCancelado(d: Duelo, soyRetador: Boolean, rival: String?): String? {
            if (d.estado != EstadoDuelo.CANCELADO) return null
            val quien = rival?.ifBlank { null } ?: "Tu rival"
            return when (d.motivo) {
                MotivoDuelo.RECHAZADO -> if (soyRetador) "$quien rechazó tu desafío." else "Rechazaste el desafío."
                MotivoDuelo.SIN_RESPUESTA -> if (soyRetador) "$quien no respondió a tiempo." else "El desafío expiró."
                MotivoDuelo.CANCELADO_POR_RETADOR -> if (soyRetador) "Cancelaste el desafío." else "$quien canceló el desafío."
                MotivoDuelo.SALA_VENCIDA -> "La partida no empezó a tiempo."
                else -> "El duelo se canceló."
            }
        }

        fun fabrica(id: String, fuente: FuenteDuelos): ViewModelProvider.Factory = viewModelFactory {
            initializer { SalaDueloViewModel(id, fuente) }
        }
    }
}

package co.edu.univalle.puzzle.ui.juego

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import co.edu.univalle.puzzle.motor.Mezclado
import co.edu.univalle.puzzle.motor.Partida
import co.edu.univalle.puzzle.motor.Pistas
import co.edu.univalle.puzzle.motor.ResultadoPartida
import co.edu.univalle.puzzle.motor.Tablero
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class EstadoPartida(
    val partida: Partida,
    val segundosVisibles: Long,
    val pista: Int? = null
)

class PartidaViewModel(
    tablero: Tablero,
    limiteMs: Long?,
    private val reloj: () -> Long = System::currentTimeMillis,
    private val alTerminar: (ResultadoPartida) -> Unit = {},
    escopoReloj: CoroutineScope? = null,
    restaurada: Partida? = null,
    private val mezclado: Mezclado? = null
) : ViewModel() {
    private val _estado = MutableStateFlow(
        armar(restaurada?.reanudar(reloj()) ?: Partida.nueva(tablero, reloj(), limiteMs))
    )
    val estado: StateFlow<EstadoPartida> = _estado.asStateFlow()
    private var avisado = false

    init {
        (escopoReloj ?: viewModelScope).launch {
            while (isActive) {
                delay(250)
                actualizar(_estado.value.partida.revisarTiempo(reloj()))
                if (_estado.value.partida.terminada) break
            }
        }
    }

    fun mover(posicion: Int) = actualizar(_estado.value.partida.mover(posicion, reloj()))

    fun pedirPista() {
        val actual = _estado.value
        val mezcla = mezclado ?: return
        if (!actual.partida.puedePedirPista || actual.pista != null) return
        val posicion = runCatching { Pistas.siguiente(mezcla, actual.partida.registro) }.getOrNull() ?: return
        _estado.value = armar(actual.partida.usarPista()).copy(pista = posicion)
    }

    fun pausar() = actualizar(_estado.value.partida.pausar(reloj()))
    fun reanudar() = actualizar(_estado.value.partida.reanudar(reloj()))

    fun rendirse() = actualizar(_estado.value.partida.rendirse(reloj()))

    fun partidaActual(): Partida = _estado.value.partida

    private fun actualizar(partida: Partida) {
        val anterior = _estado.value
        val pista = anterior.pista.takeIf { partida.movimientos == anterior.partida.movimientos && !partida.terminada }
        _estado.value = armar(partida).copy(pista = pista)
        val resultado = partida.resultado
        if (resultado != null && !avisado) {
            avisado = true
            alTerminar(resultado)
        }
    }

    private fun armar(partida: Partida): EstadoPartida {
        val ahora = reloj()
        val ms = partida.restanteMs(ahora) ?: partida.tiempoMs(ahora)
        return EstadoPartida(partida, ms / 1000)
    }

    companion object {
        fun fabrica(
            tablero: Tablero,
            limiteMs: Long?,
            alTerminar: (ResultadoPartida) -> Unit = {},
            restaurada: Partida? = null,
            mezclado: Mezclado? = null
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer { PartidaViewModel(tablero, limiteMs, alTerminar = alTerminar, restaurada = restaurada, mezclado = mezclado) }
        }
    }
}

fun formatoReloj(segundos: Long): String = "%d:%02d".format(segundos / 60, segundos % 60)

fun formatoPuntos(puntos: Int): String =
    java.text.NumberFormat.getIntegerInstance(java.util.Locale.forLanguageTag("es-CO")).format(puntos)

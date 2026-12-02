package co.edu.univalle.puzzle.ui.pantallas.partida

import android.content.Context
import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import co.edu.univalle.puzzle.datos.progreso.ResumenPartida
import co.edu.univalle.puzzle.dominio.juego.ImagenAutomatica
import co.edu.univalle.puzzle.motor.Puntaje
import co.edu.univalle.puzzle.motor.ResultadoPartida
import co.edu.univalle.puzzle.ui.pantallas.fuenteInicio
import co.edu.univalle.puzzle.ui.pantallas.modos.CatalogoJuego
import co.edu.univalle.puzzle.ui.pantallas.modos.Jugada
import co.edu.univalle.puzzle.ui.pantallas.modos.RegistroResultados
import co.edu.univalle.puzzle.ui.pantallas.modos.catalogoJuego
import co.edu.univalle.puzzle.ui.pantallas.modos.registroResultados
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Lo que rodea al tablero: título e imagen elegida, y el resumen cuando la partida termina. */
data class EstadoEntornoPartida(
    val titulo: String = "Partida",
    val imagen: ImageBitmap? = null,
    val final: ResumenPartida? = null,
    /** Cuando deja de ser null, la pantalla abre la siguiente partida (T-32). */
    val siguiente: Jugada? = null
)

/**
 * Entorno de la partida (T-73): carga la imagen del catálogo y guarda el resultado en el teléfono
 * (T-17) con sus puntos y el récord (T-32). El tablero y el reloj los lleva
 * [co.edu.univalle.puzzle.ui.juego.PartidaViewModel].
 */
class EntornoPartidaViewModel(
    private val imagenId: String,
    private val modo: String,
    private val dificultad: Int,
    private val catalogo: CatalogoJuego,
    private val registro: RegistroResultados,
    /** Imagen para «Siguiente puzzle»; null si no hay ninguna. */
    private val elegirSiguiente: suspend () -> String? = { null }
) : ViewModel() {

    private val _estado = MutableStateFlow(EstadoEntornoPartida())
    val estado: StateFlow<EstadoEntornoPartida> = _estado.asStateFlow()

    init {
        viewModelScope.launch {
            val img = runCatching { catalogo.buscarLocal(imagenId) }.getOrNull() ?: return@launch
            _estado.update { it.copy(titulo = img.titulo) }
            val imagen = runCatching { catalogo.cargar(img) }.getOrNull()
            _estado.update { it.copy(imagen = imagen) }
        }
    }

    /** La llama el tablero al terminar (una sola vez): guarda el resultado y muestra el resumen. */
    fun terminar(resultado: ResultadoPartida) {
        viewModelScope.launch {
            // Si no se pudo guardar, igual se muestran los puntos de la partida (sin récord).
            val resumen = runCatching { registro.registrar(modo, dificultad, imagenId, resultado) }
                .getOrElse { ResumenPartida(resultado, Puntaje.de(dificultad, resultado), nuevoRecord = false) }
            _estado.update { it.copy(final = resumen) }
        }
    }

    /** «Siguiente puzzle»: mismo modo y dificultad, con otra imagen automática. */
    fun siguiente() {
        viewModelScope.launch {
            val imagen = runCatching { elegirSiguiente() }.getOrNull() ?: return@launch
            _estado.update { it.copy(siguiente = Jugada(modo, dificultad, imagen)) }
        }
    }

    fun navegacionHecha() = _estado.update { it.copy(siguiente = null) }

    companion object {
        fun fabrica(imagenId: String, modo: String, dificultad: Int, context: Context): ViewModelProvider.Factory =
            viewModelFactory {
                initializer {
                    val fuente = fuenteInicio(context)
                    EntornoPartidaViewModel(imagenId, modo, dificultad, catalogoJuego(context), registroResultados(context)) {
                        ImagenAutomatica.elegir(fuente.imagenesDisponibles(), listOf(imagenId) + fuente.imagenesRecientes())
                    }
                }
            }
    }
}

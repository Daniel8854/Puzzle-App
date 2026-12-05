package co.edu.univalle.puzzle.ui.pantallas.partida

import android.content.Context
import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import co.edu.univalle.puzzle.datos.local.Opcion
import co.edu.univalle.puzzle.datos.local.PartidaGuardada
import co.edu.univalle.puzzle.datos.local.RepositorioPreferencias
import co.edu.univalle.puzzle.datos.local.SesionLocal
import co.edu.univalle.puzzle.datos.progreso.RepositorioProgreso
import co.edu.univalle.puzzle.datos.progreso.ResumenPartida
import co.edu.univalle.puzzle.dominio.juego.ImagenAutomatica
import co.edu.univalle.puzzle.motor.Mezclado
import co.edu.univalle.puzzle.motor.Partida
import co.edu.univalle.puzzle.motor.Puntaje
import co.edu.univalle.puzzle.motor.ResultadoPartida
import co.edu.univalle.puzzle.motor.TableroInicial
import co.edu.univalle.puzzle.ui.pantallas.fuenteInicio
import co.edu.univalle.puzzle.ui.pantallas.modos.CatalogoJuego
import co.edu.univalle.puzzle.ui.pantallas.modos.Jugada
import co.edu.univalle.puzzle.ui.pantallas.modos.RegistroResultados
import co.edu.univalle.puzzle.ui.pantallas.modos.catalogoJuego
import co.edu.univalle.puzzle.ui.pantallas.modos.registroResultados
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.random.Random

data class InicioPartida(
    val semilla: Long,
    val mezclado: Mezclado,
    val restaurada: Partida? = null,
    val ronda: Int = 0
)

data class EstadoEntornoPartida(
    val titulo: String = "Partida",
    val imagen: ImageBitmap? = null,
    val inicio: InicioPartida? = null,
    val tutorial: Boolean? = null,
    val final: ResumenPartida? = null,
    val siguiente: Jugada? = null
)

interface PartidasGuardadas {
    suspend fun cargar(): PartidaGuardada?
    suspend fun guardar(partida: PartidaGuardada)
}

private object SinGuardar : PartidasGuardadas {
    override suspend fun cargar(): PartidaGuardada? = null
    override suspend fun guardar(partida: PartidaGuardada) = Unit
}

class EntornoPartidaViewModel(
    private val imagenId: String,
    private val modo: String,
    private val dificultad: Int,
    private val catalogo: CatalogoJuego,
    private val registro: RegistroResultados,
    private val continuar: Boolean = false,
    private val guardadas: PartidasGuardadas = SinGuardar,
    private val nuevaSemilla: () -> Long = { Random.nextLong() },
    private val tutorialVisto: suspend () -> Boolean = { true },
    private val marcarTutorialVisto: suspend () -> Unit = {},
    private val elegirSiguiente: suspend () -> String? = { null }
) : ViewModel() {

    private val _estado = MutableStateFlow(EstadoEntornoPartida(inicio = if (continuar) null else nuevoInicio(0)))
    val estado: StateFlow<EstadoEntornoPartida> = _estado.asStateFlow()

    init {
        viewModelScope.launch {
            val img = runCatching { catalogo.buscarLocal(imagenId) }.getOrNull() ?: return@launch
            _estado.update { it.copy(titulo = img.titulo) }
            val imagen = runCatching { catalogo.cargar(img) }.getOrNull()
            _estado.update { it.copy(imagen = imagen) }
        }
        viewModelScope.launch {
            val visto = runCatching { tutorialVisto() }.getOrDefault(true)
            _estado.update { it.copy(tutorial = !visto) }
        }
        if (continuar) {
            viewModelScope.launch {
                val guardada = runCatching { guardadas.cargar() }.getOrNull()
                    ?.takeIf { it.imagenId == imagenId && it.modo == modo && it.tamano == dificultad }
                val inicio = guardada?.let { g ->
                    runCatching { InicioPartida(g.semilla, TableroInicial.generar(dificultad, g.semilla), g.aPartida()) }.getOrNull()
                } ?: nuevoInicio(0)
                _estado.update { it.copy(inicio = inicio) }
            }
        }
    }

    private fun nuevoInicio(ronda: Int): InicioPartida {
        val semilla = nuevaSemilla()
        return InicioPartida(semilla, TableroInicial.generar(dificultad, semilla), ronda = ronda)
    }

    fun cerrarTutorial(noVolverAMostrar: Boolean) {
        _estado.update { it.copy(tutorial = false) }
        if (noVolverAMostrar) viewModelScope.launch { runCatching { marcarTutorialVisto() } }
    }

    fun reiniciar() = _estado.update { it.copy(inicio = nuevoInicio((it.inicio?.ronda ?: 0) + 1), final = null) }

    fun guardar(partida: Partida, ahoraMs: Long = System.currentTimeMillis()) {
        val inicio = _estado.value.inicio ?: return
        if (partida.terminada || _estado.value.final != null) return
        val fila = PartidaGuardada.desde(SesionLocal.cuentaId.value, modo, imagenId, partida, ahoraMs, inicio.semilla)
        viewModelScope.launch { runCatching { guardadas.guardar(fila) } }
    }

    fun terminar(resultado: ResultadoPartida) {
        viewModelScope.launch {
            val resumen = runCatching { registro.registrar(modo, dificultad, imagenId, resultado) }
                .getOrElse { ResumenPartida(resultado, Puntaje.de(dificultad, resultado), nuevoRecord = false) }
            _estado.update { it.copy(final = resumen) }
        }
    }

    fun siguiente() {
        viewModelScope.launch {
            val imagen = runCatching { elegirSiguiente() }.getOrNull() ?: return@launch
            _estado.update { it.copy(siguiente = Jugada(modo, dificultad, imagen)) }
        }
    }

    fun navegacionHecha() = _estado.update { it.copy(siguiente = null) }

    companion object {
        fun fabrica(imagenId: String, modo: String, dificultad: Int, context: Context, continuar: Boolean = false): ViewModelProvider.Factory =
            viewModelFactory {
                initializer {
                    val fuente = fuenteInicio(context)
                    val progreso = RepositorioProgreso(context.applicationContext)
                    val guardadas = object : PartidasGuardadas {
                        override suspend fun cargar() = progreso.partidaEnCurso()
                        override suspend fun guardar(partida: PartidaGuardada) = progreso.guardarEnCurso(partida)
                    }
                    val preferencias = RepositorioPreferencias(context.applicationContext)
                    EntornoPartidaViewModel(
                        imagenId, modo, dificultad, catalogoJuego(context), registroResultados(context),
                        continuar = continuar,
                        guardadas = guardadas,
                        tutorialVisto = { preferencias.de(SesionLocal.cuentaId.value).first().tutorialVisto },
                        marcarTutorialVisto = { preferencias.cambiar(SesionLocal.cuentaId.value, Opcion.TUTORIAL_VISTO, true) }
                    ) {
                        ImagenAutomatica.elegir(fuente.imagenesDisponibles(), listOf(imagenId) + fuente.imagenesRecientes())
                    }
                }
            }
    }
}

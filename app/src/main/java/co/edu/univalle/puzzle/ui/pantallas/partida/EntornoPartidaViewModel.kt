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
import co.edu.univalle.puzzle.datos.local.Preferencias
import co.edu.univalle.puzzle.datos.local.RepositorioPreferencias
import co.edu.univalle.puzzle.datos.local.SesionLocal
import co.edu.univalle.puzzle.datos.progreso.RepositorioProgreso
import co.edu.univalle.puzzle.datos.progreso.ResumenPartida
import co.edu.univalle.puzzle.dominio.juego.ImagenAutomatica
import co.edu.univalle.puzzle.motor.Dificultad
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
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.random.Random

/**
 * Con qué empieza el tablero: la mezcla de [semilla] o la partida [restaurada] que se guardó.
 * [ronda] cambia al reiniciar, para que la pantalla cree un tablero nuevo.
 */
data class InicioPartida(
    val semilla: Long,
    val mezclado: Mezclado,
    val restaurada: Partida? = null,
    val ronda: Int = 0
)

/** Lo que rodea al tablero: título, imagen, cómo empieza y el resumen cuando la partida termina. */
data class EstadoEntornoPartida(
    val titulo: String = "Partida",
    val imagen: ImageBitmap? = null,
    /** null mientras se busca la partida guardada. */
    val inicio: InicioPartida? = null,
    /** Mostrar «Cómo se juega» antes de empezar (T-28); null mientras se averigua. */
    val tutorial: Boolean? = null,
    val final: ResumenPartida? = null,
    /** Cuando deja de ser null, la pantalla abre la siguiente partida (T-32). */
    val siguiente: Jugada? = null,
    /** Mientras se baja la imagen de «Siguiente puzzle» de la API. */
    val preparandoSiguiente: Boolean = false,
    /** Sonidos, vibración y ayudas visuales de Configuración (T-61). */
    val preferencias: Preferencias = Preferencias()
)

/** Partida guardada de la cuenta (T-26, RNF-11). Interfaz para probar sin base de datos. */
interface PartidasGuardadas {
    suspend fun cargar(): PartidaGuardada?
    suspend fun guardar(partida: PartidaGuardada)
}

private object SinGuardar : PartidasGuardadas {
    override suspend fun cargar(): PartidaGuardada? = null
    override suspend fun guardar(partida: PartidaGuardada) = Unit
}

/**
 * Entorno de la partida (T-73): carga la imagen del catálogo y guarda el resultado en el teléfono
 * (T-17) con sus puntos y el récord (T-32). También decide con qué tablero se empieza, reinicia
 * con otra mezcla y guarda la partida al pausar o salir para retomarla después (T-26).
 * El tablero y el reloj los lleva [co.edu.univalle.puzzle.ui.juego.PartidaViewModel].
 */
class EntornoPartidaViewModel(
    private val imagenId: String,
    private val modo: String,
    private val dificultad: Int,
    private val catalogo: CatalogoJuego,
    private val registro: RegistroResultados,
    private val continuar: Boolean = false,
    private val guardadas: PartidasGuardadas = SinGuardar,
    private val nuevaSemilla: () -> Long = { Random.nextLong() },
    /** Si ya vio el tutorial; por defecto sí, para no mostrarlo en pruebas. */
    private val tutorialVisto: suspend () -> Boolean = { true },
    private val marcarTutorialVisto: suspend () -> Unit = {},
    private val preferencias: Flow<Preferencias> = flowOf(Preferencias()),
    /** Reto semanal: todos juegan esta mezcla, también al reiniciar. null = mezcla al azar. */
    private val semillaReto: Long? = null,
    /** Imagen para «Siguiente puzzle»; null si no hay ninguna. */
    private val elegirSiguiente: suspend () -> String? = { null }
) : ViewModel() {

    private val _estado = MutableStateFlow(EstadoEntornoPartida(inicio = if (continuar) null else nuevoInicio(0)))
    val estado: StateFlow<EstadoEntornoPartida> = _estado.asStateFlow()

    init {
        viewModelScope.launch {
            preferencias.collect { p -> _estado.update { it.copy(preferencias = p) } }
        }
        viewModelScope.launch {
            val img = runCatching { catalogo.buscarLocal(imagenId) }.getOrNull() ?: return@launch
            _estado.update { it.copy(titulo = img.titulo) }
            val imagen = runCatching { catalogo.cargar(img) }.getOrNull()
            _estado.update { it.copy(imagen = imagen) }
        }
        viewModelScope.launch {
            // RF-18: el tutorial sale una sola vez, antes de la primera partida.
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
        val semilla = semillaReto ?: nuevaSemilla()
        return InicioPartida(semilla, TableroInicial.generar(dificultad, semilla), ronda = ronda)
    }

    /** Cierra el tutorial; si [noVolverAMostrar], ya no sale antes de las próximas partidas. */
    fun cerrarTutorial(noVolverAMostrar: Boolean) {
        _estado.update { it.copy(tutorial = false) }
        if (noVolverAMostrar) viewModelScope.launch { runCatching { marcarTutorialVisto() } }
    }

    /** Reiniciar (RF-17): otra mezcla (en el reto semanal, la misma), con movimientos y tiempo en 0. */
    fun reiniciar() = _estado.update { it.copy(inicio = nuevoInicio((it.inicio?.ronda ?: 0) + 1), final = null) }

    /** Guarda la partida para retomarla (RNF-11). Una partida terminada no se guarda. */
    fun guardar(partida: Partida, ahoraMs: Long = System.currentTimeMillis()) {
        val inicio = _estado.value.inicio ?: return
        if (partida.terminada || _estado.value.final != null) return
        val fila = PartidaGuardada.desde(SesionLocal.cuentaId.value, modo, imagenId, partida, ahoraMs, inicio.semilla)
        viewModelScope.launch { runCatching { guardadas.guardar(fila) } }
    }

    /** La llama el tablero al terminar (una sola vez): guarda el resultado y muestra el resumen. */
    fun terminar(resultado: ResultadoPartida) {
        viewModelScope.launch {
            // Si no se pudo guardar, igual se muestran los puntos de la partida (sin récord).
            val semilla = _estado.value.inicio?.semilla ?: 0L
            val resumen = runCatching { registro.registrar(modo, dificultad, imagenId, semilla, resultado) }
                .getOrElse { ResumenPartida(resultado, Puntaje.de(dificultad, resultado), nuevoRecord = false) }
            _estado.update { it.copy(final = resumen) }
        }
    }

    /** «Siguiente puzzle»: mismo modo y dificultad (después del reto semanal, 5×5), con otra imagen automática (de la API si hay conexión). */
    fun siguiente() {
        if (_estado.value.preparandoSiguiente) return
        _estado.update { it.copy(preparandoSiguiente = true) }
        viewModelScope.launch {
            val imagen = runCatching { elegirSiguiente() }.getOrNull()
            _estado.update {
                if (imagen == null) it.copy(preparandoSiguiente = false)
                else it.copy(preparandoSiguiente = false, siguiente = Jugada(modo, minOf(dificultad, Dificultad.DIFICIL.tamano), imagen))
            }
        }
    }

    fun navegacionHecha() = _estado.update { it.copy(siguiente = null) }

    companion object {
        fun fabrica(
            imagenId: String, modo: String, dificultad: Int, context: Context, continuar: Boolean = false, semillaReto: Long? = null
        ): ViewModelProvider.Factory =
            viewModelFactory {
                initializer {
                    val fuente = fuenteInicio(context)
                    val catalogo = catalogoJuego(context)
                    val progreso = RepositorioProgreso(context.applicationContext)
                    val guardadas = object : PartidasGuardadas {
                        override suspend fun cargar() = progreso.partidaEnCurso()
                        override suspend fun guardar(partida: PartidaGuardada) = progreso.guardarEnCurso(partida)
                    }
                    val preferencias = RepositorioPreferencias(context.applicationContext)
                    EntornoPartidaViewModel(
                        imagenId, modo, dificultad, catalogo, registroResultados(context),
                        continuar = continuar,
                        guardadas = guardadas,
                        tutorialVisto = { preferencias.de(SesionLocal.cuentaId.value).first().tutorialVisto },
                        marcarTutorialVisto = { preferencias.cambiar(SesionLocal.cuentaId.value, Opcion.TUTORIAL_VISTO, true) },
                        preferencias = preferencias.de(SesionLocal.cuentaId.value),
                        semillaReto = semillaReto
                    ) {
                        val vistas = listOf(imagenId) + fuente.imagenesRecientes()
                        // De la API; sin conexión o sin clave, una de las incluidas.
                        catalogo.imagenAleatoriaEnLinea(vistas) ?: ImagenAutomatica.elegir(fuente.imagenesDisponibles(), vistas)
                    }
                }
            }
    }
}

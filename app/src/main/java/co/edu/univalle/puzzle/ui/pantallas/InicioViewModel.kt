package co.edu.univalle.puzzle.ui.pantallas

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import co.edu.univalle.puzzle.datos.local.SesionLocal
import co.edu.univalle.puzzle.datos.nube.Nube
import co.edu.univalle.puzzle.datos.progreso.RepositorioProgreso
import co.edu.univalle.puzzle.dominio.juego.ImagenAutomatica
import co.edu.univalle.puzzle.motor.Dificultad
import co.edu.univalle.puzzle.ui.pantallas.modos.Jugada
import co.edu.univalle.puzzle.ui.pantallas.modos.ModoJuego
import co.edu.univalle.puzzle.ui.pantallas.modos.catalogoJuego
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlin.random.Random

/** Estado de la pantalla 03 · Inicio. */
data class EstadoInicio(
    val nombre: String = "Jugador",
    val dificultad: Dificultad = Dificultad.FACIL,
    val completadas: Int = 0,
    /** Mejor puntaje por tamaño de tablero (T-32). */
    val records: Map<Int, Int> = emptyMap(),
    val preparando: Boolean = false,
    val error: String? = null,
    /** Cuando deja de ser null, la pantalla abre la partida. */
    val jugada: Jugada? = null
)

/** Lo que Inicio necesita de los datos. Es una interfaz para probar el ViewModel sin teléfono. */
interface FuenteInicio {
    /** Nombre del jugador con cuenta; null para el invitado o sin conexión. */
    suspend fun nombre(): String?

    fun completadas(): Flow<Int>

    /** Récord personal por tamaño de tablero (3, 4 o 5). */
    fun records(): Flow<Map<Int, Int>>

    /** Imágenes que se pueden jugar ya, sin descargar nada. */
    suspend fun imagenesDisponibles(): List<String>

    /** Imágenes jugadas, de la más reciente a la más antigua. */
    suspend fun imagenesRecientes(): List<String>
}

/**
 * Inicio (T-30): elige la dificultad y empieza una partida Clásica (o Contrarreloj) con una imagen
 * que se elige sola sin repetir las últimas jugadas (RF-19, RF-52).
 */
class InicioViewModel(
    private val fuente: FuenteInicio,
    private val aleatorio: Random = Random.Default
) : ViewModel() {

    private val _estado = MutableStateFlow(EstadoInicio())
    val estado: StateFlow<EstadoInicio> = _estado.asStateFlow()

    init {
        viewModelScope.launch {
            runCatching { fuente.nombre() }.getOrNull()?.let { n -> _estado.update { it.copy(nombre = n) } }
        }
        viewModelScope.launch {
            fuente.completadas().collect { n -> _estado.update { it.copy(completadas = n) } }
        }
        viewModelScope.launch {
            fuente.records().collect { r -> _estado.update { it.copy(records = r) } }
        }
    }

    fun elegirDificultad(dificultad: Dificultad) = _estado.update { it.copy(dificultad = dificultad) }

    fun jugar(modo: ModoJuego) {
        if (_estado.value.preparando) return
        _estado.update { it.copy(preparando = true, error = null) }
        viewModelScope.launch {
            val disponibles = runCatching { fuente.imagenesDisponibles() }.getOrDefault(emptyList())
            val recientes = runCatching { fuente.imagenesRecientes() }.getOrDefault(emptyList())
            val imagen = ImagenAutomatica.elegir(disponibles, recientes, aleatorio)
            _estado.update {
                if (imagen == null) it.copy(preparando = false, error = "No hay imágenes para jugar. Prueba con Mis fotos.")
                else it.copy(preparando = false, jugada = Jugada(modo.clave, it.dificultad.tamano, imagen))
            }
        }
    }

    /** La pantalla ya abrió la partida: se limpia para no abrirla otra vez al volver. */
    fun navegacionHecha() = _estado.update { it.copy(jugada = null) }

    companion object {
        fun fabrica(context: Context): ViewModelProvider.Factory = viewModelFactory {
            initializer { InicioViewModel(fuenteInicio(context)) }
        }
    }
}

/** Fuente real: catálogo (T-71), progreso en el teléfono (T-17) y perfil en Firestore. */
fun fuenteInicio(context: Context): FuenteInicio {
    val app = context.applicationContext
    val catalogo = catalogoJuego(app)
    val progreso = RepositorioProgreso(app)
    return object : FuenteInicio {
        override suspend fun nombre(): String? {
            if (SesionLocal.esInvitado || !Nube.disponible(app)) return null
            val uid = Nube.uid ?: return null
            return Nube.firestore.collection(Nube.Colecciones.USUARIOS).document(uid).get().await().getString("nombre")
        }

        override fun completadas() = progreso.completadasFlujo()

        override fun records() = progreso.recordsFlujo()

        override suspend fun imagenesDisponibles() = catalogo.todas().filter { it.disponibleSinConexion }.map { it.id }

        override suspend fun imagenesRecientes() = progreso.imagenesRecientes(ImagenAutomatica.SIN_REPETIR)
    }
}

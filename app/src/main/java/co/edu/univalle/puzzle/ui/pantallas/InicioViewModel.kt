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
import co.edu.univalle.puzzle.dominio.reto.RetoSemanal
import co.edu.univalle.puzzle.motor.Dificultad
import co.edu.univalle.puzzle.ui.pantallas.modos.Jugada
import co.edu.univalle.puzzle.ui.pantallas.modos.ModoJuego
import co.edu.univalle.puzzle.ui.pantallas.modos.catalogoJuego
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlin.random.Random

data class EstadoInicio(
    val nombre: String = "Jugador",
    val dificultad: Dificultad = Dificultad.FACIL,
    val completadas: Int = 0,
    /** Días seguidos jugando (T-33, RF-22). */
    val racha: Int = 0,
    /** Mejor puntaje por tamaño de tablero (T-32). */
    val records: Map<Int, Int> = emptyMap(),
    val preparando: Boolean = false,
    val error: String? = null,
    val enCurso: PartidaEnCurso? = null,
    val jugada: Jugada? = null,
    /** Avatar elegido (null si no hay perfil, p. ej. invitado) y foto propia en base64. */
    val avatar: Int? = null,
    val foto: String? = null,
    /** El reto de esta semana, cuánto le queda y el mejor puntaje del jugador (null si no lo ha completado). */
    val reto: RetoSemanal? = null,
    val cierreReto: String = "",
    val mejorReto: Int? = null
) {
    /** La partida guardada es la del reto de esta semana. */
    val retoEnCurso: Boolean get() = reto != null && enCurso?.semilla == reto.semilla && enCurso.tamano == reto.tamano
}

data class PartidaEnCurso(
    val modo: String,
    val tamano: Int,
    val imagenId: String,
    val movimientos: Int,
    val tiempoMs: Long,
    val piezasEnSuLugar: Int,
    val totalPiezas: Int,
    val semilla: Long = 0
)

/** El avatar del jugador: el personaje elegido y, si la puso, su foto (miniatura en base64). */
data class AvatarGuardado(val indice: Int, val foto: String?)

interface FuenteInicio {
    suspend fun nombre(): String?

    suspend fun avatar(): AvatarGuardado? = null

    fun completadas(): Flow<Int>

    /** Días seguidos con partidas completadas (T-33). */
    fun racha(): Flow<Int> = flowOf(0)

    /** Récord personal por tamaño de tablero (3, 4 o 5). */
    fun records(): Flow<Map<Int, Int>>

    fun enCurso(): Flow<PartidaEnCurso?>

    /** Mejor puntaje del jugador en el reto semanal; null si no lo ha completado. */
    fun mejorDelReto(reto: RetoSemanal): Flow<Int?> = flowOf(null)

    /** Imagen de la API para el reto (ya bajada), la misma para todos; null sin conexión. */
    suspend fun imagenDelReto(reto: RetoSemanal): String? = null

    suspend fun imagenesDisponibles(): List<String>

    suspend fun imagenesRecientes(): List<String>

    /** Imagen al azar de la API (ya bajada) para la partida automática; null si no hay conexión. */
    suspend fun imagenAleatoriaEnLinea(excluir: List<String>): String? = null
}

class InicioViewModel(
    private val fuente: FuenteInicio,
    private val aleatorio: Random = Random.Default,
    private val reloj: () -> Long = System::currentTimeMillis
) : ViewModel() {

    private val _estado = MutableStateFlow(EstadoInicio())
    val estado: StateFlow<EstadoInicio> = _estado.asStateFlow()
    private var mejorReto: Job? = null

    init {
        actualizarReto()
        viewModelScope.launch {
            runCatching { fuente.nombre() }.getOrNull()?.let { n -> _estado.update { it.copy(nombre = n) } }
        }
        viewModelScope.launch {
            fuente.completadas().collect { n -> _estado.update { it.copy(completadas = n) } }
        }
        viewModelScope.launch {
            fuente.racha().collect { d -> _estado.update { it.copy(racha = d) } }
        }
        viewModelScope.launch {
            fuente.records().collect { r -> _estado.update { it.copy(records = r) } }
        }
        viewModelScope.launch {
            fuente.enCurso().collect { p -> _estado.update { it.copy(enCurso = p) } }
        }
    }

    /** Vuelve a leer el avatar: cambia en «Editar perfil» mientras el Inicio sigue en la pila. */
    fun actualizarAvatar() {
        viewModelScope.launch {
            runCatching { fuente.avatar() }.getOrNull()?.let { a -> _estado.update { it.copy(avatar = a.indice, foto = a.foto) } }
        }
    }

    /** Se llama al volver a Inicio: cambia los días que quedan y, si ya es lunes, el reto. */
    fun actualizarReto() {
        val ahora = reloj()
        val reto = RetoSemanal.de(ahora)
        val cambio = reto != _estado.value.reto
        _estado.update {
            it.copy(reto = reto, cierreReto = reto.textoCierre(ahora), mejorReto = if (cambio) null else it.mejorReto)
        }
        if (!cambio) return
        mejorReto?.cancel()
        mejorReto = viewModelScope.launch {
            fuente.mejorDelReto(reto).collect { m -> _estado.update { it.copy(mejorReto = m) } }
        }
    }

    /** Juega el reto de la semana; si ya estaba en curso, lo continúa. */
    fun jugarReto() {
        val e = _estado.value
        val reto = e.reto ?: return
        if (e.preparando) return
        if (e.retoEnCurso) return continuar()
        _estado.update { it.copy(preparando = true, error = null) }
        viewModelScope.launch {
            // Sin conexión el tablero es el mismo, pero con una imagen incluida en la app.
            val imagen = runCatching { fuente.imagenDelReto(reto) }.getOrNull()
                ?: reto.respaldo(runCatching { fuente.imagenesDisponibles() }.getOrDefault(emptyList()))
            _estado.update {
                if (imagen == null) it.copy(preparando = false, error = "No se pudo abrir el reto. Inténtalo de nuevo.")
                else it.copy(
                    preparando = false,
                    jugada = Jugada(ModoJuego.CLASICO.clave, reto.tamano, imagen, semillaReto = reto.semilla)
                )
            }
        }
    }

    fun elegirDificultad(dificultad: Dificultad) = _estado.update { it.copy(dificultad = dificultad) }

    fun jugar(modo: ModoJuego) {
        if (_estado.value.preparando) return
        _estado.update { it.copy(preparando = true, error = null) }
        viewModelScope.launch {
            val disponibles = runCatching { fuente.imagenesDisponibles() }.getOrDefault(emptyList())
            val recientes = runCatching { fuente.imagenesRecientes() }.getOrDefault(emptyList())
            // La imagen automática sale de la API; sin conexión se usa una incluida.
            val imagen = runCatching { fuente.imagenAleatoriaEnLinea(recientes) }.getOrNull()
                ?: ImagenAutomatica.elegir(disponibles, recientes, aleatorio)
            _estado.update {
                if (imagen == null) it.copy(preparando = false, error = "No hay imágenes para jugar. Prueba con Mis fotos.")
                else it.copy(preparando = false, jugada = Jugada(modo.clave, it.dificultad.tamano, imagen))
            }
        }
    }

    fun continuar() {
        val p = _estado.value.enCurso ?: return
        val semillaReto = if (_estado.value.retoEnCurso) p.semilla else null
        _estado.update { it.copy(jugada = Jugada(p.modo, p.tamano, p.imagenId, continuar = true, semillaReto = semillaReto)) }
    }

    fun navegacionHecha() = _estado.update { it.copy(jugada = null) }

    companion object {
        fun fabrica(context: Context): ViewModelProvider.Factory = viewModelFactory {
            initializer { InicioViewModel(fuenteInicio(context)) }
        }
    }
}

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

        override suspend fun avatar(): AvatarGuardado? {
            if (SesionLocal.esInvitado || !Nube.disponible(app)) return null
            val uid = Nube.uid ?: return null
            val d = Nube.firestore.collection(Nube.Colecciones.USUARIOS).document(uid).get().await()
            return AvatarGuardado((d.getLong("avatar") ?: 0).toInt(), d.getString("foto"))
        }

        override fun completadas() = progreso.completadasFlujo()

        override fun racha() = progreso.rachaFlujo()

        override fun records() = progreso.recordsFlujo()

        override fun enCurso() = progreso.partidaEnCursoFlujo().map { g ->
            g?.let {
                val p = it.aPartida()
                PartidaEnCurso(it.modo, it.tamano, it.imagenId, it.movimientos, it.tiempoMs, p.piezasEnSuLugar, p.totalPiezas, it.semilla)
            }
        }

        override fun mejorDelReto(reto: RetoSemanal) = progreso.mejorDelReto(reto)

        override suspend fun imagenDelReto(reto: RetoSemanal) = catalogo.imagenDelReto(reto)

        override suspend fun imagenesDisponibles() = catalogo.todas().filter { it.disponibleSinConexion }.map { it.id }

        override suspend fun imagenesRecientes() = progreso.imagenesRecientes(ImagenAutomatica.SIN_REPETIR)

        override suspend fun imagenAleatoriaEnLinea(excluir: List<String>) = catalogo.imagenAleatoriaEnLinea(excluir)
    }
}

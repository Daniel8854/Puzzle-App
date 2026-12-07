package co.edu.univalle.puzzle.ui.pantallas.fotos

import android.content.Context
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import co.edu.univalle.puzzle.datos.fotos.RepositorioFotos
import co.edu.univalle.puzzle.datos.local.FotoPropia
import co.edu.univalle.puzzle.motor.Dificultad
import co.edu.univalle.puzzle.ui.pantallas.modos.Jugada
import co.edu.univalle.puzzle.ui.pantallas.modos.ModoJuego
import co.edu.univalle.puzzle.ui.pantallas.modos.dificultadDe
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** RF-36: el nombre del puzzle tiene de 1 a 30 caracteres. */
object NombrePuzzle {
    const val MAXIMO = 30

    /** Mensaje de error, o null si el nombre sirve. */
    fun error(nombre: String): String? {
        val limpio = nombre.trim()
        return when {
            limpio.isEmpty() -> "Escribe un nombre para tu puzzle"
            limpio.length > MAXIMO -> "Máximo $MAXIMO caracteres"
            else -> null
        }
    }
}

/** Lo que la pantalla 10b necesita de las fotos guardadas. Interfaz para probar sin teléfono. */
interface PuzzlesDeFotos {
    suspend fun porId(id: Long): FotoPropia?
    suspend fun imagen(foto: FotoPropia): ImageBitmap?
    suspend fun guardar(foto: FotoPropia)
    fun idDeJuego(foto: FotoPropia): String
}

data class EstadoNuevoPuzzle(
    val cargando: Boolean = true,
    val foto: FotoPropia? = null,
    val imagen: ImageBitmap? = null,
    val nombre: String = "",
    val dificultad: Dificultad = Dificultad.FACIL,
    val modo: ModoJuego = ModoJuego.CLASICO,
    val errorNombre: String? = null,
    val guardando: Boolean = false,
    val error: String? = null,
    /** Se guardó para jugarlo después: la pantalla vuelve a Mis fotos. */
    val guardado: Boolean = false,
    /** Se guardó y se juega ya. */
    val jugada: Jugada? = null
)

/**
 * Pantalla 10b · Crear puzzle desde foto (T-48, RF-36): nombre, dificultad y modo; luego jugarlo ya
 * o guardarlo en Mis fotos. Sus partidas no suman al ranking ni al récord.
 */
class NuevoPuzzleViewModel(private val fotoId: Long, private val puzzles: PuzzlesDeFotos) : ViewModel() {
    private val _estado = MutableStateFlow(EstadoNuevoPuzzle())
    val estado: StateFlow<EstadoNuevoPuzzle> = _estado.asStateFlow()

    init {
        viewModelScope.launch {
            val foto = runCatching { puzzles.porId(fotoId) }.getOrNull()
            if (foto == null) {
                _estado.update { it.copy(cargando = false, error = "No encontramos la foto") }
                return@launch
            }
            _estado.update {
                it.copy(
                    cargando = false,
                    foto = foto,
                    nombre = foto.nombre,
                    dificultad = dificultadDe(foto.cuadricula),
                    modo = ModoJuego.desde(foto.modo)
                )
            }
            val imagen = runCatching { puzzles.imagen(foto) }.getOrNull()
            _estado.update { it.copy(imagen = imagen) }
        }
    }

    fun cambiarNombre(nombre: String) = _estado.update {
        it.copy(nombre = nombre.take(NombrePuzzle.MAXIMO + 1), errorNombre = null)
    }

    fun elegirDificultad(d: Dificultad) = _estado.update { it.copy(dificultad = d) }
    fun elegirModo(m: ModoJuego) = _estado.update { it.copy(modo = m) }

    fun guardar() = crear(jugarYa = false)
    fun jugarAhora() = crear(jugarYa = true)

    private fun crear(jugarYa: Boolean) {
        val e = _estado.value
        val foto = e.foto ?: return
        if (e.guardando) return
        NombrePuzzle.error(e.nombre)?.let { err ->
            _estado.update { it.copy(errorNombre = err) }
            return
        }
        _estado.update { it.copy(guardando = true, error = null) }
        viewModelScope.launch {
            val puzzle = foto.copy(nombre = e.nombre.trim(), cuadricula = e.dificultad.tamano, modo = e.modo.clave, guardado = true)
            val ok = runCatching { puzzles.guardar(puzzle) }.isSuccess
            _estado.update {
                when {
                    !ok -> it.copy(guardando = false, error = "No se pudo guardar el puzzle. Intenta de nuevo.")
                    jugarYa -> it.copy(guardando = false, foto = puzzle, jugada = Jugada(puzzle.modo, puzzle.cuadricula, puzzles.idDeJuego(puzzle)))
                    else -> it.copy(guardando = false, foto = puzzle, guardado = true)
                }
            }
        }
    }

    fun navegacionHecha() = _estado.update { it.copy(jugada = null, guardado = false) }

    companion object {
        fun fabrica(fotoId: Long, context: Context): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val fotos = RepositorioFotos(context.applicationContext)
                NuevoPuzzleViewModel(fotoId, object : PuzzlesDeFotos {
                    override suspend fun porId(id: Long) = fotos.porId(id)
                    override suspend fun imagen(foto: FotoPropia) = fotos.cargarParaJugar(foto)?.asImageBitmap()
                    override suspend fun guardar(foto: FotoPropia) = fotos.actualizar(foto)
                    override fun idDeJuego(foto: FotoPropia) = fotos.idDeJuego(foto)
                })
            }
        }
    }
}

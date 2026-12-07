package co.edu.univalle.puzzle.ui.pantallas.misfotos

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
import co.edu.univalle.puzzle.datos.local.JugadaFoto
import co.edu.univalle.puzzle.ui.pantallas.modos.Jugada
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Pestañas de Mis fotos (RF-37). */
enum class Pestana(val titulo: String) { MIS_FOTOS("Mis fotos"), COMPLETADOS("Completados"), FAVORITOS("Favoritos") }

/** Un puzzle de la galería con lo que muestra su tarjeta. */
data class PuzzleFoto(val foto: FotoPropia, val completada: Boolean, val mejorMs: Long?, val jugada: Boolean) {
    val id: Long get() = foto.id
}

/**
 * Arma la lista de una pestaña: solo los puzzles ya creados (con nombre, T-48), del más nuevo al más
 * viejo. Completados: los que se completaron al menos una vez. Favoritos: los marcados.
 */
fun armarLista(fotos: List<FotoPropia>, jugadas: List<JugadaFoto>, pestana: Pestana, idDeJuego: (FotoPropia) -> String): List<PuzzleFoto> {
    val porImagen = jugadas.associateBy { it.imagenId }
    return fotos.filter { it.guardado }
        .sortedByDescending { it.fechaMs }
        .map { f ->
            val j = porImagen[idDeJuego(f)]
            PuzzleFoto(f, completada = j?.completada == true, mejorMs = j?.mejorMs, jugada = j != null)
        }
        .filter {
            when (pestana) {
                Pestana.MIS_FOTOS -> true
                Pestana.COMPLETADOS -> it.completada
                Pestana.FAVORITOS -> it.foto.favorito
            }
        }
}

/** Lo que Mis fotos necesita de las fotos guardadas. Interfaz para probar sin teléfono. */
interface FuenteMisFotos {
    fun fotos(): Flow<List<FotoPropia>>
    fun jugadas(): Flow<List<JugadaFoto>>
    suspend fun miniatura(foto: FotoPropia): ImageBitmap?
    suspend fun guardar(foto: FotoPropia)
    suspend fun borrar(foto: FotoPropia)
    fun idDeJuego(foto: FotoPropia): String
}

data class EstadoMisFotos(
    val cargando: Boolean = true,
    val pestana: Pestana = Pestana.MIS_FOTOS,
    val puzzles: List<PuzzleFoto> = emptyList(),
    /** Cuántos puzzles hay en total, para «12 fotos». */
    val total: Int = 0,
    val miniaturas: Map<Long, ImageBitmap> = emptyMap(),
    /** Puzzle con el menú abierto (favorito o borrar). */
    val elegido: PuzzleFoto? = null,
    val jugada: Jugada? = null
)

/** Pantalla 10 · Mis fotos y 25 · Mis fotos vacía (T-49, RF-37). */
class MisFotosViewModel(private val fuente: FuenteMisFotos) : ViewModel() {
    private val _estado = MutableStateFlow(EstadoMisFotos())
    val estado: StateFlow<EstadoMisFotos> = _estado.asStateFlow()

    private val pestana = MutableStateFlow(Pestana.MIS_FOTOS)

    init {
        viewModelScope.launch {
            combine(fuente.fotos(), fuente.jugadas(), pestana) { fotos, jugadas, p ->
                Triple(armarLista(fotos, jugadas, p, fuente::idDeJuego), fotos.count { it.guardado }, p)
            }.collect { (lista, total, p) ->
                _estado.update { it.copy(cargando = false, puzzles = lista, total = total, pestana = p) }
                cargarMiniaturas(lista)
            }
        }
    }

    private fun cargarMiniaturas(lista: List<PuzzleFoto>) {
        val faltan = lista.filter { it.id !in _estado.value.miniaturas }
        if (faltan.isEmpty()) return
        viewModelScope.launch {
            for (p in faltan) {
                val img = runCatching { fuente.miniatura(p.foto) }.getOrNull() ?: continue
                _estado.update { it.copy(miniaturas = it.miniaturas + (p.id to img)) }
            }
        }
    }

    fun elegirPestana(p: Pestana) { pestana.value = p }

    /** Tocar un puzzle lo juega con la dificultad y el modo con que se creó (RF-36). */
    fun jugar(p: PuzzleFoto) = _estado.update {
        it.copy(jugada = Jugada(p.foto.modo, p.foto.cuadricula, fuente.idDeJuego(p.foto)))
    }

    fun abrirMenu(p: PuzzleFoto) = _estado.update { it.copy(elegido = p) }
    fun cerrarMenu() = _estado.update { it.copy(elegido = null) }

    fun cambiarFavorito() {
        val p = _estado.value.elegido ?: return
        cerrarMenu()
        viewModelScope.launch { runCatching { fuente.guardar(p.foto.copy(favorito = !p.foto.favorito)) } }
    }

    fun borrar() {
        val p = _estado.value.elegido ?: return
        cerrarMenu()
        viewModelScope.launch { runCatching { fuente.borrar(p.foto) } }
    }

    fun navegacionHecha() = _estado.update { it.copy(jugada = null) }

    companion object {
        fun fabrica(context: Context): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val fotos = RepositorioFotos(context.applicationContext)
                MisFotosViewModel(object : FuenteMisFotos {
                    override fun fotos() = fotos.deLaCuenta()
                    override fun jugadas() = fotos.jugadas()
                    override suspend fun miniatura(foto: FotoPropia) = fotos.cargarParaJugar(foto)?.asImageBitmap()
                    override suspend fun guardar(foto: FotoPropia) = fotos.actualizar(foto)
                    override suspend fun borrar(foto: FotoPropia) = fotos.borrar(foto)
                    override fun idDeJuego(foto: FotoPropia) = fotos.idDeJuego(foto)
                })
            }
        }
    }
}

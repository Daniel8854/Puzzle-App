package co.edu.univalle.puzzle.ui.pantallas.modos

import android.content.Context
import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import co.edu.univalle.puzzle.datos.catalogo.ImagenCatalogo
import co.edu.univalle.puzzle.datos.catalogo.esImagenEnLinea
import co.edu.univalle.puzzle.motor.Dificultad
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class Jugada(
    val modo: String,
    val dificultad: Int,
    val imagenId: String,
    val continuar: Boolean = false,
    /** Semilla fija del reto semanal; null en una partida normal (mezcla al azar). */
    val semillaReto: Long? = null
)

/** De dónde salen las imágenes que se muestran al elegir. */
enum class FuenteImagenes { INCLUIDAS, EN_LINEA }

/** Categorías rápidas de la búsqueda en línea: el nombre que se ve y lo que se busca. */
val CategoriasEnLinea = listOf(
    "Naturaleza" to "naturaleza", "Animales" to "animales", "Ciudades" to "ciudad",
    "Arte" to "arte", "Comida" to "comida", "Espacio" to "espacio"
)

data class EstadoModos(
    val imagenes: List<ImagenCatalogo> = emptyList(),
    val miniaturas: Map<String, ImageBitmap> = emptyMap(),
    val eleccion: Eleccion = Eleccion(),
    val descargando: Boolean = false,
    val error: String? = null,
    val viendoImagenes: Boolean = false,
    val jugada: Jugada? = null,
    val fuente: FuenteImagenes = FuenteImagenes.INCLUIDAS,
    /** false si falta la clave de la API: la pestaña «En línea» avisa en vez de buscar. */
    val enLineaDisponible: Boolean = false,
    /** Lo último que se buscó (una categoría o el texto del jugador). */
    val consulta: String = "",
    val resultadosEnLinea: List<ImagenCatalogo> = emptyList(),
    val buscando: Boolean = false,
    val errorEnLinea: String? = null,
    val pagina: Int = 1,
    val hayMas: Boolean = false
) {
    /** Las imágenes que se ven ahora, según la pestaña. */
    val visibles: List<ImagenCatalogo>
        get() = if (fuente == FuenteImagenes.EN_LINEA) resultadosEnLinea else imagenes

    /** La imagen marcada en la cuadrícula, sea incluida o de internet. */
    val imagenElegida: ImagenCatalogo?
        get() = (imagenes + resultadosEnLinea).firstOrNull { it.id == eleccion.imagenId }
}

/** [inicial]: modo y dificultad ya decididos (Pausa, Inicio); entonces abre directo en «Elegir imagen». */
class ModosViewModel(private val catalogo: CatalogoJuego, inicial: Eleccion? = null) : ViewModel() {

    private val _estado = MutableStateFlow(EstadoModos(eleccion = inicial ?: Eleccion(), viendoImagenes = inicial != null))
    val estado: StateFlow<EstadoModos> = _estado.asStateFlow()

    init {
        _estado.update { it.copy(enLineaDisponible = catalogo.enLineaDisponible) }
        viewModelScope.launch {
            val imagenes = runCatching { catalogo.todas() }.getOrDefault(emptyList())
            _estado.update {
                it.copy(imagenes = imagenes, eleccion = it.eleccion.copy(imagenId = imagenes.firstOrNull()?.id))
            }
            imagenes.filter { it.disponibleSinConexion }.forEach { img ->
                runCatching { catalogo.cargar(img) }.getOrNull()?.let { mini ->
                    _estado.update { it.copy(miniaturas = it.miniaturas + (img.id to mini)) }
                }
            }
        }
    }

    fun elegirModo(modo: ModoJuego) =
        _estado.update { it.copy(eleccion = it.eleccion.copy(modo = modo), viendoImagenes = true) }

    fun volverAModos() = _estado.update { it.copy(viendoImagenes = false, error = null) }
    fun elegirDificultad(d: Dificultad) = _estado.update { it.copy(eleccion = it.eleccion.copy(dificultad = d)) }
    fun elegirFuente(fuente: FuenteImagenes) {
        _estado.update { it.copy(fuente = fuente) }
        val e = _estado.value
        if (fuente == FuenteImagenes.EN_LINEA && e.enLineaDisponible && e.resultadosEnLinea.isEmpty() && !e.buscando) {
            buscar(CategoriasEnLinea.first().second)
        }
    }

    /** Busca en internet desde la primera página; [consulta] es una categoría o lo que escribió el jugador. */
    fun buscar(consulta: String) = cargarPagina(consulta.trim().ifBlank { CategoriasEnLinea.first().second }, 1)

    fun verMas() {
        val e = _estado.value
        if (e.hayMas && !e.buscando) cargarPagina(e.consulta, e.pagina + 1)
    }

    private fun cargarPagina(consulta: String, pagina: Int) {
        _estado.update {
            it.copy(
                consulta = consulta, buscando = true, errorEnLinea = null,
                resultadosEnLinea = if (pagina == 1) emptyList() else it.resultadosEnLinea
            )
        }
        viewModelScope.launch {
            val nuevas = runCatching { catalogo.buscarEnLinea(consulta, pagina) }
            _estado.update { e ->
                if (e.consulta != consulta) return@update e // llegó tarde: ya buscó otra cosa
                nuevas.fold(
                    onSuccess = { lista ->
                        val vistas = e.resultadosEnLinea.map { it.id }.toSet()
                        val elegida = e.eleccion.imagenId
                        val perdida = pagina == 1 && elegida != null && esImagenEnLinea(elegida) && lista.none { it.id == elegida }
                        e.copy(
                            eleccion = if (perdida) e.eleccion.copy(imagenId = null) else e.eleccion,
                            buscando = false, pagina = pagina,
                            resultadosEnLinea = e.resultadosEnLinea + lista.filter { it.id !in vistas },
                            hayMas = lista.size >= 20,
                            errorEnLinea = if (pagina == 1 && lista.isEmpty()) "No encontramos imágenes para «$consulta»." else null
                        )
                    },
                    onFailure = { e.copy(buscando = false, errorEnLinea = "No se pudo buscar. Revisa tu conexión.") }
                )
            }
        }
    }

    fun elegirImagen(id: String) = _estado.update { it.copy(eleccion = it.eleccion.copy(imagenId = id)) }

    fun jugar() {
        val e = _estado.value
        if (!e.eleccion.lista || e.descargando) return
        val img = e.imagenElegida ?: return
        _estado.update { it.copy(descargando = true, error = null) }
        viewModelScope.launch {
            val lista = runCatching { catalogo.descargar(img) }.getOrNull()
            _estado.update {
                if (lista == null) it.copy(descargando = false, error = "No se pudo descargar la imagen. Revisa tu conexión.")
                else it.copy(
                    descargando = false,
                    jugada = Jugada(it.eleccion.modo.clave, it.eleccion.dificultad.tamano, lista.id)
                )
            }
        }
    }

    fun navegacionHecha() = _estado.update { it.copy(jugada = null) }

    companion object {
        fun fabrica(context: Context, inicial: Eleccion? = null): ViewModelProvider.Factory = viewModelFactory {
            initializer { ModosViewModel(catalogoJuego(context), inicial) }
        }
    }
}

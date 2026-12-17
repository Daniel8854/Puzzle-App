package co.edu.univalle.puzzle.ui.pantallas.modos

import android.content.Context
import co.edu.univalle.puzzle.datos.ranking.SincronizadorResultados
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import co.edu.univalle.puzzle.datos.catalogo.FuentePixabay
import co.edu.univalle.puzzle.datos.catalogo.ImagenCatalogo
import co.edu.univalle.puzzle.datos.catalogo.RepositorioCatalogo
import co.edu.univalle.puzzle.datos.progreso.RepositorioProgreso
import co.edu.univalle.puzzle.datos.progreso.ResumenPartida
import co.edu.univalle.puzzle.datos.progreso.esFotoPropia
import co.edu.univalle.puzzle.datos.fotos.RepositorioFotos
import co.edu.univalle.puzzle.datos.catalogo.Ubicacion
import co.edu.univalle.puzzle.motor.ResultadoPartida
import co.edu.univalle.puzzle.datos.logros.RepositorioLogros
import co.edu.univalle.puzzle.dominio.perfil.ReglasLogros
import co.edu.univalle.puzzle.dominio.reto.RetoSemanal
import kotlinx.coroutines.flow.first

/**
 * Lo que Modos y Partida necesitan del catálogo (T-71). Es una interfaz para probar los
 * ViewModels con datos falsos, sin teléfono ni red.
 */
interface CatalogoJuego {
    suspend fun todas(): List<ImagenCatalogo>
    suspend fun descargar(imagen: ImagenCatalogo): ImagenCatalogo
    suspend fun buscarLocal(id: String): ImagenCatalogo?
    suspend fun cargar(imagen: ImagenCatalogo): ImageBitmap?

    /** true cuando la app tiene la clave de la API y se pueden buscar más imágenes en internet. */
    val enLineaDisponible: Boolean get() = false

    /** Busca imágenes en internet (Pixabay). Falla si no hay conexión. */
    suspend fun buscarEnLinea(consulta: String, pagina: Int): List<ImagenCatalogo> = emptyList()

    /** Imagen al azar de la API, ya bajada, sin repetir las [excluir]; null sin conexión o sin clave. */
    suspend fun imagenAleatoriaEnLinea(excluir: List<String> = emptyList()): String? = null

    /** Imagen de la API para el reto semanal, la misma para todos; null sin conexión o sin clave. */
    suspend fun imagenDelReto(reto: RetoSemanal): String? = null
}

/**
 * Guarda el resultado de una partida (T-17) con la imagen jugada (T-30) y devuelve puntos y récord
 * (T-32). La [semilla] permite reproducir y validar la partida antes de subirla (T-79).
 */
fun interface RegistroResultados {
    suspend fun registrar(modo: String, dificultad: Int, imagenId: String, semilla: Long, resultado: ResultadoPartida): ResumenPartida
}

/** Catálogo con la API de Pixabay (si la clave está en local.properties) y las imágenes incluidas. */
fun repositorioCatalogo(context: Context): RepositorioCatalogo =
    RepositorioCatalogo(context.applicationContext, FuentePixabay(co.edu.univalle.puzzle.BuildConfig.PIXABAY_API_KEY))

/**
 * Catálogo real: el repositorio de T-71. Las fotos propias («foto:7») se buscan en Mis fotos (T-48)
 * y nunca se listan en [todas], así no salen en la imagen automática ni en los duelos (RNF-15).
 */
fun catalogoJuego(context: Context): CatalogoJuego {
    val repositorio = repositorioCatalogo(context)
    val fotos = RepositorioFotos(context.applicationContext)
    return object : CatalogoJuego {
        override val enLineaDisponible get() = repositorio.enLineaDisponible
        override suspend fun todas() = repositorio.todas()
        override suspend fun buscarEnLinea(consulta: String, pagina: Int) = repositorio.buscarEnLinea(consulta, pagina)
        override suspend fun imagenAleatoriaEnLinea(excluir: List<String>) = repositorio.imagenAleatoriaEnLinea(excluir = excluir)
        override suspend fun imagenDelReto(reto: RetoSemanal) = repositorio.imagenDelReto(reto)
        override suspend fun descargar(imagen: ImagenCatalogo) = repositorio.descargar(imagen)
        override suspend fun buscarLocal(id: String): ImagenCatalogo? {
            // Una imagen de Pixabay que el teléfono aún no tiene (duelo) se baja por su id.
            if (!esFotoPropia(id)) return repositorio.resolver(id)
            val foto = fotos.porIdDeJuego(id) ?: return null
            return ImagenCatalogo(id, foto.nombre.ifBlank { "Mi foto" }, "", "", "", Ubicacion.DESCARGADA, foto.rutaRecorte ?: foto.rutaLocal)
        }
        override suspend fun cargar(imagen: ImagenCatalogo): ImageBitmap? {
            if (!esFotoPropia(imagen.id)) return repositorio.cargar(imagen)?.asImageBitmap()
            val foto = fotos.porIdDeJuego(imagen.id) ?: return null
            return fotos.cargarParaJugar(foto)?.asImageBitmap()
        }
    }
}

/** Registro real: el progreso en el teléfono de T-17 y la subida al ranking de la temporada (T-83). */
fun registroResultados(context: Context): RegistroResultados {
    val app = context.applicationContext
    val progreso = RepositorioProgreso(app)
    val logros = RepositorioLogros(app)
    return RegistroResultados { modo, dificultad, imagenId, semilla, resultado ->
        // Queda pendiente en el teléfono y se sube ahora o al volver la conexión (T-35).
        val resumen = progreso.registrar(modo, dificultad, resultado, imagenId, semilla = semilla) { SincronizadorResultados.pedir(app) }
        // T-59: logros que cumple esta partida (la racha ya la cuenta).
        val nuevos = runCatching {
            val racha = progreso.rachaFlujo().first()
            logros.otorgar(ReglasLogros.porPartida(modo, dificultad, resultado, racha))
        }.getOrDefault(emptyList())
        resumen.copy(logrosNuevos = nuevos)
    }
}

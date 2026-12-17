package co.edu.univalle.puzzle.datos.catalogo

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/** Prefijo de las imágenes que vienen de Pixabay: «pixabay:12345». */
const val PREFIJO_PIXABAY = "pixabay:"

fun esImagenEnLinea(imagenId: String): Boolean = imagenId.startsWith(PREFIJO_PIXABAY)

/**
 * Lo que el catálogo necesita de una fuente de imágenes en internet. Es una interfaz para probar
 * sin red y para poder cambiar de proveedor sin tocar el resto de la app.
 */
interface FuenteEnLinea {
    /** false cuando falta la clave de la API: la app sigue funcionando solo con las incluidas. */
    val disponible: Boolean
    suspend fun buscar(consulta: String, pagina: Int): List<ImagenCatalogo>
    /** Muchas imágenes buenas de un [tema], para el sorteo del reto semanal. */
    suspend fun destacadas(tema: String): List<ImagenCatalogo> = buscar(tema, 1)
    suspend fun porId(id: String): ImagenCatalogo?
    suspend fun bajar(direccion: String): ByteArray
}

/**
 * API de Pixabay (https://pixabay.com/api/docs/). Solo fotos, con búsqueda segura activada.
 * La clave se lee de local.properties (PIXABAY_API_KEY) y no se sube al repositorio.
 */
class FuentePixabay(private val clave: String) : FuenteEnLinea {

    override val disponible: Boolean get() = clave.isNotBlank()

    override suspend fun buscar(consulta: String, pagina: Int): List<ImagenCatalogo> {
        val q = URLEncoder.encode(consulta.trim(), "UTF-8")
        return leer("q=$q&page=$pagina&per_page=$POR_PAGINA&order=popular")
    }

    /** Las premiadas por los editores de Pixabay: son de buena calidad y la lista cambia poco. */
    override suspend fun destacadas(tema: String): List<ImagenCatalogo> {
        val q = URLEncoder.encode(tema, "UTF-8")
        return leer("q=$q&per_page=$MAXIMO_API&order=popular&editors_choice=true")
            .ifEmpty { leer("q=$q&per_page=$MAXIMO_API&order=popular") }
    }

    override suspend fun porId(id: String): ImagenCatalogo? {
        val numero = id.removePrefix(PREFIJO_PIXABAY).toLongOrNull() ?: return null
        return leer("id=$numero").firstOrNull()
    }

    override suspend fun bajar(direccion: String): ByteArray = withContext(Dispatchers.IO) {
        // Solo se bajan imágenes de Pixabay: la dirección viene de la respuesta de la API.
        require(esDireccionDePixabay(direccion)) { "Dirección no permitida" }
        abrir(direccion).use { it.readBytes() }
    }

    private suspend fun leer(parametros: String): List<ImagenCatalogo> = withContext(Dispatchers.IO) {
        check(disponible) { "Falta la clave de Pixabay" }
        val url = "$BASE?key=$clave&image_type=photo&safesearch=true&lang=es&$parametros"
        val texto = abrir(url).use { it.bufferedReader().readText() }
        leerRespuesta(texto)
    }

    private fun abrir(direccion: String) = (URL(direccion).openConnection() as HttpURLConnection).run {
        connectTimeout = 10_000
        readTimeout = 15_000
        if (responseCode !in 200..299) {
            disconnect()
            error("Pixabay respondió $responseCode")
        }
        inputStream
    }

    companion object {
        private const val BASE = "https://pixabay.com/api/"
        const val POR_PAGINA = 24
        private const val MAXIMO_API = 200

        fun esDireccionDePixabay(direccion: String): Boolean =
            Regex("^https://([a-z0-9-]+\\.)*pixabay\\.com/.*").matches(direccion)

        /** Convierte la respuesta JSON de Pixabay en imágenes del catálogo (en la nube, sin bajar). */
        fun leerRespuesta(json: String): List<ImagenCatalogo> {
            val hits = JSONObject(json).optJSONArray("hits") ?: return emptyList()
            return (0 until hits.length()).mapNotNull { i ->
                val o = hits.getJSONObject(i)
                val id = o.optLong("id", -1).takeIf { it > 0 } ?: return@mapNotNull null
                val grande = o.optString("largeImageURL").ifBlank { o.optString("webformatURL") }
                if (grande.isBlank() || !esDireccionDePixabay(grande)) return@mapNotNull null
                val etiquetas = o.optString("tags").split(',').map { it.trim() }.filter { it.isNotEmpty() }
                ImagenCatalogo(
                    id = PREFIJO_PIXABAY + id,
                    titulo = etiquetas.firstOrNull()?.replaceFirstChar { it.uppercase() } ?: "Imagen de Pixabay",
                    autor = o.optString("user").ifBlank { "Pixabay" },
                    origen = o.optString("pageURL").ifBlank { "https://pixabay.com" },
                    licencia = "Pixabay Content License",
                    ubicacion = Ubicacion.EN_LA_NUBE,
                    ruta = grande,
                    vista = o.optString("webformatURL").ifBlank { o.optString("previewURL") }
                )
            }
        }
    }
}

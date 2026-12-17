package co.edu.univalle.puzzle.datos.catalogo

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import co.edu.univalle.puzzle.dominio.juego.ImagenAutomatica
import co.edu.univalle.puzzle.dominio.reto.RetoSemanal
import kotlin.random.Random
import org.json.JSONObject
import java.io.File

/**
 * Catálogo de imágenes del juego (T-71).
 *
 * - Incluidas: vienen de Pixabay, elegidas por el equipo, con su autor y origen en
 *   assets/catalogo/incluidas.json. Van dentro de la app, así se juega sin conexión (RNF-13).
 * - En línea: si hay clave de la API de Pixabay se pueden buscar más imágenes. Al elegir una se baja,
 *   se recorta cuadrada (1080 px como máximo) y se guarda en el teléfono; así se juega sin conexión
 *   y los dos jugadores de un duelo arman exactamente la misma imagen (se baja por su id).
 * - herramientas/catalogo/preparar.js deja las incluidas en 1080×1080 y con máximo 500 KB (RNF-06).
 */
class RepositorioCatalogo(context: Context, private val enLinea: FuenteEnLinea? = null) {

    private val app = context.applicationContext
    private val carpeta get() = File(app.filesDir, "catalogo_nube").apply { mkdirs() }

    fun incluidas(): List<ImagenCatalogo> =
        ImagenCatalogo.leerIncluidas(app.assets.open("catalogo/incluidas.json").bufferedReader().use { it.readText() })

    /** Las imágenes incluidas: siempre están disponibles, con o sin conexión. */
    suspend fun todas(): List<ImagenCatalogo> = withContext(Dispatchers.IO) { incluidas() }

    val enLineaDisponible: Boolean get() = enLinea?.disponible == true

    /** Busca imágenes en internet. Falla si no hay conexión; quien llama decide qué mostrar. */
    suspend fun buscarEnLinea(consulta: String, pagina: Int): List<ImagenCatalogo> =
        enLinea?.takeIf { it.disponible }?.buscar(consulta, pagina) ?: emptyList()

    /**
     * Imagen de un duelo (RF-25): siempre al azar, nadie la elige. Sale de la API de Pixabay (tema y página
     * al azar) y se baja ya, así el retador la tiene lista y el rival la baja por su id. Sin conexión o sin
     * clave se usa una incluida al azar para que el duelo nunca se quede sin imagen.
     */
    suspend fun imagenAleatoriaParaDuelo(aleatorio: Random = Random.Default): String =
        imagenAleatoriaEnLinea(aleatorio)
            ?: ImagenAutomatica.elegir(todas().map { it.id }, emptyList(), aleatorio) ?: error("Sin imágenes")

    /**
     * Una imagen al azar de la API de Pixabay (tema y página al azar), ya bajada y lista para jugar, o null si
     * no hay clave, no hay conexión o la API tarda más de [TIEMPO_API_MS]; quien llama decide el respaldo.
     * No repite ninguna de las [excluir] (las jugadas hace poco).
     */
    suspend fun imagenAleatoriaEnLinea(aleatorio: Random = Random.Default, excluir: Collection<String> = emptyList()): String? {
        if (!enLineaDisponible) return null
        return withTimeoutOrNull(TIEMPO_API_MS) {
            runCatching {
                val tema = TEMAS_DUELO[aleatorio.nextInt(TEMAS_DUELO.size)]
                val candidatas = buscarEnLinea(tema, aleatorio.nextInt(1, 6)).ifEmpty { buscarEnLinea(tema, 1) }
                    .filter { it.id !in excluir }
                candidatas.takeIf { it.isNotEmpty() }?.let { descargar(it[aleatorio.nextInt(it.size)]).id }
            }.getOrNull()
        }
    }

    /**
     * Imagen del reto semanal, sacada de la API y ya bajada. La primera vez que sale se anota, así no cambia
     * durante la semana en este teléfono. null sin conexión o sin clave; quien llama decide el respaldo.
     */
    suspend fun imagenDelReto(reto: RetoSemanal): String? = withContext(Dispatchers.IO) {
        val nota = File(carpeta, "reto.txt")
        val anotada = runCatching { nota.readText().split(' ') }.getOrNull()
            ?.takeIf { it.size == 2 && it[0] == "${reto.semilla}" }?.get(1)
        withTimeoutOrNull(TIEMPO_API_MS) {
            runCatching {
                if (anotada != null) return@runCatching resolver(anotada)?.id
                val fuente = enLinea?.takeIf { it.disponible } ?: return@runCatching null
                val candidatas = fuente.destacadas(reto.tema)
                val ganadora = reto.sortear(candidatas.map { it.id }) ?: return@runCatching null
                descargar(candidatas.first { it.id == ganadora }).id.also { nota.writeText("${reto.semilla} $it") }
            }.getOrNull()
        }
    }

    /** Deja la imagen lista para jugar: las de la nube se bajan una sola vez y quedan guardadas. */
    suspend fun descargar(imagen: ImagenCatalogo): ImagenCatalogo {
        if (imagen.ubicacion != Ubicacion.EN_LA_NUBE) return imagen
        val fuente = enLinea ?: error("Sin fuente en línea")
        return withContext(Dispatchers.IO) {
            val archivo = archivoDe(imagen.id)
            if (!archivo.exists()) {
                guardarCuadrada(fuente.bajar(imagen.ruta), archivo)
                File(archivo.path + ".json").writeText(
                    JSONObject().put("titulo", imagen.titulo).put("autor", imagen.autor)
                        .put("origen", imagen.origen).put("licencia", imagen.licencia).toString()
                )
                limpiarAntiguas()
            }
            conservada(imagen.id, archivo)
        }
    }

    /** Busca una imagen por id entre las incluidas y las que ya se bajaron. */
    suspend fun buscarLocal(id: String): ImagenCatalogo? = withContext(Dispatchers.IO) {
        if (esImagenEnLinea(id)) archivoDe(id).takeIf { it.exists() }?.let { conservada(id, it) }
        else incluidas().firstOrNull { it.id == id }
    }

    /**
     * Como [buscarLocal], pero si es una imagen de Pixabay que este teléfono todavía no tiene, la baja
     * por su id. Así el rival de un duelo recibe la misma imagen que eligió el retador.
     */
    suspend fun resolver(id: String): ImagenCatalogo? {
        buscarLocal(id)?.let { return it }
        if (!esImagenEnLinea(id)) return null
        val fuente = enLinea?.takeIf { it.disponible } ?: return null
        val remota = fuente.porId(id) ?: return null
        return descargar(remota)
    }

    /** Carga la imagen para dibujar el tablero. */
    suspend fun cargar(imagen: ImagenCatalogo): Bitmap? = withContext(Dispatchers.IO) {
        when (imagen.ubicacion) {
            Ubicacion.INCLUIDA -> app.assets.open(imagen.ruta).use { BitmapFactory.decodeStream(it) }
            Ubicacion.DESCARGADA -> BitmapFactory.decodeFile(imagen.ruta)
            Ubicacion.EN_LA_NUBE -> null
        }
    }

    private fun archivoDe(id: String) = File(carpeta, id.replace(Regex("[^A-Za-z0-9_-]"), "_") + ".jpg")

    private fun conservada(id: String, archivo: File): ImagenCatalogo {
        val meta = runCatching { JSONObject(File(archivo.path + ".json").readText()) }.getOrNull()
        return ImagenCatalogo(
            id = id,
            titulo = meta?.optString("titulo").orEmpty().ifBlank { "Imagen de Pixabay" },
            autor = meta?.optString("autor").orEmpty().ifBlank { "Pixabay" },
            origen = meta?.optString("origen").orEmpty().ifBlank { "https://pixabay.com" },
            licencia = "Pixabay Content License",
            ubicacion = Ubicacion.DESCARGADA,
            ruta = archivo.path
        )
    }

    /** Recorta el centro en cuadrado y lo reduce a [LADO_MAXIMO]; el mismo resultado en cualquier teléfono. */
    private fun guardarCuadrada(bytes: ByteArray, destino: File) {
        val original = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: error("Imagen no válida")
        val lado = minOf(original.width, original.height)
        val cuadrada = Bitmap.createBitmap(original, (original.width - lado) / 2, (original.height - lado) / 2, lado, lado)
        val final = if (lado > LADO_MAXIMO) Bitmap.createScaledBitmap(cuadrada, LADO_MAXIMO, LADO_MAXIMO, true) else cuadrada
        val temporal = File(destino.path + ".tmp")
        temporal.outputStream().use { final.compress(Bitmap.CompressFormat.JPEG, 88, it) }
        check(temporal.renameTo(destino)) { "No se pudo guardar la imagen" }
    }

    /** Guarda como máximo [MAXIMO_GUARDADAS] imágenes bajadas: borra las más viejas. */
    private fun limpiarAntiguas() {
        val jpg = carpeta.listFiles { f -> f.extension == "jpg" }?.sortedBy { it.lastModified() } ?: return
        jpg.dropLast(MAXIMO_GUARDADAS).forEach { it.delete(); File(it.path + ".json").delete() }
    }

    private companion object {
        const val LADO_MAXIMO = 1080
        const val MAXIMO_GUARDADAS = 40
        const val TIEMPO_API_MS = 10_000L
        val TEMAS_DUELO = listOf("naturaleza", "animales", "ciudad", "arte", "comida", "espacio", "paisaje", "montañas", "playa")
    }
}

package co.edu.univalle.puzzle.datos.fotos

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.exifinterface.media.ExifInterface
import co.edu.univalle.puzzle.datos.local.BaseDatosPuzzle
import co.edu.univalle.puzzle.datos.local.FotoPropia
import co.edu.univalle.puzzle.datos.local.JugadaFoto
import co.edu.univalle.puzzle.datos.local.SesionLocal
import co.edu.univalle.puzzle.datos.progreso.PREFIJO_FOTO
import co.edu.univalle.puzzle.datos.progreso.esFotoPropia
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File

interface AlmacenFotos {
    fun nuevoArchivoCamara(): Uri

    suspend fun guardar(origen: String): Long

    suspend fun porId(id: Long): FotoPropia?

    suspend fun cargarImagen(foto: FotoPropia): Bitmap?

    suspend fun guardarRecorte(foto: FotoPropia, rotacion: Int, volteada: Boolean, recorte: Rect, cuadricula: Int)
}

fun transformarFoto(original: Bitmap, rotacion: Int, volteada: Boolean): Bitmap {
    if (rotacion == 0 && !volteada) return original
    val matriz = Matrix().apply {
        if (volteada) postScale(-1f, 1f)
        postRotate(rotacion.toFloat())
    }
    return Bitmap.createBitmap(original, 0, 0, original.width, original.height, matriz, true)
}

/**
 * Fotos propias guardadas solo en este teléfono (T-84): carpeta privada por cuenta, fuera de las
 * copias de seguridad, y cada lectura revisa que la foto sea de la cuenta activa (RNF-15).
 */
class RepositorioFotos(context: Context) : AlmacenFotos {
    private val app = context.applicationContext
    private val dao = BaseDatosPuzzle.obtener(app).fotos()

    fun deLaCuenta(cuentaId: String = SesionLocal.cuentaId.value): Flow<List<FotoPropia>> = dao.deCuenta(cuentaId)

    /** Cómo le ha ido a cada foto en sus partidas (T-49). */
    fun jugadas(): Flow<List<JugadaFoto>> =
        BaseDatosPuzzle.obtener(app).resultados().jugadasConFotos(SesionLocal.cuentaId.value)

    override suspend fun porId(id: Long): FotoPropia? = dao.porId(id, SesionLocal.cuentaId.value)

    override suspend fun cargarImagen(foto: FotoPropia): Bitmap? = withContext(Dispatchers.IO) {
        if (!esDeLaCuenta(foto.rutaLocal)) null else BitmapFactory.decodeFile(foto.rutaLocal)
    }

    /** Imagen recortada lista para jugar; si aún no se recorta, la original. */
    suspend fun cargarParaJugar(foto: FotoPropia): Bitmap? = withContext(Dispatchers.IO) {
        val ruta = foto.rutaRecorte ?: foto.rutaLocal
        if (!esDeLaCuenta(ruta)) null else BitmapFactory.decodeFile(ruta)
    }

    private fun esDeLaCuenta(ruta: String) = CarpetaFotos.perteneceA(ruta, app.filesDir, SesionLocal.cuentaId.value)

    /** Borra la foto, su recorte y su fila. */
    suspend fun borrar(foto: FotoPropia) {
        withContext(Dispatchers.IO) {
            listOfNotNull(foto.rutaLocal, foto.rutaRecorte).filter(::esDeLaCuenta).forEach { File(it).delete() }
        }
        dao.borrar(foto.id, SesionLocal.cuentaId.value)
    }

    /** Borra todas las fotos de una cuenta de este teléfono (eliminar cuenta, T-20). */
    suspend fun borrarTodas(cuentaId: String) {
        withContext(Dispatchers.IO) { CarpetaFotos.de(app.filesDir, cuentaId).deleteRecursively() }
        dao.borrarDeCuenta(cuentaId)
    }

    override suspend fun guardarRecorte(foto: FotoPropia, rotacion: Int, volteada: Boolean, recorte: Rect, cuadricula: Int) {
        val ruta = withContext(Dispatchers.IO) {
            check(esDeLaCuenta(foto.rutaLocal)) { "La foto no es de esta cuenta" }
            val original = BitmapFactory.decodeFile(foto.rutaLocal) ?: error("No se pudo abrir la foto")
            val imagen = transformarFoto(original, rotacion, volteada)
            val cuadro = Bitmap.createBitmap(imagen, recorte.izquierda, recorte.arriba, recorte.lado, recorte.lado)
            val archivo = File(foto.rutaLocal.removeSuffix(".jpg") + "_recorte.jpg")
            archivo.outputStream().use { cuadro.compress(Bitmap.CompressFormat.JPEG, 85, it) }
            archivo.absolutePath
        }
        dao.actualizar(foto.copy(rutaRecorte = ruta, cuadricula = cuadricula))
    }

    override fun nuevoArchivoCamara(): Uri {
        val carpeta = File(app.cacheDir, "camara").apply { mkdirs() }
        val archivo = File(carpeta, "foto_${System.currentTimeMillis()}.jpg")
        return FileProvider.getUriForFile(app, "${app.packageName}.archivos", archivo)
    }

    override suspend fun guardar(origen: String): Long = guardar(Uri.parse(origen))

    suspend fun guardar(origen: Uri, cuentaId: String = SesionLocal.cuentaId.value): Long =
        withContext(Dispatchers.IO) {
            val bytes = comprimir(origen)
            val carpeta = CarpetaFotos.de(app.filesDir, cuentaId).apply { mkdirs() }
            val archivo = File(carpeta, "foto_${System.currentTimeMillis()}.jpg")
            archivo.writeBytes(bytes)
            // La copia que dejó la cámara en caché ya no hace falta.
            if (origen.authority == "${app.packageName}.archivos") File(app.cacheDir, "camara").listFiles()?.forEach { it.delete() }
            dao.insertar(FotoPropia(cuentaId = cuentaId, rutaLocal = archivo.absolutePath, fechaMs = System.currentTimeMillis()))
        }

    suspend fun actualizar(foto: FotoPropia) = dao.actualizar(foto)

    /** El id con que la partida identifica una foto propia: «foto:7» (T-48). */
    fun idDeJuego(foto: FotoPropia) = "$PREFIJO_FOTO${foto.id}"

    suspend fun porIdDeJuego(imagenId: String): FotoPropia? =
        imagenId.removePrefix(PREFIJO_FOTO).toLongOrNull()?.takeIf { esFotoPropia(imagenId) }?.let { porId(it) }

    private fun comprimir(origen: Uri): ByteArray {
        val resolver = app.contentResolver
        val limites = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        // Con inJustDecodeBounds decodeStream siempre devuelve null: el tamaño queda en [limites].
        val abierta = resolver.openInputStream(origen)?.use { BitmapFactory.decodeStream(it, null, limites); true }
        check(abierta == true) { "No se pudo abrir la foto" }
        check(limites.outWidth > 0 && limites.outHeight > 0) { "La foto no es una imagen válida" }
        val opciones = BitmapFactory.Options().apply {
            inSampleSize = Compresion.submuestreo(limites.outWidth, limites.outHeight)
        }
        val leida = resolver.openInputStream(origen)?.use { BitmapFactory.decodeStream(it, null, opciones) }
            ?: error("La foto no es una imagen válida")

        val grados = resolver.openInputStream(origen)?.use {
            Compresion.gradosPorExif(ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, 1))
        } ?: 0
        val (ancho, alto) = Compresion.tamanoFinal(leida.width, leida.height)
        val matriz = Matrix().apply {
            postScale(ancho.toFloat() / leida.width, alto.toFloat() / leida.height)
            postRotate(grados.toFloat())
        }
        val final = Bitmap.createBitmap(leida, 0, 0, leida.width, leida.height, matriz, true)

        var resultado = ByteArray(0)
        for (calidad in Compresion.calidades()) {
            val salida = ByteArrayOutputStream()
            final.compress(Bitmap.CompressFormat.JPEG, calidad, salida)
            resultado = salida.toByteArray()
            if (resultado.size <= Compresion.BYTES_MAXIMOS) break
        }
        return resultado
    }
}

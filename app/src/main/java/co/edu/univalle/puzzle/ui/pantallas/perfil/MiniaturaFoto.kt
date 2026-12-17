package co.edu.univalle.puzzle.ui.pantallas.perfil

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.util.Base64
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import co.edu.univalle.puzzle.dominio.perfil.EdicionPerfil
import java.io.ByteArrayOutputStream

/**
 * Foto propia del avatar (T-58): se recorta al centro, se reduce a 128×128 y se guarda como JPEG en
 * base64 dentro del perfil (unos 5–15 KB), porque el plan Spark no incluye Storage.
 */
object MiniaturaFoto {
    fun desdeUri(context: Context, uri: Uri): String? = runCatching {
        val fuente = ImageDecoder.createSource(context.contentResolver, uri)
        val original = ImageDecoder.decodeBitmap(fuente) { decoder, info, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            val lado = minOf(info.size.width, info.size.height)
            // Se decodifica ya reducida para no cargar fotos enormes en memoria.
            val factor = (lado / (EdicionPerfil.LADO_FOTO * 2)).coerceAtLeast(1)
            decoder.setTargetSampleSize(factor)
        }
        val lado = minOf(original.width, original.height)
        val recorte = Bitmap.createBitmap(original, (original.width - lado) / 2, (original.height - lado) / 2, lado, lado)
        val chica = Bitmap.createScaledBitmap(recorte, EdicionPerfil.LADO_FOTO, EdicionPerfil.LADO_FOTO, true)
        var calidad = 80
        var texto: String
        do {
            val salida = ByteArrayOutputStream()
            chica.compress(Bitmap.CompressFormat.JPEG, calidad, salida)
            texto = Base64.encodeToString(salida.toByteArray(), Base64.NO_WRAP)
            calidad -= 15
        } while (texto.length > EdicionPerfil.MAX_FOTO && calidad > 10)
        texto.takeIf { it.length <= EdicionPerfil.MAX_FOTO }
    }.getOrNull()

    fun imagen(base64: String): ImageBitmap? = runCatching {
        val bytes = Base64.decode(base64, Base64.DEFAULT)
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
    }.getOrNull()
}

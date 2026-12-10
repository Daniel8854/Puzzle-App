package co.edu.univalle.puzzle.ui.tema

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp

/**
 * Emoji de apoyo con los colores apagados: conserva la forma que lo hace reconocible pero sin el
 * amarillo y los rojos chillones de los emojis de sistema, que se ven infantiles junto al resto
 * de la interfaz. No se anima.
 */
@Composable
fun EmojiSobrio(emoji: String, tamano: TextUnit = 22.sp, modifier: Modifier = Modifier, saturacion: Float = 0.35f) {
    val pintura = remember(saturacion) {
        Paint().apply {
            colorFilter = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(saturacion) })
        }
    }
    Text(
        emoji,
        fontSize = tamano,
        modifier = modifier.drawWithContent {
            drawIntoCanvas { canvas ->
                canvas.saveLayer(Rect(0f, 0f, size.width, size.height), pintura)
                drawContent()
                canvas.restore()
            }
        }
    )
}

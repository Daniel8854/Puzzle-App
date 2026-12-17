package co.edu.univalle.puzzle.ui.acceso

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import co.edu.univalle.puzzle.ui.tema.AmarilloPista
import co.edu.univalle.puzzle.ui.tema.MarcaPuzzle
import co.edu.univalle.puzzle.ui.tema.Rosa
import co.edu.univalle.puzzle.ui.tema.TurquesaVivo
import co.edu.univalle.puzzle.ui.tema.animacionesActivas
import kotlin.math.PI
import kotlin.math.sin

/** Una pieza decorativa: posición (fracción del ancho y del alto), tamaño, color, giro y desfase del vaivén. */
data class PiezaFlotante(
    val x: Float, val y: Float, val lado: Dp, val color: Color, val giro: Float, val fase: Float
)

val Piezas = listOf(
    PiezaFlotante(0.08f, 0.05f, 34.dp, AmarilloPista, 15f, 0.00f),
    PiezaFlotante(0.90f, 0.08f, 46.dp, TurquesaVivo, -12f, 0.20f),
    PiezaFlotante(0.15f, 0.18f, 24.dp, Color.White, 30f, 0.55f),
    PiezaFlotante(0.86f, 0.22f, 32.dp, Rosa, 18f, 0.35f),
    PiezaFlotante(0.03f, 0.45f, 44.dp, Rosa, 20f, 0.45f),
    PiezaFlotante(0.97f, 0.52f, 36.dp, AmarilloPista, -16f, 0.70f),
    PiezaFlotante(0.04f, 0.78f, 30.dp, TurquesaVivo, -8f, 0.85f),
    PiezaFlotante(0.95f, 0.80f, 40.dp, Color.White, 12f, 0.10f),
    PiezaFlotante(0.07f, 0.96f, 36.dp, AmarilloPista, -20f, 0.30f),
    PiezaFlotante(0.93f, 0.97f, 28.dp, Rosa, 24f, 0.60f)
)

/**
 * Piezas de colores que flotan despacio por todo el fondo del login. Son solo decoración: van lejos
 * del texto y casi transparentes para no restar contraste. Sin animaciones del sistema quedan quietas.
 */
@Composable
fun PiezasFlotantes(modifier: Modifier = Modifier, piezas: List<PiezaFlotante> = Piezas, opacidad: Float = 0.30f) {
    val activa = animacionesActivas()
    val tiempo = rememberInfiniteTransition(label = "piezas")
    val vuelta by tiempo.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(16000, easing = LinearEasing), RepeatMode.Restart),
        label = "vuelta"
    )
    Canvas(modifier) {
        val t = if (activa) vuelta else 0f
        for (p in piezas) {
            val onda = sin(2.0 * PI * (t + p.fase)).toFloat()
            val lado = p.lado.toPx()
            val centro = Offset(size.width * p.x, size.height * p.y + onda * 5.dp.toPx())
            rotate(p.giro + onda * 5f, pivot = centro) {
                drawRoundRect(
                    p.color.copy(alpha = opacidad),
                    topLeft = Offset(centro.x - lado / 2, centro.y - lado / 2),
                    size = Size(lado, lado),
                    cornerRadius = CornerRadius(lado * 0.28f)
                )
            }
        }
    }
}

/** El logo entra con un rebote al abrir la pantalla y después flota suavemente. */
@Composable
fun LogoAnimado(tamano: Dp, modifier: Modifier = Modifier) {
    val activa = animacionesActivas()
    val entrada = remember { Animatable(if (activa) 0f else 1f) }
    LaunchedEffect(Unit) {
        if (activa) entrada.animateTo(1f, tween(600, easing = FastOutSlowInEasing))
    }
    val flotar = rememberInfiniteTransition(label = "logo")
    val dy by flotar.animateFloat(
        initialValue = -2f, targetValue = 2f,
        animationSpec = infiniteRepeatable(tween(2200, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "dy"
    )
    MarcaPuzzle(
        tamano,
        modifier.graphicsLayer {
            val e = entrada.value
            scaleX = e
            scaleY = e
            alpha = e.coerceIn(0f, 1f)
            rotationZ = 0f
            translationY = if (activa) dy.dp.toPx() else 0f
        }
    )
}

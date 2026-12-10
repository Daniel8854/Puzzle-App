package co.edu.univalle.puzzle.ui.tema

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

// Piezas de «vida» de la app: movimientos pequeños y reutilizables. Todos respetan [animacionesActivas]:
// si el jugador quitó las animaciones del teléfono, las pantallas quedan quietas y completas.

/** Se encoge un poco mientras el dedo está encima y rebota al soltar; reemplaza a `clickable`. */
fun Modifier.toqueVivo(
    alPulsar: () -> Unit,
    habilitado: Boolean = true,
    rol: Role = Role.Button,
    etiqueta: String? = null
): Modifier = composed {
    val fuente = remember { MutableInteractionSource() }
    val pulsado by fuente.collectIsPressedAsState()
    val activa = animacionesActivas()
    val escala by animateFloatAsState(
        if (pulsado && activa) 0.97f else 1f,
        spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium),
        label = "toque"
    )
    graphicsLayer { scaleX = escala; scaleY = escala }
        .clickable(fuente, LocalIndication.current, habilitado, etiqueta, rol, alPulsar)
}

/** Late despacio, como un corazón: para lo que espera o invita a tocarse. */
@Composable
fun Modifier.latido(escalaMax: Float = 1.06f, duracionMs: Int = 900): Modifier {
    if (!animacionesActivas()) return this
    val t = rememberInfiniteTransition(label = "latido")
    // Sobrio: un pulso suave y lento, nunca un salto (se reduce a un tercio del valor pedido).
    val e by t.animateFloat(
        1f, 1f + (escalaMax - 1f) * 0.35f,
        infiniteRepeatable(tween((duracionMs * 1.8f).toInt(), easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "e"
    )
    return graphicsLayer { scaleX = e; scaleY = e }
}

/** Sube y baja suavemente, como flotando. */
@Composable
fun Modifier.flota(amplitud: Dp = 4.dp, duracionMs: Int = 2200): Modifier {
    if (!animacionesActivas()) return this
    val t = rememberInfiniteTransition(label = "flota")
    val dy by t.animateFloat(
        -1f, 1f,
        infiniteRepeatable(tween((duracionMs * 1.5f).toInt(), easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "dy"
    )
    return graphicsLayer { translationY = dy * amplitud.toPx() * 0.5f }
}

/** Entra creciendo con un rebote, [retrasoMs] después de aparecer. Si [clave] cambia, vuelve a rebotar. */
@Composable
fun Modifier.rebote(retrasoMs: Int = 0, clave: Any? = Unit): Modifier {
    val activa = animacionesActivas()
    val escala = remember { Animatable(if (activa) 0f else 1f) }
    LaunchedEffect(clave) {
        if (activa) {
            escala.snapTo(0.94f)
            delay(retrasoMs.toLong())
            escala.animateTo(1f, tween(380, easing = FastOutSlowInEasing))
        }
    }
    return graphicsLayer {
        scaleX = escala.value; scaleY = escala.value
        alpha = ((escala.value - 0.94f) / 0.06f).coerceIn(0f, 1f)
    }
}

/** Número que sube contando hasta [valor] (puntos y trofeos del ranking). */
@Composable
fun contarHasta(valor: Int, duracionMs: Int = 900): Int {
    val activa = animacionesActivas()
    val v by animateIntAsState(valor, tween(if (activa) duracionMs else 0, easing = FastOutSlowInEasing), label = "contar")
    return v
}

/** Aros que se expanden y se desvanecen alrededor del contenido: «buscando», «esperando». */
@Composable
fun Modifier.ondas(color: Color, aros: Int = 3, duracionMs: Int = 2400, grosor: Dp = 2.dp): Modifier {
    if (!animacionesActivas()) return this
    val t = rememberInfiniteTransition(label = "ondas")
    val fase by t.animateFloat(
        0f, 1f, infiniteRepeatable(tween(duracionMs, easing = LinearEasing), RepeatMode.Restart), label = "fase"
    )
    return drawBehind {
        val base = size.minDimension / 2f
        for (i in 0 until aros) {
            val p = (fase + i.toFloat() / aros) % 1f
            drawCircle(
                color.copy(alpha = (1f - p) * 0.28f),
                radius = base * (1f + p * 0.9f),
                center = Offset(size.width / 2f, size.height / 2f),
                style = Stroke(grosor.toPx())
            )
        }
    }
}

/** Pestañas en píldora: la elegida se pinta de color con una pequeña animación. Cada una mide al menos 44 dp. */
@Composable
fun PestanasVivas(titulos: List<String>, elegida: Int, alElegir: (Int) -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier.fillMaxWidth().clip(RoundedCornerShape(50)).background(MaterialTheme.colorScheme.surfaceVariant).padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        titulos.forEachIndexed { i, titulo ->
            val activa = i == elegida
            val fondo by animateColorAsState(if (activa) MaterialTheme.colorScheme.primary else Color.Transparent, tween(250), label = "pestana")
            Text(
                titulo,
                Modifier.weight(1f).heightIn(min = 44.dp).clip(RoundedCornerShape(50)).background(fondo)
                    .toqueVivo({ alElegir(i) }, rol = Role.Tab)
                    .wrapContentHeight(Alignment.CenterVertically),
                textAlign = TextAlign.Center, fontWeight = FontWeight.Bold, maxLines = 1,
                color = if (activa) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

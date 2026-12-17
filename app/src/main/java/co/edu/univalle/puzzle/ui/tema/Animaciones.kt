package co.edu.univalle.puzzle.ui.tema

import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/**
 * false si el jugador quitó las animaciones del teléfono (Ajustes → Accesibilidad) o si es una
 * vista previa: entonces la pantalla se muestra quieta y completa, sin movimiento.
 */
@Composable
fun animacionesActivas(): Boolean {
    if (LocalInspectionMode.current) return false
    val context = LocalContext.current
    return remember {
        runCatching {
            Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f
        }.getOrDefault(true)
    }
}

/** Entra con un fundido y un pequeño deslizamiento hacia arriba, [retrasoMs] después de aparecer la pantalla. */
@Composable
fun Aparece(retrasoMs: Int, modifier: Modifier = Modifier, desplazamiento: Dp = 12.dp, contenido: @Composable () -> Unit) {
    val activa = animacionesActivas()
    val avance = remember { Animatable(if (activa) 0f else 1f) }
    LaunchedEffect(Unit) {
        if (activa) {
            delay(retrasoMs.toLong())
            avance.animateTo(1f, tween(380, easing = FastOutSlowInEasing))
        }
    }
    Box(
        modifier.graphicsLayer {
            alpha = avance.value
            translationY = (1f - avance.value) * desplazamiento.toPx()
        }
    ) { contenido() }
}

/** Se sacude de lado a lado cada vez que [clave] cambia a un valor distinto de null (p. ej. un error). */
@Composable
fun Modifier.sacudir(clave: Any?): Modifier {
    val activa = animacionesActivas()
    val desplazamiento = remember { Animatable(0f) }
    LaunchedEffect(clave) {
        if (activa && clave != null) {
            for (valor in listOf(-10f, 10f, -7f, 7f, -3f, 0f)) desplazamiento.animateTo(valor, tween(55))
        }
    }
    return graphicsLayer { translationX = desplazamiento.value.dp.toPx() }
}

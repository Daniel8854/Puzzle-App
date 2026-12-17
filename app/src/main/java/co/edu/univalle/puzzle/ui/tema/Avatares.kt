package co.edu.univalle.puzzle.ui.tema

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private enum class Accesorio { NINGUNO, GAFAS, CORONA, AUDIFONOS, GORRA, MONO, BIGOTE, ROBOT }

private class Estilo(val fondoA: Color, val fondoB: Color, val cuerpo: Color, val accesorio: Accesorio, val detalle: Color)

private val Oscuro = Color(0xFF1B1830)

/** Los avatares de Puzzly: la misma piecita con otro color y otro accesorio. El índice es el que se guarda en el perfil. */
private val Estilos = listOf(
    Estilo(Color(0xFFFFE08A), Color(0xFFFFB84D), Color(0xFF6C4CF1), Accesorio.NINGUNO, Oscuro),
    Estilo(Color(0xFFBFE3FF), Color(0xFF7DB8FF), Color(0xFFE0384C), Accesorio.GAFAS, Oscuro),
    Estilo(Color(0xFFC9B8FF), Color(0xFF8F73FF), Color(0xFFFFB020), Accesorio.CORONA, Color(0xFFFFE066)),
    Estilo(Color(0xFFFFD1E3), Color(0xFFFF8FB8), Color(0xFF1FA67A), Accesorio.AUDIFONOS, Color(0xFF3B3A4F)),
    Estilo(Color(0xFFFFF1B8), Color(0xFFFFD45E), Color(0xFF2D8CFF), Accesorio.GORRA, Color(0xFFE0384C)),
    Estilo(Color(0xFFC8F5E4), Color(0xFF6FD6B0), Color(0xFFEF6AA8), Accesorio.MONO, Color(0xFFFFE066)),
    Estilo(Color(0xFFFFE0C2), Color(0xFFFFB38A), Color(0xFF14B8C4), Accesorio.BIGOTE, Color(0xFF3A2414)),
    Estilo(Color(0xFF2B2740), Color(0xFF1B1830), Color(0xFF8C8AA6), Accesorio.ROBOT, Color(0xFF4FE3C1))
)

/** Cuántos avatares hay para elegir. */
val TotalAvatares: Int = Estilos.size

/** Cada personaje tiene nombre, en el mismo orden que el índice guardado en el perfil. */
val NombresAvatares = listOf("Piecita", "Genial", "Majestad", "DJ", "Gorra", "Moñitos", "Bigotes", "Robo")

/** Avatar dibujado con el índice [indice] (cualquier número: se ajusta al rango). */
@Composable
fun AvatarIlustrado(indice: Int, tamano: Dp, modifier: Modifier = Modifier) {
    val estilo = Estilos[indice.mod(Estilos.size)]
    Canvas(
        modifier
            .size(tamano)
            .clip(CircleShape)
            .semantics { contentDescription = "Avatar ${indice.mod(Estilos.size) + 1}" }
    ) {
        val u = size.minDimension / 100f
        drawRect(Brush.linearGradient(listOf(estilo.fondoA, estilo.fondoB)))
        dibujarPieza(estilo, u)
    }
}

private fun DrawScope.dibujarPieza(e: Estilo, u: Float) {
    fun o(x: Float, y: Float) = Offset(x * u, y * u)
    fun t(w: Float, h: Float) = Size(w * u, h * u)
    val robot = e.accesorio == Accesorio.ROBOT

    // Antena del robot (va detrás del cuerpo)
    if (robot) {
        drawLine(e.cuerpo, o(50f, 30f), o(50f, 14f), strokeWidth = 3 * u, cap = StrokeCap.Round)
        drawCircle(Color(0xFFFF5C7A), 5 * u, o(50f, 12f))
    }
    // Cuerpo: cuadrado redondeado con los dos botones de una pieza de rompecabezas
    drawCircle(e.cuerpo, 9 * u, o(50f, 33f))
    drawCircle(e.cuerpo, 8 * u, o(79f, 60f))
    drawRoundRect(e.cuerpo, o(23f, 34f), t(54f, 48f), CornerRadius(15 * u))
    // Brillo
    drawRoundRect(Color.White.copy(alpha = 0.18f), o(28f, 39f), t(16f, 5f), CornerRadius(3 * u))

    // Mejillas
    drawCircle(Color(0xFFFF7BA5).copy(alpha = 0.40f), 4.5f * u, o(31f, 67f))
    drawCircle(Color(0xFFFF7BA5).copy(alpha = 0.40f), 4.5f * u, o(69f, 67f))

    // Ojos
    if (robot) {
        drawRoundRect(Oscuro, o(30f, 48f), t(40f, 16f), CornerRadius(8 * u))
        drawCircle(e.detalle, 3.6f * u, o(41f, 56f))
        drawCircle(e.detalle, 3.6f * u, o(59f, 56f))
    } else if (e.accesorio != Accesorio.GAFAS) {
        for (x in listOf(40f, 60f)) {
            drawCircle(Color.White, 7.5f * u, o(x, 56f))
            drawCircle(Oscuro, 4f * u, o(x + 1f, 57f))
            drawCircle(Color.White, 1.4f * u, o(x + 2.4f, 55.4f))
        }
    }

    // Boca
    if (robot) {
        drawLine(Oscuro, o(43f, 71f), o(57f, 71f), strokeWidth = 2.6f * u, cap = StrokeCap.Round)
    } else {
        drawArc(
            Oscuro, startAngle = 15f, sweepAngle = 150f, useCenter = false,
            topLeft = o(42f, 61f), size = t(16f, 12f), style = Stroke(2.6f * u, cap = StrokeCap.Round)
        )
    }

    when (e.accesorio) {
        Accesorio.GAFAS -> {
            for (x in listOf(29f, 53f)) {
                drawRoundRect(Oscuro, o(x, 49f), t(18f, 14f), CornerRadius(6 * u))
                drawRoundRect(Color.White.copy(alpha = 0.55f), o(x + 3f, 51.5f), t(6f, 2.4f), CornerRadius(1.2f * u))
            }
            drawLine(Oscuro, o(47f, 54f), o(53f, 54f), strokeWidth = 2.4f * u)
        }
        Accesorio.CORONA -> {
            val p = Path().apply {
                moveTo(35f * u, 34f * u); lineTo(35f * u, 17f * u); lineTo(43f * u, 25f * u)
                lineTo(50f * u, 13f * u); lineTo(57f * u, 25f * u); lineTo(65f * u, 17f * u)
                lineTo(65f * u, 34f * u); close()
            }
            drawPath(p, e.detalle)
            drawCircle(Color(0xFFE0384C), 2.4f * u, o(50f, 29f))
            drawCircle(Color(0xFF2D8CFF), 1.8f * u, o(41f, 30f))
            drawCircle(Color(0xFF1FA67A), 1.8f * u, o(59f, 30f))
        }
        Accesorio.AUDIFONOS -> {
            drawArc(
                e.detalle, startAngle = 195f, sweepAngle = 150f, useCenter = false,
                topLeft = o(19f, 20f), size = t(62f, 62f), style = Stroke(4.5f * u, cap = StrokeCap.Round)
            )
            drawRoundRect(e.detalle, o(14f, 47f), t(10f, 20f), CornerRadius(5 * u))
            drawRoundRect(e.detalle, o(76f, 47f), t(10f, 20f), CornerRadius(5 * u))
            drawRoundRect(Color.White.copy(alpha = 0.25f), o(16f, 50f), t(3f, 10f), CornerRadius(1.5f * u))
        }
        Accesorio.GORRA -> {
            drawArc(e.detalle, 180f, 180f, true, o(28f, 14f), t(44f, 42f))
            drawRoundRect(e.detalle, o(46f, 32f), t(36f, 7f), CornerRadius(3.5f * u))
            drawCircle(Color.White.copy(alpha = 0.9f), 2.6f * u, o(50f, 16f))
        }
        Accesorio.MONO -> {
            val moño = Path().apply {
                moveTo(38f * u, 27f * u); lineTo(22f * u, 17f * u); lineTo(22f * u, 37f * u); close()
                moveTo(38f * u, 27f * u); lineTo(54f * u, 17f * u); lineTo(54f * u, 37f * u); close()
            }
            drawPath(moño, e.detalle)
            drawCircle(Color(0xFFE0384C), 4.5f * u, o(38f, 27f))
        }
        Accesorio.BIGOTE -> {
            drawOval(e.detalle, o(35f, 62f), t(15f, 8f))
            drawOval(e.detalle, o(50f, 62f), t(15f, 8f))
        }
        Accesorio.NINGUNO, Accesorio.ROBOT -> Unit
    }
}

/** Un avatar de la lista para elegir: con un aro de [acento] cuando es el elegido (44 dp o más de área táctil). */
@Composable
fun OpcionAvatar(indice: Int, elegido: Boolean, acento: Color, alElegir: () -> Unit) {
    Box(
        Modifier
            .size(56.dp)
            .clip(CircleShape)
            .border(if (elegido) 3.dp else 0.dp, acento, CircleShape)
            .clickable(role = Role.RadioButton, onClick = alElegir)
            .semantics { selected = elegido }
            .padding(5.dp),
        contentAlignment = Alignment.Center
    ) { AvatarIlustrado(indice, 46.dp) }
}

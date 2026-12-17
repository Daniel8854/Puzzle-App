package co.edu.univalle.puzzle.ui.pantallas.amigos

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import co.edu.univalle.puzzle.dominio.amigos.JugadorEncontrado
import co.edu.univalle.puzzle.ui.pantallas.perfil.AvatarPerfil
import co.edu.univalle.puzzle.ui.tema.AmarilloPista
import co.edu.univalle.puzzle.ui.tema.Aparece
import co.edu.univalle.puzzle.ui.tema.Morado
import co.edu.univalle.puzzle.ui.tema.MoradoVivo
import co.edu.univalle.puzzle.ui.tema.Rosa
import co.edu.univalle.puzzle.ui.tema.TurquesaVivo
import co.edu.univalle.puzzle.ui.tema.toqueVivo

/** Colores del aro de cada personaje, para que una lista de amigos se vea alegre y se distingan de un vistazo. */
private val Aros = listOf(
    listOf(AmarilloPista, Rosa), listOf(Color(0xFF7DB8FF), MoradoVivo), listOf(AmarilloPista, Morado),
    listOf(TurquesaVivo, Color(0xFF7DB8FF)), listOf(Rosa, AmarilloPista), listOf(Rosa, MoradoVivo),
    listOf(TurquesaVivo, AmarilloPista), listOf(MoradoVivo, TurquesaVivo)
)

/** Avatar del jugador (su foto si la puso o su personaje) dentro de un aro de color. */
@Composable
fun AvatarJugador(jugador: JugadorEncontrado, tamano: androidx.compose.ui.unit.Dp = 44.dp) {
    val aro = Aros[jugador.avatar.coerceIn(0, Aros.lastIndex)]
    Box(
        Modifier.size(tamano + 8.dp).clip(CircleShape).background(Brush.sweepGradient(aro + aro.first())),
        contentAlignment = Alignment.Center
    ) {
        Box(Modifier.size(tamano + 4.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surface), contentAlignment = Alignment.Center) {
            AvatarPerfil(jugador.avatar, jugador.foto, tamano)
        }
    }
}

/** Fila con avatar, nombre, una línea debajo y los botones de la derecha; entra escalonada según [orden]. */
@Composable
fun FilaJugador(
    jugador: JugadorEncontrado,
    detalle: String,
    orden: Int = 0,
    alTocar: (() -> Unit)? = null,
    acciones: @Composable RowScope.() -> Unit
) {
    Aparece(minOf(orden, 8) * 70, Modifier.fillMaxWidth(), desplazamiento = 18.dp) {
        Row(
            Modifier
                .fillMaxWidth()
                .then(if (alTocar != null) Modifier.toqueVivo(alTocar) else Modifier)
                .clip(RoundedCornerShape(20.dp))
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp))
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AvatarJugador(jugador)
            Column(Modifier.weight(1f)) {
                Text(jugador.nombre, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(detalle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            acciones()
        }
    }
}

/** Título de sección («Resultado», «Solicitudes recibidas», «Amigos») con una barrita de color y, si hay, el conteo. */
@Composable
fun TituloSeccion(texto: String, cantidad: Int? = null) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.width(5.dp).height(18.dp).clip(RoundedCornerShape(3.dp)).background(Brush.verticalGradient(listOf(MoradoVivo, Rosa))))
        Text(texto, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
        if (cantidad != null) {
            Text(
                "$cantidad",
                Modifier.clip(CircleShape).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)).padding(horizontal = 9.dp, vertical = 2.dp),
                color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium
            )
        }
    }
}

/** Botón de acción de las filas: relleno de color, esquinas redondas y rebote al tocar. */
@Composable
fun BotonFila(texto: String, color: Color, modifier: Modifier = Modifier, contorno: Boolean = false, alPulsar: () -> Unit) {
    val forma = RoundedCornerShape(14.dp)
    Text(
        texto,
        modifier
            .toqueVivo(alPulsar)
            .clip(forma)
            .then(if (contorno) Modifier.border(1.5.dp, color, forma) else Modifier.background(color))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        color = if (contorno) color else Color.White,
        fontWeight = FontWeight.Bold,
        style = MaterialTheme.typography.labelLarge
    )
}

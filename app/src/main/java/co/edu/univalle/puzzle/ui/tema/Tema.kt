package co.edu.univalle.puzzle.ui.tema

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

internal val EsquemaClaro = lightColorScheme(
    primary = Morado,
    onPrimary = Color.White,
    primaryContainer = MoradoClaro,
    onPrimaryContainer = Morado,
    secondary = AmarilloPista,
    secondaryContainer = MoradoClaro,
    onSecondaryContainer = MoradoOscuro,
    error = RojoError,
    background = Fondo,
    onBackground = TextoPrincipal,
    surface = Color.White,
    onSurface = TextoPrincipal,
    surfaceVariant = Color(0xFFEFEDF7),
    onSurfaceVariant = TextoSecundario,
    outline = BordeSuave
)

// Modo oscuro: el morado se aclara para que el texto y los enlaces se lean (AA) sobre el fondo oscuro.
internal val EsquemaOscuro = darkColorScheme(
    primary = Color(0xFFB9A8FF),
    onPrimary = Color(0xFF1E0A66),
    primaryContainer = Color(0xFF3A2A8C),
    onPrimaryContainer = Color(0xFFE4DDFF),
    secondary = AmarilloPista,
    secondaryContainer = Color(0xFF3A2A8C),
    onSecondaryContainer = Color(0xFFE4DDFF),
    error = Color(0xFFFF8A9A),
    onError = Color(0xFF4A0010),
    background = Color(0xFF14121F),
    onBackground = Color(0xFFEDEBF7),
    surface = Color(0xFF1E1B2E),
    onSurface = Color(0xFFEDEBF7),
    surfaceVariant = Color(0xFF2A2740),
    onSurfaceVariant = Color(0xFFB9B6CC),
    outline = Color(0xFF3A3652)
)

private val Formas = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp)
)

/** Sigue el modo del teléfono: claro u oscuro, automáticamente. */
@Composable
fun PuzzleTheme(oscuro: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (oscuro) EsquemaOscuro else EsquemaClaro,
        typography = Tipografia,
        shapes = Formas,
        content = content
    )
}

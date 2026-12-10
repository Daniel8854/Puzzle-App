package co.edu.univalle.puzzle.ui.tema

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.material3.TextButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Button
import androidx.compose.foundation.layout.height

/** Degradado morado de las cabeceras. */
val FondoCabecera: Brush = Brush.linearGradient(listOf(MoradoOscuro, Morado, MoradoVivo))

/** Íconos de la app (trazados de Material Symbols) sin agregar la librería extendida. */
object Iconos {
    private fun icono(nombre: String, trazado: String): ImageVector =
        ImageVector.Builder(nombre, 24.dp, 24.dp, 24f, 24f).addPath(
            pathData = PathParser().parsePathString(trazado).toNodes(),
            fill = SolidColor(Color.Black)
        ).build()

    val Inicio by lazy { icono("Inicio", "M10,20v-6h4v6h5v-8h3L12,3 2,12h3v8z") }
    val Ranking by lazy {
        icono(
            "Ranking",
            "M19,5h-2V3H7v2H5c-1.1,0 -2,0.9 -2,2v1c0,2.55 1.92,4.63 4.39,4.94 0.63,1.5 1.98,2.63 3.61,2.96V19H7v2h10v-2h-4v-3.1c1.63,-0.33 2.98,-1.46 3.61,-2.96C19.08,12.63 21,10.55 21,8V7c0,-1.1 -0.9,-2 -2,-2zM5,8V7h2v3.82C5.84,10.4 5,9.3 5,8zM19,8c0,1.3 -0.84,2.4 -2,2.82V7h2v1z"
        )
    }
    val Fotos by lazy {
        icono(
            "Fotos",
            "M21,19V5c0,-1.1 -0.9,-2 -2,-2H5c-1.1,0 -2,0.9 -2,2v14c0,1.1 0.9,2 2,2h14c1.1,0 2,-0.9 2,-2zM8.5,13.5l2.5,3.01L14.5,12l4.5,6H5l3.5,-4.5z"
        )
    }
    val Perfil by lazy {
        icono(
            "Perfil",
            "M12,12c2.21,0 4,-1.79 4,-4s-1.79,-4 -4,-4 -4,1.79 -4,4 1.79,4 4,4zM12,14c-2.67,0 -8,1.34 -8,4v2h16v-2c0,-2.66 -5.33,-4 -8,-4z"
        )
    }
    val Amigos by lazy {
        icono(
            "Amigos",
            "M16,11c1.66,0 2.99,-1.34 2.99,-3S17.66,5 16,5c-1.66,0 -3,1.34 -3,3s1.34,3 3,3zM8,11c1.66,0 2.99,-1.34 2.99,-3S9.66,5 8,5C6.34,5 5,6.34 5,8s1.34,3 3,3zM8,13c-2.33,0 -7,1.17 -7,3.5V19h14v-2.5c0,-2.33 -4.67,-3.5 -7,-3.5zM16,13c-0.29,0 -0.62,0.02 -0.97,0.05 1.16,0.84 1.97,1.97 1.97,3.45V19h6v-2.5c0,-2.33 -4.67,-3.5 -7,-3.5z"
        )
    }
    val Play by lazy { icono("Play", "M8,5v14l11,-7z") }
    val Mas by lazy { icono("Mas", "M19,13h-6v6h-2v-6H5v-2h6V5h2v6h6v2z") }
    val Check by lazy { icono("Check", "M9,16.17L4.83,12l-1.42,1.41L9,19 21,7l-1.41,-1.41z") }
    val Estrella by lazy {
        icono("Estrella", "M12,17.27L18.18,21l-1.64,-7.03L22,9.24l-7.19,-0.61L12,2 9.19,8.63 2,9.24l5.46,4.73L5.82,21z")
    }
    val Pieza by lazy {
        icono(
            "Pieza",
            "M20.5,11H19V7c0,-1.1 -0.9,-2 -2,-2h-4V3.5C13,2.12 11.88,1 10.5,1S8,2.12 8,3.5V5H4c-1.1,0 -1.99,0.9 -1.99,2v3.8H3.5c1.49,0 2.7,1.21 2.7,2.7s-1.21,2.7 -2.7,2.7H2V20c0,1.1 0.9,2 2,2h3.8v-1.5c0,-1.49 1.21,-2.7 2.7,-2.7 1.49,0 2.7,1.21 2.7,2.7V22H17c1.1,0 2,-0.9 2,-2v-4h1.5c1.38,0 2.5,-1.12 2.5,-2.5S21.88,11 20.5,11z"
        )
    }
    val Reloj by lazy {
        icono(
            "Reloj",
            "M15,1H9v2h6V1zM11,14h2V8h-2v6zM19.03,7.39l1.42,-1.42c-0.43,-0.51 -0.9,-0.99 -1.41,-1.41l-1.42,1.42C16.07,4.74 14.12,4 12,4c-4.97,0 -9,4.03 -9,9s4,9 9,9 9,-4.03 9,-9c0,-2.12 -0.74,-4.07 -1.97,-5.61zM12,20c-3.87,0 -7,-3.13 -7,-7s3.13,-7 7,-7 7,3.13 7,7 -3.13,7 -7,7z"
        )
    }
    val Rayo by lazy {
        icono(
            "Rayo",
            "M11,21h-1l1,-7H7.5c-0.58,0 -0.57,-0.32 -0.38,-0.66 0.19,-0.34 0.05,-0.08 0.07,-0.12C8.48,10.94 10.42,7.54 13,3h1l-1,7h3.5c0.49,0 0.56,0.33 0.47,0.51l-0.07,0.15C12.96,17.55 11,21 11,21z"
        )
    }
    val Llama by lazy {
        icono(
            "Llama",
            "M19.48,12.35c-1.57,-4.08 -7.16,-4.3 -5.81,-10.23 0.1,-0.44 -0.37,-0.78 -0.75,-0.55C9.29,3.71 6.68,8 8.87,13.62c0.18,0.46 -0.36,0.89 -0.75,0.59 -1.81,-1.37 -2,-3.34 -1.84,-4.75 0.06,-0.52 -0.62,-0.77 -0.91,-0.34C4.69,10.16 4,11.84 4,14.37c0.38,5.6 5.11,7.32 6.81,7.54 2.43,0.31 5.06,-0.14 6.95,-1.87 2.08,-1.93 2.84,-5.01 1.72,-7.69z"
        )
    }
    val Editar by lazy {
        icono(
            "Editar",
            "M3,17.25V21h3.75L17.81,9.94l-3.75,-3.75L3,17.25zM20.71,7.04c0.39,-0.39 0.39,-1.02 0,-1.41l-2.34,-2.34c-0.39,-0.39 -1.02,-0.39 -1.41,0l-1.83,1.83 3.75,3.75 1.83,-1.83z"
        )
    }
    val Campana by lazy {
        icono(
            "Campana",
            "M12,22c1.1,0 2,-0.9 2,-2h-4c0,1.1 0.89,2 2,2zM18,16v-5c0,-3.07 -1.64,-5.64 -4.5,-6.32V4c0,-0.83 -0.67,-1.5 -1.5,-1.5s-1.5,0.67 -1.5,1.5v0.68C7.63,5.36 6,7.92 6,11v5l-2,2v1h16v-1l-2,-2z"
        )
    }
    val Correo by lazy {
        icono("Correo", "M20,4H4c-1.1,0 -1.99,0.9 -1.99,2L2,18c0,1.1 0.9,2 2,2h16c1.1,0 2,-0.9 2,-2V6c0,-1.1 -0.9,-2 -2,-2zM20,8l-8,5 -8,-5V6l8,5 8,-5v2z")
    }
    val Candado by lazy {
        icono(
            "Candado",
            "M18,8h-1V6c0,-2.76 -2.24,-5 -5,-5S7,3.24 7,6v2H6c-1.1,0 -2,0.9 -2,2v10c0,1.1 0.9,2 2,2h12c1.1,0 2,-0.9 2,-2V10c0,-1.1 -0.9,-2 -2,-2zM12,17c-1.1,0 -2,-0.9 -2,-2s0.9,-2 2,-2 2,0.9 2,2 -0.9,2 -2,2zM15.1,8H8.9V6c0,-1.71 1.39,-3.1 3.1,-3.1 1.71,0 3.1,1.39 3.1,3.1v2z"
        )
    }
    val Ojo by lazy {
        icono(
            "Ojo",
            "M12,4.5C7,4.5 2.73,7.61 1,12c1.73,4.39 6,7.5 11,7.5s9.27,-3.11 11,-7.5c-1.73,-4.39 -6,-7.5 -11,-7.5zM12,17c-2.76,0 -5,-2.24 -5,-5s2.24,-5 5,-5 5,2.24 5,5 -2.24,5 -5,5zM12,9c-1.66,0 -3,1.34 -3,3s1.34,3 3,3 3,-1.34 3,-3 -1.34,-3 -3,-3z"
        )
    }
    val OjoCerrado by lazy {
        icono(
            "OjoCerrado",
            "M12,7c2.76,0 5,2.24 5,5 0,0.65 -0.13,1.26 -0.36,1.83l2.92,2.92c1.51,-1.26 2.7,-2.89 3.43,-4.75 -1.73,-4.39 -6,-7.5 -11,-7.5 -1.4,0 -2.74,0.25 -3.98,0.7l2.16,2.16C10.74,7.13 11.35,7 12,7zM2,4.27l2.28,2.28 0.46,0.46C3.08,8.3 1.78,10.02 1,12c1.73,4.39 6,7.5 11,7.5 1.55,0 3.03,-0.3 4.38,-0.84l0.42,0.42L19.73,22 21,20.73 3.27,3 2,4.27zM7.53,9.8l1.55,1.55c-0.05,0.21 -0.08,0.43 -0.08,0.65 0,1.66 1.34,3 3,3 0.22,0 0.44,-0.03 0.65,-0.08l1.55,1.55c-0.67,0.33 -1.41,0.53 -2.2,0.53 -2.76,0 -5,-2.24 -5,-5 0,-0.79 0.2,-1.53 0.53,-2.2zM11.84,9.02l3.15,3.15 0.02,-0.16c0,-1.66 -1.34,-3 -3,-3l-0.17,0.01z"
        )
    }
    val Atras by lazy { icono("Atras", "M20,11H7.83l5.59,-5.59L12,4l-8,8 8,8 1.41,-1.41L7.83,13H20v-2z") }
    val Siguiente by lazy { icono("Siguiente", "M10,6L8.59,7.41 13.17,12l-4.58,4.59L10,18l6,-6z") }
    val Ajustes by lazy {
        icono(
            "Ajustes",
            "M19.14,12.94c0.04,-0.3 0.06,-0.61 0.06,-0.94 0,-0.32 -0.02,-0.64 -0.07,-0.94l2.03,-1.58c0.18,-0.14 0.23,-0.41 0.12,-0.61l-1.92,-3.32c-0.12,-0.22 -0.37,-0.29 -0.59,-0.22l-2.39,0.96c-0.5,-0.38 -1.03,-0.7 -1.62,-0.94L14.4,2.81c-0.04,-0.24 -0.24,-0.41 -0.48,-0.41h-3.84c-0.24,0 -0.43,0.17 -0.47,0.41L9.25,5.35C8.66,5.59 8.12,5.92 7.63,6.29L5.24,5.33c-0.22,-0.08 -0.47,0 -0.59,0.22L2.74,8.87C2.62,9.08 2.66,9.34 2.86,9.48l2.03,1.58C4.84,11.36 4.8,11.69 4.8,12s0.02,0.64 0.07,0.94l-2.03,1.58c-0.18,0.14 -0.23,0.41 -0.12,0.61l1.92,3.32c0.12,0.22 0.37,0.29 0.59,0.22l2.39,-0.96c0.5,0.38 1.03,0.7 1.62,0.94l0.36,2.54c0.05,0.24 0.24,0.41 0.48,0.41h3.84c0.24,0 0.44,-0.17 0.47,-0.41l0.36,-2.54c0.59,-0.24 1.13,-0.56 1.62,-0.94l2.39,0.96c0.22,0.08 0.47,0 0.59,-0.22l1.92,-3.32c0.12,-0.22 0.07,-0.47 -0.12,-0.61l-2.01,-1.58zM12,15.6c-1.98,0 -3.6,-1.62 -3.6,-3.6s1.62,-3.6 3.6,-3.6 3.6,1.62 3.6,3.6 -1.62,3.6 -3.6,3.6z"
        )
    }
    val Ayuda by lazy {
        icono(
            "Ayuda",
            "M12,2C6.48,2 2,6.48 2,12s4.48,10 10,10 10,-4.48 10,-10S17.52,2 12,2zM13,19h-2v-2h2v2zM15.07,11.25l-0.9,0.92C13.45,12.9 13,13.5 13,15h-2v-0.5c0,-1.1 0.45,-2.1 1.17,-2.83l1.24,-1.26c0.37,-0.36 0.59,-0.86 0.59,-1.41 0,-1.1 -0.9,-2 -2,-2s-2,0.9 -2,2H8c0,-2.21 1.79,-4 4,-4s4,1.79 4,4c0,0.88 -0.36,1.68 -0.93,2.25z"
        )
    }
    val Reiniciar by lazy {
        icono(
            "Reiniciar",
            "M17.65,6.35C16.2,4.9 14.21,4 12,4c-4.42,0 -7.99,3.58 -7.99,8s3.57,8 7.99,8c3.73,0 6.84,-2.55 7.73,-6h-2.08c-0.82,2.33 -3.04,4 -5.65,4 -3.31,0 -6,-2.69 -6,-6s2.69,-6 6,-6c1.66,0 3.14,0.69 4.22,1.78L13,11h7V4l-2.35,2.35z"
        )
    }
    val Bandera by lazy { icono("Bandera", "M14.4,6L14,4H5v17h2v-7h5.6l0.4,2h7V6z") }
    val Pausa by lazy { icono("Pausa", "M6,19h4V5H6v14zM14,5v14h4V5h-4z") }
    val Cerrar by lazy {
        icono("Cerrar", "M19,6.41L17.59,5 12,10.59 6.41,5 5,6.41 10.59,12 5,17.59 6.41,19 12,17.59 17.59,19 19,17.59 13.41,12z")
    }
}

/** Círculo de color con un ícono dentro. */
@Composable
fun InsigniaIcono(icono: ImageVector, fondo: Color, tinte: Color = Color.White, tamano: Dp = 44.dp, modifier: Modifier = Modifier) {
    Box(modifier.size(tamano).clip(CircleShape).background(fondo), contentAlignment = Alignment.Center) {
        Icon(icono, contentDescription = null, tint = tinte, modifier = Modifier.size(tamano * 0.52f))
    }
}

/** Logo de Puzzle: cuatro piezas de colores (una torcida) sobre un cuadrado blanco redondeado. */
@Composable
fun MarcaPuzzle(tamano: Dp = 72.dp, modifier: Modifier = Modifier) {
    Canvas(modifier.size(tamano)) {
        val s = size.minDimension
        drawRoundRect(Color.White, size = Size(s, s), cornerRadius = CornerRadius(s * 0.28f))
        val margen = s * 0.2f
        val hueco = s * 0.07f
        val celda = (s - 2 * margen - hueco) / 2
        val radio = CornerRadius(celda * 0.28f)
        fun origen(col: Int, fila: Int) = Offset(margen + col * (celda + hueco), margen + fila * (celda + hueco))
        drawRoundRect(Morado, topLeft = origen(0, 0), size = Size(celda, celda), cornerRadius = radio)
        drawRoundRect(AmarilloPista, topLeft = origen(1, 0), size = Size(celda, celda), cornerRadius = radio)
        drawRoundRect(TurquesaVivo, topLeft = origen(0, 1), size = Size(celda, celda), cornerRadius = radio)
        val o = origen(1, 1)
        rotate(12f, pivot = Offset(o.x + celda / 2, o.y + celda / 2)) {
            drawRoundRect(Rosa, topLeft = o, size = Size(celda, celda), cornerRadius = radio)
        }
    }
}

/** Cabecera con degradado y esquinas inferiores redondeadas; ocupa también la barra de estado. */
@Composable
fun CabeceraDegradada(modifier: Modifier = Modifier, contenido: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp))
            .background(FondoCabecera)
            .drawBehind {
                drawCircle(Color.White.copy(alpha = 0.08f), radius = size.width * 0.36f, center = Offset(size.width * 0.96f, 0f))
                drawCircle(Color.White.copy(alpha = 0.06f), radius = size.width * 0.22f, center = Offset(size.width * 0.04f, size.height))
            }
            .statusBarsPadding()
            .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 24.dp),
        content = contenido
    )
}

/** Estado vacío ilustrado: círculo con ícono, título, texto y una acción opcional, centrado. */
@Composable
fun EstadoVacio(
    icono: ImageVector,
    titulo: String,
    texto: String,
    modifier: Modifier = Modifier,
    accion: (@Composable () -> Unit)? = null
) {
    Column(
        modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        InsigniaIcono(icono, MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.primary, tamano = 96.dp)
        Text(titulo, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        Text(texto, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        accion?.invoke()
    }
}

/** Botón de volver: cuadrado blanco de 44 dp con borde suave y la flecha. */
@Composable
fun BotonAtras(alVolver: () -> Unit, modifier: Modifier = Modifier, sobreDegradado: Boolean = false) {
    Box(
        modifier
            .size(44.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (sobreDegradado) Color.White.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surface)
            .clickable(role = Role.Button, onClickLabel = "Volver", onClick = alVolver),
        contentAlignment = Alignment.Center
    ) {
        Icon(Iconos.Atras, contentDescription = "Volver", tint = if (sobreDegradado) Color.White else MaterialTheme.colorScheme.onSurface)
    }
}

/** Fondo de tarjeta blanca con borde suave, como en el boceto de Figma. */
@Composable
fun Modifier.tarjeta(forma: Shape = RoundedCornerShape(16.dp)): Modifier =
    this.clip(forma).background(MaterialTheme.colorScheme.surface).border(1.dp, MaterialTheme.colorScheme.outline, forma)

/**
 * Cuadro de diálogo de Puzzly: tarjeta redondeada con ícono, título, mensaje y botones apilados.
 * Reemplaza al AlertDialog de Material para que todos los avisos se vean igual, en claro y en oscuro.
 * [peligro] pinta de rojo el botón principal (abandonar, borrar); [peligroCancelar] el secundario.
 */
@Composable
fun DialogoPuzzly(
    titulo: String,
    textoConfirmar: String,
    alConfirmar: () -> Unit,
    modifier: Modifier = Modifier,
    mensaje: String? = null,
    icono: ImageVector? = null,
    peligro: Boolean = false,
    textoCancelar: String? = null,
    alCancelar: (() -> Unit)? = null,
    peligroCancelar: Boolean = false,
    alCerrar: () -> Unit = alCancelar ?: {},
    contenido: (@Composable ColumnScope.() -> Unit)? = null
) {
    Dialog(onDismissRequest = alCerrar) {
        Column(
            modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(MaterialTheme.colorScheme.surface).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (icono != null) {
                InsigniaIcono(
                    icono,
                    if (peligro) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer,
                    if (peligro) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                    tamano = 56.dp
                )
            }
            Text(titulo, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            if (mensaje != null) {
                Text(
                    mensaje, style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center
                )
            }
            contenido?.invoke(this)
            Spacer(Modifier.height(4.dp))
            Button(
                onClick = alConfirmar,
                shape = RoundedCornerShape(14.dp),
                colors = if (peligro) ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error, contentColor = MaterialTheme.colorScheme.onError
                ) else ButtonDefaults.buttonColors(),
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) { Text(textoConfirmar, fontWeight = FontWeight.SemiBold) }
            if (textoCancelar != null && alCancelar != null) {
                TextButton(onClick = alCancelar, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                    Text(
                        textoCancelar,
                        color = if (peligroCancelar) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

/** Tarjeta de dato (ícono, valor y etiqueta) para el Inicio y el Perfil; se toca solo si hay [alTocar]. */
@Composable
fun RowScope.Dato(icono: ImageVector, color: Color, valor: String, etiqueta: String, alTocar: (() -> Unit)? = null) {
    Column(
        Modifier
            .weight(1f)
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surface)
            .then(if (alTocar != null) Modifier.clickable(role = Role.Button, onClick = alTocar) else Modifier)
            .padding(vertical = 14.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        InsigniaIcono(icono, color.copy(alpha = 0.14f), color, tamano = 40.dp)
        Text(valor, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
        Text(etiqueta, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
    }
}

package co.edu.univalle.puzzle.ui.acceso

import co.edu.univalle.puzzle.ui.tema.EmojiSobrio
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import co.edu.univalle.puzzle.ui.tema.AvatarIlustrado
import co.edu.univalle.puzzle.ui.tema.OpcionAvatar
import co.edu.univalle.puzzle.ui.tema.NombresAvatares
import co.edu.univalle.puzzle.ui.tema.TotalAvatares
import co.edu.univalle.puzzle.ui.tema.ondas
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import co.edu.univalle.puzzle.ui.tema.AmarilloPista
import co.edu.univalle.puzzle.ui.tema.Iconos
import co.edu.univalle.puzzle.ui.tema.Morado
import co.edu.univalle.puzzle.ui.tema.RojoError
import co.edu.univalle.puzzle.ui.tema.TextoPrincipal
import co.edu.univalle.puzzle.ui.tema.TextoSecundario
import co.edu.univalle.puzzle.ui.tema.Aparece
import co.edu.univalle.puzzle.ui.tema.FondoCabecera
import co.edu.univalle.puzzle.ui.tema.Rosa
import co.edu.univalle.puzzle.ui.tema.TurquesaVivo
import co.edu.univalle.puzzle.ui.tema.flota
import co.edu.univalle.puzzle.ui.tema.rebote
import androidx.compose.ui.unit.sp

private val Redondeo = RoundedCornerShape(16.dp)

/** Verdadero cuando los componentes se dibujan sobre el degradado morado de [PlantillaAcceso]. */
val LocalSobreDegradado = compositionLocalOf { false }

@Composable
fun CampoAcceso(
    etiqueta: String,
    valor: String,
    alCambiar: (String) -> Unit,
    placeholder: String = "",
    ayuda: String? = null,
    error: String? = null,
    esContrasena: Boolean = false,
    teclado: KeyboardType = KeyboardType.Text,
    icono: ImageVector? = null
) {
    val sobre = LocalSobreDegradado.current
    var visible by remember { mutableStateOf(false) }
    val contenedor = if (sobre) Color.White else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
    val tinte = if (sobre) Morado else MaterialTheme.colorScheme.onSurfaceVariant
    Column(Modifier.fillMaxWidth()) {
        Text(
            etiqueta, style = MaterialTheme.typography.labelLarge,
            color = if (sobre) Color.White else Color.Unspecified
        )
        Spacer(Modifier.height(6.dp))
        OutlinedTextField(
            value = valor,
            onValueChange = alCambiar,
            modifier = Modifier.fillMaxWidth(),
            shape = Redondeo,
            singleLine = true,
            isError = error != null,
            textStyle = MaterialTheme.typography.bodyLarge,
            colors = if (sobre) OutlinedTextFieldDefaults.colors(
                focusedContainerColor = Color.White,
                unfocusedContainerColor = Color.White,
                errorContainerColor = Color.White,
                focusedTextColor = TextoPrincipal,
                unfocusedTextColor = TextoPrincipal,
                errorTextColor = TextoPrincipal,
                focusedPlaceholderColor = TextoSecundario,
                unfocusedPlaceholderColor = TextoSecundario,
                errorPlaceholderColor = TextoSecundario,
                focusedBorderColor = Color(0xFFCFC3FF),
                unfocusedBorderColor = Color.Transparent,
                errorBorderColor = RojoError,
                cursorColor = Morado,
                errorCursorColor = Morado
            ) else OutlinedTextFieldDefaults.colors(
                focusedContainerColor = contenedor,
                unfocusedContainerColor = contenedor,
                errorContainerColor = contenedor
            ),
            placeholder = { Text(placeholder) },
            leadingIcon = icono?.let { { Icon(it, contentDescription = null, tint = tinte) } },
            keyboardOptions = KeyboardOptions(
                keyboardType = if (esContrasena) KeyboardType.Password else teclado
            ),
            visualTransformation = if (esContrasena && !visible) PasswordVisualTransformation()
            else VisualTransformation.None,
            trailingIcon = if (esContrasena) {
                {
                    IconButton(onClick = { visible = !visible }) {
                        Icon(
                            if (visible) Iconos.OjoCerrado else Iconos.Ojo,
                            contentDescription = if (visible) "Ocultar contraseña" else "Mostrar contraseña",
                            tint = tinte
                        )
                    }
                }
            } else null
        )
        val nota = error ?: ayuda
        if (nota != null) {
            when {
                error != null && sobre -> Text(
                    nota,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = RojoError,
                    modifier = Modifier.padding(top = 6.dp).clip(RoundedCornerShape(8.dp)).background(Color.White)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
                else -> Text(
                    nota,
                    style = MaterialTheme.typography.bodySmall,
                    color = when {
                        error != null -> MaterialTheme.colorScheme.error
                        sobre -> Color.White
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.padding(top = 4.dp, start = 4.dp)
                )
            }
        }
    }
}

@Composable
fun BotonPrincipal(texto: String, habilitado: Boolean, cargando: Boolean = false, alPulsar: () -> Unit) {
    val sobre = LocalSobreDegradado.current
    Button(
        onClick = alPulsar,
        enabled = habilitado && !cargando,
        shape = Redondeo,
        colors = if (sobre) ButtonDefaults.buttonColors(
            containerColor = Color.White,
            contentColor = Morado,
            disabledContainerColor = Color.White.copy(alpha = 0.28f),
            disabledContentColor = Color.White
        ) else ButtonDefaults.buttonColors(),
        modifier = Modifier.fillMaxWidth().height(54.dp)
    ) {
        if (cargando) CircularProgressIndicator(
            Modifier.size(22.dp), strokeWidth = 2.dp,
            color = if (sobre) Morado else MaterialTheme.colorScheme.onPrimary
        )
        else Text(texto, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun BotonSecundario(texto: String, alPulsar: () -> Unit) {
    val sobre = LocalSobreDegradado.current
    if (sobre) {
        OutlinedButton(
            onClick = alPulsar,
            shape = Redondeo,
            border = BorderStroke(1.5.dp, Color.White),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
            modifier = Modifier.fillMaxWidth().height(54.dp)
        ) { Text(texto, fontWeight = FontWeight.SemiBold) }
    } else {
        OutlinedButton(onClick = alPulsar, shape = Redondeo, modifier = Modifier.fillMaxWidth().height(54.dp)) {
            Text(texto, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
fun CasillaAcceso(texto: String, marcada: Boolean, alCambiar: (Boolean) -> Unit, enlace: Pair<String, () -> Unit>? = null) {
    val sobre = LocalSobreDegradado.current
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Checkbox(
            checked = marcada, onCheckedChange = alCambiar,
            colors = if (sobre) CheckboxDefaults.colors(
                checkedColor = AmarilloPista, checkmarkColor = TextoPrincipal, uncheckedColor = Color.White
            ) else CheckboxDefaults.colors()
        )
        Text(
            texto,
            style = MaterialTheme.typography.bodyMedium,
            color = if (sobre) Color.White else Color.Unspecified,
            modifier = Modifier.clickable(role = Role.Checkbox) { alCambiar(!marcada) }
        )
        if (enlace != null) {
            TextButton(
                onClick = enlace.second,
                colors = if (sobre) ButtonDefaults.textButtonColors(contentColor = Color.White) else ButtonDefaults.textButtonColors()
            ) { Text(enlace.first, fontWeight = if (sobre) FontWeight.Bold else null) }
        }
    }
}

@Composable
fun AvisoError(mensaje: String) {
    val sobre = LocalSobreDegradado.current
    Text(
        mensaje,
        color = if (sobre) RojoError else MaterialTheme.colorScheme.error,
        fontWeight = if (sobre) FontWeight.SemiBold else null,
        style = MaterialTheme.typography.bodyMedium,
        modifier = Modifier
            .fillMaxWidth()
            .clip(Redondeo)
            .background(if (sobre) Color.White else MaterialTheme.colorScheme.error.copy(alpha = 0.08f))
            .padding(12.dp)
    )
}

@Composable
fun EnlaceInferior(pregunta: String, accion: String, alPulsar: () -> Unit) {
    val sobre = LocalSobreDegradado.current
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
        Text(
            pregunta,
            color = if (sobre) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium
        )
        TextButton(
            onClick = alPulsar,
            colors = if (sobre) ButtonDefaults.textButtonColors(contentColor = Color.White) else ButtonDefaults.textButtonColors()
        ) { Text(accion, fontWeight = if (sobre) FontWeight.ExtraBold else FontWeight.SemiBold) }
    }
}

/** Escenario del avatar: el personaje elegido, grande, rebota al cambiar y tiene su nombre; abajo, los ocho. */
@Composable
fun SelectorAvatar(seleccionado: Int, alElegir: (Int) -> Unit) {
    val sobre = LocalSobreDegradado.current
    val acento = if (sobre) Color.White else MaterialTheme.colorScheme.primary
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.padding(14.dp).size(96.dp).ondas(acento.copy(alpha = 0.9f), aros = 2), contentAlignment = Alignment.Center) {
            Box(Modifier.rebote(clave = seleccionado)) { AvatarIlustrado(seleccionado, 96.dp) }
        }
        Text(
            NombresAvatares.getOrElse(seleccionado) { "" },
            style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold,
            color = if (sobre) Color.White else MaterialTheme.colorScheme.onSurface
        )
        Text(
            "Toca otro para cambiar", style = MaterialTheme.typography.bodySmall,
            color = if (sobre) Color.White.copy(alpha = 0.9f) else MaterialTheme.colorScheme.onSurfaceVariant
        )
        // Dos filas de cuatro: se ven los ocho a la vez, sin tener que deslizar para descubrirlos.
        for (fila in (0 until TotalAvatares).chunked(4)) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                for (i in fila) OpcionAvatar(i, i == seleccionado, acento) { alElegir(i) }
            }
        }
    }
}

/** Piezas pequeñas del encabezado: van a la derecha, lejos del texto, para no restarle contraste. */
private val PiezasEncabezado = listOf(
    PiezaFlotante(0.70f, 0.28f, 18.dp, AmarilloPista, 18f, 0.00f),
    PiezaFlotante(0.84f, 0.72f, 26.dp, TurquesaVivo, -14f, 0.35f),
    PiezaFlotante(0.95f, 0.25f, 20.dp, Rosa, 22f, 0.65f),
    PiezaFlotante(0.60f, 0.80f, 14.dp, Color.White, 30f, 0.50f)
)

/**
 * Encabezado de las pantallas sociales y de duelos: tarjeta con degradado, piezas que flotan y el
 * [emoji] dentro de una insignia que entra con rebote y flota. Sin flecha de volver: se vuelve con el
 * gesto o el botón de atrás del teléfono.
 */
@Composable
fun EncabezadoAcceso(titulo: String, subtitulo: String?, emoji: String? = null) {
    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(FondoCabecera)) {
        PiezasFlotantes(Modifier.matchParentSize(), piezas = PiezasEncabezado, opacidad = 0.14f)
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (emoji != null) {
                Box(
                    Modifier.size(54.dp).rebote(100).flota(3.dp).clip(RoundedCornerShape(18.dp))
                        .background(Color.White.copy(alpha = 0.22f)),
                    contentAlignment = Alignment.Center
                ) { EmojiSobrio(emoji, 28.sp) }
            }
            Column(Modifier.weight(1f)) {
                Aparece(0, desplazamiento = 12.dp) {
                    Text(titulo, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold, color = Color.White)
                }
                if (subtitulo != null) {
                    Aparece(120, desplazamiento = 12.dp) {
                        Text(subtitulo, style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.92f))
                    }
                }
            }
        }
    }
}

/**
 * Encabezado ligero de las pantallas interiores (amigos, duelos, editar perfil, elegir imagen): una barra de
 * acento fina, el título y una línea de apoyo, sin banner ni emojis ([emoji] se conserva solo por compatibilidad). El banner grande queda para el acceso y
 * las pantallas principales, así no se repite el mismo bloque pesado en cada pantalla.
 */
@Composable
fun EncabezadoCompacto(titulo: String, subtitulo: String?, emoji: String? = null, modifier: Modifier = Modifier) {
    Row(
        modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (emoji != null) {
            Box(
                Modifier.size(46.dp).clip(RoundedCornerShape(15.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) { EmojiSobrio(emoji, 24.sp) }
        } else {
            Box(
                Modifier.size(4.dp, 38.dp).clip(RoundedCornerShape(2.dp))
                    .background(MaterialTheme.colorScheme.primary)
            )
        }
        Column(Modifier.weight(1f)) {
            Aparece(0, desplazamiento = 8.dp) {
                Text(
                    titulo, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold,
                    maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                )
            }
            if (subtitulo != null) {
                Aparece(100, desplazamiento = 8.dp) {
                    Text(
                        subtitulo, style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2
                    )
                }
            }
        }
    }
}

package co.edu.univalle.puzzle.ui.acceso

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import co.edu.univalle.puzzle.ui.tema.Aparece
import co.edu.univalle.puzzle.ui.tema.Morado
import co.edu.univalle.puzzle.ui.tema.MoradoOscuro
import co.edu.univalle.puzzle.ui.tema.PuzzleTheme

/**
 * Fondo de las pantallas de acceso. Es el mismo en modo claro y oscuro, y los textos blancos que van
 * encima cumplen AA (el tramo más claro, [Morado], da 5,3:1 con el blanco).
 */
private val FondoAcceso = Brush.verticalGradient(listOf(Morado, MoradoOscuro))

/**
 * Marco común de Login, Registro, Recuperar y Completar perfil: todo el fondo es un degradado morado con
 * piezas de colores flotando, y el formulario va directo encima, con campos blancos y botón amarillo
 * (los componentes de [ComponentesAcceso] se adaptan solos mediante [LocalSobreDegradado]).
 *
 * Con [compacta] el título va a la izquierda y sin logo; si no, se muestra centrado y, si [conLogo], con el
 * logo animado, que se oculta mientras el teclado está abierto. No lleva flecha de volver: se vuelve con
 * el gesto o el botón de atrás del teléfono.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PlantillaAcceso(
    titulo: String,
    subtitulo: String? = null,
    compacta: Boolean = false,
    conLogo: Boolean = false,
    contenido: @Composable ColumnScope.() -> Unit
) {
    val tecladoVisible = WindowInsets.isImeVisible
    Box(Modifier.fillMaxSize().background(FondoAcceso)) {
        PiezasFlotantes(Modifier.fillMaxSize(), opacidad = 0.10f)
        Column(
            Modifier.fillMaxSize().statusBarsPadding().imePadding()
                .verticalScroll(rememberScrollState()).navigationBarsPadding()
                .padding(horizontal = 24.dp)
        ) {
            if (compacta) {
                Column(Modifier.fillMaxWidth().padding(top = 28.dp, bottom = 22.dp)) {
                    TextosCabecera(titulo, subtitulo, TextAlign.Start)
                }
            } else {
                Column(Modifier.fillMaxWidth().padding(top = 28.dp, bottom = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    if (conLogo && !tecladoVisible) {
                        LogoAnimado(96.dp)
                        Spacer(Modifier.height(12.dp))
                    }
                    TextosCabecera(titulo, subtitulo, TextAlign.Center, grande = conLogo)
                }
            }
            Aparece(120, Modifier.fillMaxWidth(), desplazamiento = 16.dp) {
                CompositionLocalProvider(LocalSobreDegradado provides true) {
                    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp), content = contenido)
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun TextosCabecera(titulo: String, subtitulo: String?, alineacion: TextAlign, grande: Boolean = false) {
    Text(
        titulo,
        style = if (grande) MaterialTheme.typography.headlineLarge else MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold,
        color = Color.White,
        textAlign = alineacion
    )
    if (subtitulo != null) {
        Text(subtitulo, style = MaterialTheme.typography.bodyMedium, color = Color.White, textAlign = alineacion)
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 640, name = "Plantilla · compacta")
@Composable
private fun VistaPlantilla() = PuzzleTheme {
    PlantillaAcceso("Crear cuenta", "Necesaria para amigos, duelos y ranking", compacta = true) {
        Text("Contenido del formulario", color = Color.White)
    }
}

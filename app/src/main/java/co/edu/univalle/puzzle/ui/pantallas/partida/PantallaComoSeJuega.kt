package co.edu.univalle.puzzle.ui.pantallas.partida

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import co.edu.univalle.puzzle.ui.acceso.BotonPrincipal
import co.edu.univalle.puzzle.ui.tema.PuzzleTheme

private val Verde = Color(0xFF3CC29A)
private val Naranja = Color(0xFFF2A93B)

@Composable
fun PantallaComoSeJuega(
    alEntendido: (noVolverAMostrar: Boolean) -> Unit,
    alVolver: () -> Unit = { alEntendido(false) },
    conCasilla: Boolean = false
) {
    var noVolver by remember { mutableStateOf(true) }
    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .systemBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(
                Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(Color.White)
                    .clickable(role = Role.Button, onClickLabel = "Volver", onClick = alVolver),
                contentAlignment = Alignment.Center
            ) { Text("←", fontWeight = FontWeight.Bold) }
            Column {
                Text("Cómo se juega", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text("Puzzle deslizante", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        Paso(1, "Hay una casilla vacía", "La imagen está dividida en piezas y falta una. Ese espacio es la clave.") {
            MiniTablero(vacia = 4, movibles = emptySet())
        }
        Paso(2, "Desliza hacia el hueco", "Solo se mueven las piezas que están al lado del espacio vacío: arriba, abajo o a los lados.") {
            MiniTablero(vacia = 4, movibles = setOf(1, 3, 5, 7))
        }
        Paso(3, "Arma la imagen", "Planea tus movimientos: menos movimientos y menos tiempo = más puntos.") {
            MiniTablero(vacia = 8, movibles = emptySet(), resuelto = true)
        }

        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Naranja.copy(alpha = 0.14f)).padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text("Consejo", fontWeight = FontWeight.Bold, color = Naranja)
            Text("Arma primero la fila de arriba y la columna izquierda; luego el resto es más fácil.")
        }

        BotonPrincipal("¡Entendido, a jugar!", habilitado = true, alPulsar = { alEntendido(conCasilla && noVolver) })
        if (conCasilla) {
            Row(
                Modifier.fillMaxWidth().clickable(role = Role.Checkbox) { noVolver = !noVolver },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Checkbox(checked = noVolver, onCheckedChange = { noVolver = it })
                Text("No volver a mostrar", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun Paso(numero: Int, titulo: String, texto: String, dibujo: @Composable () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Color.White).padding(14.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(84.dp)) { dibujo() }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    Modifier.size(24.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center
                ) { Text("$numero", color = Color.White, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold) }
                Text(titulo, fontWeight = FontWeight.Bold)
            }
            Text(texto, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun MiniTablero(vacia: Int, movibles: Set<Int>, resuelto: Boolean = false) {
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        for (fila in 0 until 3) {
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                for (columna in 0 until 3) {
                    val i = fila * 3 + columna
                    val fondo = when {
                        i == vacia -> Color.Transparent
                        resuelto || i !in movibles -> Verde.copy(alpha = 0.75f)
                        else -> MaterialTheme.colorScheme.primary
                    }
                    Box(
                        Modifier.weight(1f).aspectRatio(1f).clip(RoundedCornerShape(4.dp)).background(fondo)
                            .then(if (i == vacia) Modifier.border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(4.dp)) else Modifier)
                            .then(if (i in movibles) Modifier.border(2.dp, Naranja, RoundedCornerShape(4.dp)) else Modifier)
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 800, name = "04b · Cómo se juega")
@Composable
private fun VistaComoSeJuega() = PuzzleTheme { PantallaComoSeJuega(alEntendido = {}, conCasilla = true) }

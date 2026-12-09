package co.edu.univalle.puzzle.ui.pantallas.perfil

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import co.edu.univalle.puzzle.dominio.perfil.Logro

/** Aviso «Logro desbloqueado» en las pantallas de resultado 06 y 09 (T-59, RF-46). */
@Composable
fun AnuncioLogro(logro: Logro) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color(0xFFFFF4D6)).padding(12.dp)
            .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(logro.icono, style = MaterialTheme.typography.titleLarge)
        Column {
            Text("¡Logro desbloqueado! · ${logro.nombre}", fontWeight = FontWeight.Bold)
            Text(logro.condicion, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** Un logro en el perfil: obtenido a color, bloqueado atenuado y con su condición (RF-46). */
@Composable
fun FilaLogro(logro: Logro, obtenido: Boolean) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color.White).padding(12.dp)
            .alpha(if (obtenido) 1f else 0.45f)
            .semantics(mergeDescendants = true) {
                contentDescription = "${logro.nombre}, ${if (obtenido) "obtenido" else "bloqueado"}: ${logro.condicion}"
            },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(if (obtenido) logro.icono else "🔒", style = MaterialTheme.typography.titleLarge)
        Column(Modifier.weight(1f)) {
            Text(logro.nombre, fontWeight = FontWeight.SemiBold)
            Text(logro.condicion, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (obtenido) Text("✓", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
    }
}

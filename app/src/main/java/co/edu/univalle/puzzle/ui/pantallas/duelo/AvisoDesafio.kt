package co.edu.univalle.puzzle.ui.pantallas.duelo

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import co.edu.univalle.puzzle.dominio.duelo.Desafios

/**
 * 15b · Aviso de desafío (T-37, RF-51): con la app abierta, en Inicio aparece «⚔ Laura te retó ·
 * 4×4 · Expira en 1:58» con «Ver». La notificación del sistema la manda AvisosEnVivo (T-62).
 */
@Composable
fun AvisoDesafio(alVer: (dueloId: String) -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val vm: MisDuelosViewModel = viewModel(key = "aviso_desafio", factory = MisDuelosViewModel.fabrica(fuenteDuelos(context)))
    val e by vm.estado.collectAsStateWithLifecycle()
    val d = e.lista.recibidos.firstOrNull() ?: return
    val nombre = e.rival(d)?.nombre?.substringBefore(' ')?.ifBlank { null } ?: "Un amigo"
    Row(
        modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color(0xFF2B2740)).padding(start = 16.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            "⚔ $nombre te retó · ${d.dificultad}×${d.dificultad} · Expira en ${Desafios.formatoRestante(Desafios.restanteMs(d, e.ahoraMs))}",
            color = Color.White, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f)
        )
        TextButton(onClick = { alVer(d.id) }) { Text("Ver", color = NaranjaSobreOscuro, fontWeight = FontWeight.Bold) }
    }
}

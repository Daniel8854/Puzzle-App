package co.edu.univalle.puzzle.ui.pantallas.duelo

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import co.edu.univalle.puzzle.dominio.duelo.FilaHistorial
import co.edu.univalle.puzzle.dominio.duelo.HistorialDuelos
import co.edu.univalle.puzzle.dominio.duelo.ResultadoHistorial
import co.edu.univalle.puzzle.ui.acceso.EncabezadoAcceso

/** Historial de duelos (T-60, RF-47): los últimos 20, del más reciente al más antiguo. */
@Composable
fun PantallaHistorialDuelos(alVolver: () -> Unit) {
    Column(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).systemBarsPadding()
            .verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        EncabezadoAcceso("Historial VS", "Tus últimos ${HistorialDuelos.LIMITE} duelos", alVolver)
        UltimosDuelos(limite = HistorialDuelos.LIMITE, alVerTodos = null, titulo = false)
    }
}

/** Sección «Últimos duelos · Historial VS» del perfil (pantalla 10) y de la pantalla completa. */
@Composable
fun UltimosDuelos(limite: Int, alVerTodos: (() -> Unit)?, titulo: Boolean = true) {
    val context = LocalContext.current
    val vm: HistorialDuelosViewModel = viewModel(key = "historial_duelos", factory = HistorialDuelosViewModel.fabrica(fuenteDuelos(context)))
    val e by vm.estado.collectAsStateWithLifecycle()
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (titulo) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Últimos duelos", fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                if (alVerTodos != null && e.filas.size > limite) TextButton(onClick = alVerTodos) { Text("Ver todos") }
            }
        }
        when {
            e.cargando -> Text("Cargando…", style = MaterialTheme.typography.bodySmall)
            e.filas.isEmpty() -> Text(
                "Aún no has jugado ningún duelo.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            else -> e.filas.take(limite).forEach { FilaHistorialDuelo(it, e, vm.reloj()) }
        }
    }
}

@Composable
private fun FilaHistorialDuelo(f: FilaHistorial, e: EstadoHistorial, ahoraMs: Long) {
    val rival = e.jugadores[f.rivalUid]
    val nombre = rival?.nombre ?: "Jugador"
    val color = when (f.resultado) {
        ResultadoHistorial.VICTORIA -> VerdeTexto
        ResultadoHistorial.EMPATE -> NaranjaTexto
        ResultadoHistorial.DERROTA -> RojoTexto
        ResultadoHistorial.CANCELADO -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val detalle = HistorialDuelos.detalle(f, ahoraMs)
    val marcador = HistorialDuelos.marcador(f)
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color.White).padding(12.dp)
            .semantics(mergeDescendants = true) {
                contentDescription = "Duelo contra $nombre, $detalle, ${f.resultado.texto}, marcador $marcador"
            },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        AvatarDuelo(rival, 40.dp)
        Column(Modifier.weight(1f)) {
            Text("vs $nombre", fontWeight = FontWeight.SemiBold)
            Text(detalle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(f.resultado.texto, color = color, fontWeight = FontWeight.Bold)
            Text(marcador, style = MaterialTheme.typography.bodySmall)
        }
    }
}

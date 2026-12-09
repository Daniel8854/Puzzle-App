package co.edu.univalle.puzzle.ui.pantallas.perfil

import android.content.ClipData
import android.content.ClipboardManager
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import co.edu.univalle.puzzle.dominio.perfil.TextosPerfil
import co.edu.univalle.puzzle.dominio.perfil.Logro
import co.edu.univalle.puzzle.ui.pantallas.duelo.UltimosDuelos
import co.edu.univalle.puzzle.dominio.ranking.TablaRanking
import co.edu.univalle.puzzle.ui.navegacion.Rutas
import co.edu.univalle.puzzle.ui.pantallas.BarraInferior

/** 12 · Perfil (T-57, RF-45). */
@Composable
fun PantallaPerfil(alNavegar: (String) -> Unit, alEditar: () -> Unit = {}) {
    val context = LocalContext.current
    val vm: PerfilViewModel = viewModel(key = "perfil", factory = PerfilViewModel.fabrica(context))
    val e by vm.estado.collectAsStateWithLifecycle()
    // Al volver de «Editar perfil» se lee de nuevo el nombre y el avatar.
    LaunchedEffect(Unit) { vm.alMostrar() }
    Scaffold(
        bottomBar = { BarraInferior(Rutas.PERFIL, alNavegar) },
        containerColor = MaterialTheme.colorScheme.background
    ) { relleno ->
        Column(
            Modifier.fillMaxSize().padding(relleno).statusBarsPadding().verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header · Perfil
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Perfil", Modifier.weight(1f), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                TextButton(onClick = { alNavegar(Rutas.CONFIGURACION) }) { Text("⚙", style = MaterialTheme.typography.titleLarge) }
            }
            val p = e.perfil
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                // T-58: el lápiz (✎) abre «Editar perfil».
                Box(Modifier.clickable(onClickLabel = "Editar perfil", role = Role.Button, onClick = alEditar)) {
                    AvatarPerfil(p?.nombre ?: "?", p?.avatar ?: 0, p?.foto, 88.dp)
                    Box(
                        Modifier.align(Alignment.BottomEnd).size(28.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) { Text("✎", color = Color.White) }
                }
                Text(p?.nombre ?: "Jugador", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                if (p != null) {
                    Text(
                        listOfNotNull(TextosPerfil.usuario(p.nombre), p.unidoEnMs?.let(TextosPerfil::unido)).joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    p.codigo?.let { codigo ->
                        val context = LocalContext.current
                        TextButton(onClick = {
                            context.getSystemService(ClipboardManager::class.java)
                                ?.setPrimaryClip(ClipData.newPlainText("Código de amigo", codigo))
                            Toast.makeText(context, "Código copiado", Toast.LENGTH_SHORT).show()
                        }) { Text("Código $codigo · Copiar") }
                    }
                }
                if (e.sinConexion) {
                    Text(
                        "Sin conexión: algunos datos pueden no estar al día.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error
                    )
                }
            }
            // Stats · Perfil
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Dato("${e.puzzles}", "Puzzles")
                Dato(e.victorias?.toString() ?: "—", "Victorias VS")
                Dato(TextosPerfil.racha(e.racha), "Racha")
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Dato(e.trofeos?.temporada?.let(TablaRanking::miles) ?: "—", "Trofeos del mes")
                Dato(e.trofeos?.total?.let(TablaRanking::miles) ?: "—", "Trofeos en total")
            }
            // Récords
            Text("Récords", fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                for (n in 3..5) Dato(e.records[n]?.let(TablaRanking::miles) ?: "—", "$n×$n")
            }
            // Últimos duelos · Historial VS (T-60, RF-47): los 3 más recientes; «Ver todos» abre los 20.
            UltimosDuelos(limite = 3, alVerTodos = { alNavegar(Rutas.HISTORIAL_DUELOS) })
            // Logros (T-59, RF-46): todos, los bloqueados atenuados con su condición.
            Text("Logros · ${e.logros.size} de ${Logro.entries.size}", fontWeight = FontWeight.Bold)
            Logro.entries.forEach { FilaLogro(it, it.id in e.logros) }
            // Acciones · Perfil
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = alEditar,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).height(52.dp)
                ) { Text("Editar perfil", fontWeight = FontWeight.SemiBold) }
                OutlinedButton(
                    onClick = { alNavegar(Rutas.AMIGOS) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).height(52.dp)
                ) { Text("Agregar amigo", fontWeight = FontWeight.SemiBold) }
            }
        }
    }
}

@Composable
fun RowScope.Dato(valor: String, etiqueta: String) {
    Column(
        Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).background(Color.White).padding(vertical = 14.dp)
            .semantics(mergeDescendants = true) {},
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(valor, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        Text(etiqueta, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

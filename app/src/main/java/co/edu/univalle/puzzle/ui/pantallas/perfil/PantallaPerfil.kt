package co.edu.univalle.puzzle.ui.pantallas.perfil

import android.content.ClipData
import android.content.ClipboardManager
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.heightIn
import co.edu.univalle.puzzle.ui.tema.AmarilloPista
import co.edu.univalle.puzzle.ui.tema.CabeceraDegradada
import co.edu.univalle.puzzle.ui.tema.Dato
import co.edu.univalle.puzzle.ui.tema.Iconos
import co.edu.univalle.puzzle.ui.tema.NaranjaOscuro
import co.edu.univalle.puzzle.ui.tema.Rosa
import co.edu.univalle.puzzle.ui.tema.Turquesa
import co.edu.univalle.puzzle.ui.tema.TextoPrincipal
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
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
import co.edu.univalle.puzzle.ui.pantallas.duelo.MiJugadorViewModel

/** 12 · Perfil (T-57, RF-45). */
@Composable
fun PantallaPerfil(alNavegar: (String) -> Unit, alEditar: () -> Unit = {}) {
    val context = LocalContext.current
    val vm: PerfilViewModel = viewModel(key = "perfil", factory = PerfilViewModel.fabrica(context))
    val e by vm.estado.collectAsStateWithLifecycle()
    // Al volver de «Editar perfil» se lee de nuevo el nombre y el avatar.
    LaunchedEffect(Unit) { vm.alMostrar() }
    // Mientras llega el perfil de la nube se usa el que ya está en memoria (si no, se vería un «Jugador» genérico un instante).
    val miJugador: MiJugadorViewModel = viewModel(key = "mi_jugador", factory = MiJugadorViewModel.fabrica())
    val yo by miJugador.jugador.collectAsStateWithLifecycle()
    Scaffold(
        bottomBar = { BarraInferior(Rutas.PERFIL, alNavegar) },
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0)
    ) { relleno ->
        Column(Modifier.fillMaxSize().padding(relleno).verticalScroll(rememberScrollState())) {
            val p = e.perfil
            val conocido = p != null || yo != null
            val nombreMostrado = p?.nombre ?: yo?.nombre
            CabeceraDegradada {
                // Header · Perfil: título a la izquierda y ajustes a la derecha.
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Perfil", Modifier.weight(1f), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = Color.White)
                    Box(
                        Modifier.size(48.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.2f))
                            .clickable(role = Role.Button, onClickLabel = "Configuración") { alNavegar(Rutas.CONFIGURACION) },
                        contentAlignment = Alignment.Center
                    ) { Icon(Iconos.Ajustes, contentDescription = "Configuración", tint = Color.White) }
                }
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    // T-58: el lápiz abre «Editar perfil».
                    Box(Modifier.clickable(onClickLabel = "Editar perfil", role = Role.Button, onClick = alEditar)) {
                        Box(Modifier.size(96.dp).clip(CircleShape).background(Color.White).padding(4.dp)) {
                            if (conocido) AvatarPerfil(p?.avatar ?: yo?.avatar ?: 0, if (p != null) p.foto else yo?.foto, 88.dp)
                        }
                        Box(
                            Modifier.align(Alignment.BottomEnd).size(32.dp).clip(CircleShape).background(AmarilloPista),
                            contentAlignment = Alignment.Center
                        ) { Icon(Iconos.Editar, contentDescription = null, tint = TextoPrincipal, modifier = Modifier.size(18.dp)) }
                    }
                    Text(nombreMostrado ?: " ", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Color.White)
                    if (p != null) {
                        Text(
                            listOfNotNull(TextosPerfil.usuario(p.nombre), p.unidoEnMs?.let(TextosPerfil::unido)).joinToString(" · "),
                            style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.88f)
                        )
                        p.codigo?.let { codigo ->
                            val context = LocalContext.current
                            Row(
                                Modifier
                                    .padding(top = 6.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(Color.White.copy(alpha = 0.2f))
                                    .clickable(role = Role.Button, onClickLabel = "Copiar código de amigo") {
                                        context.getSystemService(ClipboardManager::class.java)
                                            ?.setPrimaryClip(ClipData.newPlainText("Código de amigo", codigo))
                                        Toast.makeText(context, "Código copiado", Toast.LENGTH_SHORT).show()
                                    }
                                    .heightIn(min = 44.dp)
                                    .padding(horizontal = 16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) { Text("Código $codigo · Copiar", color = Color.White, fontWeight = FontWeight.SemiBold) }
                        }
                    }
                    if (e.sinConexion) {
                        Text(
                            "Sin conexión: algunos datos pueden no estar al día.",
                            style = MaterialTheme.typography.bodySmall, color = Color.White
                        )
                    }
                }
            }
        Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            // Stats · Perfil
            val primario = MaterialTheme.colorScheme.primary
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Dato(Iconos.Pieza, Turquesa, "${e.puzzles}", "Puzzles")
                Dato(Iconos.Rayo, Rosa, e.victorias?.toString() ?: "—", "Victorias VS")
                Dato(Iconos.Llama, NaranjaOscuro, TextosPerfil.racha(e.racha), "Racha")
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Dato(Iconos.Ranking, primario, e.trofeos?.temporada?.let(TablaRanking::miles) ?: "—", "Trofeos del mes")
                Dato(Iconos.Estrella, NaranjaOscuro, e.trofeos?.total?.let(TablaRanking::miles) ?: "—", "Trofeos en total")
            }
            Seccion("Récords")
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                for (n in 3..5) Dato(Iconos.Check, Turquesa, e.records[n]?.let(TablaRanking::miles) ?: "—", "$n×$n")
            }
            // Últimos duelos · Historial VS (T-60, RF-47): los 3 más recientes; «Ver todos» abre los 20.
            UltimosDuelos(limite = 3, alVerTodos = { alNavegar(Rutas.HISTORIAL_DUELOS) })
            // Logros (T-59, RF-46): todos, los bloqueados atenuados con su condición.
            Seccion("Logros · ${e.logros.size} de ${Logro.entries.size}")
            Logro.entries.forEach { FilaLogro(it, it.id in e.logros) }
            // Acciones · Perfil
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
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
}

@Composable
private fun Seccion(titulo: String) {
    Text(titulo, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
}

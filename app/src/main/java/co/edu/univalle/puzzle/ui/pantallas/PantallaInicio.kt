package co.edu.univalle.puzzle.ui.pantallas

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import co.edu.univalle.puzzle.motor.Dificultad
import co.edu.univalle.puzzle.ui.juego.formatoPuntos
import co.edu.univalle.puzzle.ui.navegacion.Rutas
import co.edu.univalle.puzzle.ui.pantallas.modos.ModoJuego
import co.edu.univalle.puzzle.ui.tema.PuzzleTheme

private val Naranja = Color(0xFFF2A93B)
private val Verde = Color(0xFF3CC29A)

/**
 * Pantalla 03 · Inicio (T-30). Clásico y Contrarreloj empiezan de una vez con la dificultad elegida
 * y una imagen automática; «Ver todos» abre la pantalla de modos para elegir la imagen a mano.
 */
@Composable
fun PantallaInicio(
    alNavegar: (String) -> Unit,
    alJugar: (modo: String, dificultad: Int, imagenId: String) -> Unit,
    vm: InicioViewModel = viewModel(factory = InicioViewModel.fabrica(LocalContext.current))
) {
    val estado by vm.estado.collectAsStateWithLifecycle()
    LaunchedEffect(estado.jugada) {
        estado.jugada?.let {
            vm.navegacionHecha()
            alJugar(it.modo, it.dificultad, it.imagenId)
        }
    }
    ContenidoInicio(estado, alNavegar, vm::jugar, vm::elegirDificultad)
}

@Composable
private fun ContenidoInicio(
    estado: EstadoInicio,
    alNavegar: (String) -> Unit,
    alJugar: (ModoJuego) -> Unit,
    alElegirDificultad: (Dificultad) -> Unit
) {
    Scaffold(bottomBar = { BarraInferior(Rutas.INICIO, alNavegar) }) { relleno ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(relleno)
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Saludo(estado.nombre)

            Row(verticalAlignment = Alignment.CenterVertically) {
                Titulo("Modos de juego", Modifier.weight(1f))
                TextButton(onClick = { alNavegar(Rutas.MODOS) }) { Text("Ver todos") }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ModoMini("∞", MaterialTheme.colorScheme.primary, "Clásico", "Sin límite de tiempo") { alJugar(ModoJuego.CLASICO) }
                ModoMini("60s", Naranja, "Contrarreloj", "Gana antes que el reloj") { alJugar(ModoJuego.CONTRARRELOJ) }
                ModoMini("+", Verde, "Mis fotos", "Usa fotos de tu teléfono") { alNavegar(Rutas.MIS_FOTOS) }
            }
            if (estado.preparando) {
                Text("Preparando el puzzle…", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            estado.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }

            Titulo("Dificultad")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Dificultad.entries.forEach { d ->
                    FilterChip(
                        selected = d == estado.dificultad,
                        onClick = { alElegirDificultad(d) },
                        label = { Text("${d.tamano}×${d.tamano} ${d.nombre}") }
                    )
                }
            }

            Titulo("Tu progreso")
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Dato("${estado.completadas}", "Completados")
                val n = estado.dificultad.tamano
                Dato(estado.records[n]?.let(::formatoPuntos) ?: "—", "Récord ${n}×${n}")
                Dato("—", "Ranking")
            }

            // Accesos que en el Figma están en Perfil (llega en el Sprint 3).
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Acceso("⚔ Duelo VS") { alNavegar(Rutas.DUELO) }
                Acceso("Amigos") { alNavegar(Rutas.AMIGOS) }
                Acceso("Configuración") { alNavegar(Rutas.CONFIGURACION) }
            }
        }
    }
}

@Composable
private fun Saludo(nombre: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(
            Modifier.size(48.dp).clip(CircleShape).background(Naranja),
            contentAlignment = Alignment.Center
        ) { Text(nombre.take(1).uppercase(), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 20.sp) }
        Column {
            Text("Hola, $nombre", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text("¿Listo para armar algo hoy?", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun Titulo(texto: String, modifier: Modifier = Modifier) {
    Text(texto, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = modifier)
}

@Composable
private fun RowScope.ModoMini(icono: String, color: Color, titulo: String, descripcion: String, alTocar: () -> Unit) {
    Column(
        Modifier
            .weight(1f)
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White)
            .clickable(role = Role.Button, onClick = alTocar)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(color),
            contentAlignment = Alignment.Center
        ) { Text(icono, color = Color.White, fontWeight = FontWeight.Bold) }
        Text(titulo, fontWeight = FontWeight.Bold)
        Text(descripcion, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun RowScope.Dato(valor: String, etiqueta: String) {
    Column(
        Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(Color.White).padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(valor, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        Text(etiqueta, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
    }
}

@Composable
private fun Acceso(texto: String, alTocar: () -> Unit) {
    Box(
        Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.primaryContainer)
            .clickable(role = Role.Button, onClick = alTocar)
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) { Text(texto, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge) }
}

/** Barra inferior del Figma: Inicio, Ranking, Mis fotos y Perfil. */
@Composable
fun BarraInferior(actual: String, alNavegar: (String) -> Unit) {
    val pestanas = listOf(
        Triple(Rutas.INICIO, "⌂", "Inicio"),
        Triple(Rutas.RANKING, "★", "Ranking"),
        Triple(Rutas.MIS_FOTOS, "▣", "Mis fotos"),
        Triple(Rutas.PERFIL, "●", "Perfil")
    )
    NavigationBar(containerColor = Color.White) {
        pestanas.forEach { (ruta, icono, texto) ->
            NavigationBarItem(
                selected = ruta == actual,
                onClick = { if (ruta != actual) alNavegar(ruta) },
                icon = { Text(icono, fontSize = 18.sp) },
                label = { Text(texto) }
            )
        }
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 800, name = "03 · Inicio")
@Composable
private fun VistaPreviaInicio() {
    PuzzleTheme { ContenidoInicio(EstadoInicio(nombre = "Jugador", completadas = 24), {}, {}, {}) }
}

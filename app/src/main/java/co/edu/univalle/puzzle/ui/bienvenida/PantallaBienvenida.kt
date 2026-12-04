package co.edu.univalle.puzzle.ui.bienvenida

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import co.edu.univalle.puzzle.ui.acceso.BotonPrincipal
import co.edu.univalle.puzzle.ui.tema.PuzzleTheme

private val Naranja = Color(0xFFF2A93B)
private val Verde = Color(0xFF3CC29A)

/** 19 · Splash (T-21): nombre de la app, lema y «Cargando» mientras decide a dónde ir. */
@Composable
fun PantallaSplash(alTerminar: (DestinoInicial) -> Unit) {
    val vm: SplashViewModel = viewModel(factory = SplashViewModel.fabrica(LocalContext.current))
    val destino by vm.destino.collectAsStateWithLifecycle()
    LaunchedEffect(destino) { destino?.let(alTerminar) }
    ContenidoSplash()
}

@Composable
private fun ContenidoSplash() {
    Column(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.primary).systemBarsPadding().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            Modifier.size(96.dp).clip(RoundedCornerShape(28.dp)).background(Color.White),
            contentAlignment = Alignment.Center
        ) { MiniTablero(Modifier.size(64.dp)) }
        Spacer(Modifier.height(20.dp))
        Text("Puzzle", color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.Bold)
        Text("Desliza, piensa y arma la imagen", color = Color.White.copy(alpha = 0.9f), textAlign = TextAlign.Center)
        Spacer(Modifier.height(40.dp))
        CircularProgressIndicator(color = Color.White, strokeWidth = 3.dp, modifier = Modifier.size(28.dp))
        Text("Cargando", color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.labelMedium)
        Spacer(Modifier.height(24.dp))
        Text("v1.0", color = Color.White.copy(alpha = 0.7f), style = MaterialTheme.typography.labelSmall)
    }
}

/** 20 y 20b · Onboarding (T-21, RF-06). Se puede deslizar o usar los botones. */
@Composable
fun PantallaBienvenida(alTerminar: () -> Unit) {
    val vm: BienvenidaViewModel = viewModel(factory = BienvenidaViewModel.fabrica(LocalContext.current))
    val estado by vm.estado.collectAsStateWithLifecycle()
    LaunchedEffect(estado.terminada) { if (estado.terminada) alTerminar() }
    ContenidoBienvenida(estado, vm::siguiente, vm::saltar, vm::irA)
}

@Composable
private fun ContenidoBienvenida(
    estado: EstadoBienvenida,
    alSiguiente: () -> Unit,
    alSaltar: () -> Unit,
    alIrA: (Int) -> Unit
) {
    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .systemBarsPadding()
            .padding(24.dp)
            .pointerInput(estado.pagina) {
                var arrastre = 0f
                detectHorizontalDragGestures(
                    onDragEnd = {
                        if (arrastre < -80) alIrA(estado.pagina + 1) else if (arrastre > 80) alIrA(estado.pagina - 1)
                        arrastre = 0f
                    }
                ) { _, delta -> arrastre += delta }
            },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            TextButton(onClick = alSaltar) { Text("Saltar") }
        }
        AnimatedContent(targetState = estado.pagina, label = "bienvenida", modifier = Modifier.weight(1f)) { pagina ->
            Column(
                Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterVertically)
            ) {
                Box(
                    Modifier.fillMaxWidth().aspectRatio(1.2f).clip(RoundedCornerShape(28.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    if (pagina == 0) MiniTablero(Modifier.size(170.dp)) else IlustracionDuelo()
                }
                val p = BienvenidaViewModel.PAGINAS[pagina]
                Text(p.titulo, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                Text(p.texto, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
            }
        }
        IndicadorPagina(estado.pagina, BienvenidaViewModel.PAGINAS.size)
        Spacer(Modifier.height(20.dp))
        BotonPrincipal(estado.actual.boton, habilitado = true, alPulsar = alSiguiente)
    }
}

@Composable
private fun IndicadorPagina(actual: Int, total: Int) {
    Row(
        Modifier.semantics { contentDescription = "Pantalla ${actual + 1} de $total" },
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        repeat(total) { i ->
            Box(
                Modifier.height(8.dp).width(if (i == actual) 24.dp else 8.dp).clip(CircleShape)
                    .background(if (i == actual) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
            )
        }
    }
}

/** Tablero 3×3 de la ilustración: 5 piezas en su lugar, el hueco y las flechas de las piezas que se mueven. */
@Composable
private fun MiniTablero(modifier: Modifier) {
    val celdas = listOf("1", "2", "3", "4", "5↓", "6", "7→", "", "←8")
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        celdas.chunked(3).forEach { fila ->
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                fila.forEach { c ->
                    Box(
                        Modifier.weight(1f).fillMaxSize().clip(RoundedCornerShape(8.dp))
                            .background(if (c.isEmpty()) Color.Transparent else MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) { Text(c, color = Color.White, fontWeight = FontWeight.Bold) }
                }
            }
        }
    }
}

/** Tú 1.808 vs Laura 1.779, con el trofeo. */
@Composable
private fun IlustracionDuelo() {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Jugador("J", "Tú 1.808", MaterialTheme.colorScheme.primary)
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("🏆", fontSize = 28.sp)
            Text("VS", fontWeight = FontWeight.Bold, color = Naranja)
        }
        Jugador("L", "Laura 1.779", Verde)
    }
}

@Composable
private fun Jugador(inicial: String, texto: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(Modifier.size(64.dp).clip(CircleShape).background(color), contentAlignment = Alignment.Center) {
            Text(inicial, color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold)
        }
        Text(texto, fontWeight = FontWeight.SemiBold)
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 800, name = "19 · Splash")
@Composable
private fun VistaPreviaSplash() {
    PuzzleTheme { ContenidoSplash() }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 800, name = "20 · Onboarding 1")
@Composable
private fun VistaPreviaBienvenida() {
    PuzzleTheme { ContenidoBienvenida(EstadoBienvenida(), {}, {}, {}) }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 800, name = "20b · Onboarding 2")
@Composable
private fun VistaPreviaBienvenida2() {
    PuzzleTheme { ContenidoBienvenida(EstadoBienvenida(pagina = 1), {}, {}, {}) }
}

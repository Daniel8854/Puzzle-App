package co.edu.univalle.puzzle.ui.pantallas.duelo

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextOverflow
import co.edu.univalle.puzzle.ui.acceso.PiezasFlotantes
import co.edu.univalle.puzzle.ui.tema.latido
import co.edu.univalle.puzzle.ui.tema.ondas
import co.edu.univalle.puzzle.ui.tema.rebote
import co.edu.univalle.puzzle.ui.tema.toqueVivo
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import co.edu.univalle.puzzle.ui.tema.Iconos
import co.edu.univalle.puzzle.ui.tema.DialogoPuzzly
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import co.edu.univalle.puzzle.dominio.amigos.JugadorEncontrado
import co.edu.univalle.puzzle.dominio.duelo.Desafios
import co.edu.univalle.puzzle.dominio.duelo.EstadoDuelo
import co.edu.univalle.puzzle.ui.acceso.EncabezadoCompacto

/**
 * Pantalla 16 · VS · Sala de espera (T-36, RF-24). El retador espera la respuesta con la cuenta de
 * 2 minutos y puede cancelar. Si el desafío se rechaza, se cancela o vence, se ve «Desafío cancelado».
 * Cuando los dos están en la sala, la 16b cuenta 3-2-1 y abre el tablero (T-38, RF-26).
 */
@Composable
fun PantallaSalaDuelo(dueloId: String, alSalir: () -> Unit, alEmpezar: (dueloId: String) -> Unit = {}) {
    val context = LocalContext.current
    val vm: SalaDueloViewModel = viewModel(key = "sala-$dueloId", factory = SalaDueloViewModel.fabrica(dueloId, fuenteDuelos(context)))
    val e by vm.estado.collectAsStateWithLifecycle()
    val duelo = e.duelo

    val salir = {
        vm.cancelar()
        alSalir()
    }
    BackHandler(onBack = salir)

    // T-38 (RF-26): cuenta 3-2-1 y se habilita el tablero.
    e.empiezaEnMs?.let { empieza ->
        CuentaRegresiva(e.rival, duelo?.dificultad ?: 4, empieza, alTerminar = { alEmpezar(dueloId) })
        return
    }

    if (e.cancelado != null) {
        DialogoPuzzly(
            titulo = "Desafío cancelado",
            mensaje = e.cancelado!!,
            icono = Iconos.Reloj,
            textoConfirmar = "Volver a Mis duelos", alConfirmar = alSalir
        )
    }

    // La sala es una arena oscura en los dos temas, como la cuenta regresiva: los dos rivales frente a frente.
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF2B2740), Color(0xFF14102B))))) {
        PiezasFlotantes(Modifier.fillMaxSize(), opacidad = 0.14f)
        Column(
            Modifier.fillMaxSize().systemBarsPadding().verticalScroll(rememberScrollState()).padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            EncabezadoCompacto("Sala de espera", duelo?.let { "Duelo en vivo · ${Desafios.etiqueta(it.dificultad)}" }, "⚔️")
            if (duelo == null) {
                Box(Modifier.fillMaxWidth().padding(40.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = Color.White) }
                return@Column
            }
            val nombre = e.rival?.nombre?.substringBefore(' ')?.ifBlank { null } ?: "tu rival"
            val esperando = duelo.estado == EstadoDuelo.ESPERANDO
            val yo = miJugador()

            // Frente a frente: tú a la izquierda, el rival a la derecha; mientras no acepta, lo buscan unas ondas.
            Row(
                Modifier.fillMaxWidth().padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                Rival(yo, "Tú", "Listo ✓", VerdeSobreOscuro, buscando = false, retraso = 0)
                Text("VS", Modifier.latido(1.15f, 700), color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Black)
                Rival(
                    e.rival, e.rival?.nombre?.substringBefore(' ') ?: "Rival",
                    if (esperando) "Esperando…" else "Listo ✓",
                    if (esperando) NaranjaSobreOscuro else VerdeSobreOscuro,
                    buscando = esperando, retraso = 200
                )
            }

            if (esperando && e.soyRetador) {
                CuentaDelDesafio(nombre, e.restanteMs)
            } else {
                Text(
                    "Preparando la partida…",
                    Modifier.latido(1.04f, 800), textAlign = TextAlign.Center, color = Color.White, fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium
                )
            }
            BotonSecundarioOscuro(if (e.soyRetador) "Cancelar desafío" else "Salir de la sala", salir)
        }
    }
}

/** Un jugador de la sala: avatar grande (con ondas si todavía se le espera), nombre y estado. */
@Composable
private fun Rival(jugador: JugadorEncontrado?, nombre: String, estado: String, colorEstado: Color, buscando: Boolean, retraso: Int) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(
            Modifier.padding(14.dp).size(84.dp).then(if (buscando) Modifier.ondas(Color.White) else Modifier),
            contentAlignment = Alignment.Center
        ) {
            Box(Modifier.rebote(retraso, clave = jugador?.uid ?: buscando)) {
                if (buscando && jugador == null) AvatarDuelo(null, 84.dp) else AvatarDuelo(jugador, 84.dp)
            }
        }
        Text(nombre, color = Color.White, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 120.dp))
        Text(estado, color = colorEstado, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
    }
}

/** Anillo que se vacía con el tiempo que le queda al rival para aceptar (2 minutos). */
@Composable
private fun CuentaDelDesafio(nombre: String, restanteMs: Long) {
    val progreso by animateFloatAsState((restanteMs / 120_000f).coerceIn(0f, 1f), tween(900), label = "anillo")
    val apurado = restanteMs < 20_000
    val color by animateColorAsState(if (apurado) RojoSobreOscuro else NaranjaSobreOscuro, tween(400), label = "colorAnillo")
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.size(150.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val trazo = Stroke(10.dp.toPx(), cap = StrokeCap.Round)
                val margen = 6.dp.toPx()
                val lado = Size(size.width - margen * 2, size.height - margen * 2)
                drawArc(Color.White.copy(alpha = 0.15f), 0f, 360f, false, Offset(margen, margen), lado, style = trazo)
                drawArc(color, -90f, 360f * progreso, false, Offset(margen, margen), lado, style = trazo)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(Desafios.formatoRestante(restanteMs), color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.ExtraBold)
                Text("para aceptar", color = Color.White.copy(alpha = 0.8f), style = MaterialTheme.typography.labelSmall)
            }
        }
        Text("Esperando a que $nombre acepte", color = Color.White, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        Text(
            "Si no responde a tiempo, el desafío se cancela solo.",
            color = Color.White.copy(alpha = 0.8f), style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun BotonSecundarioOscuro(texto: String, alPulsar: () -> Unit) {
    Text(
        texto,
        Modifier.fillMaxWidth().toqueVivo(alPulsar).clip(RoundedCornerShape(16.dp))
            .border(1.5.dp, Color.White.copy(alpha = 0.85f), RoundedCornerShape(16.dp)).padding(vertical = 15.dp),
        color = Color.White, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center
    )
}

/** 16b · VS · Cuenta regresiva. */
@Composable
private fun CuentaRegresiva(rival: JugadorEncontrado?, dificultad: Int, empiezaEnMs: Long, alTerminar: () -> Unit) {
    var segundos by remember { mutableIntStateOf(3) }
    LaunchedEffect(empiezaEnMs) {
        while (true) {
            val falta = empiezaEnMs - System.currentTimeMillis()
            if (falta <= 0) break
            segundos = ((falta + 999) / 1000).toInt()
            delay(minOf(falta, 100))
        }
        alTerminar()
    }
    BackHandler {}
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF2B2740), Color(0xFF14102B))))) {
    PiezasFlotantes(Modifier.fillMaxSize(), opacidad = 0.14f)
    Column(
        Modifier.fillMaxSize().systemBarsPadding().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterVertically)
    ) {
        Text("DUELO EN VIVO · ${dificultad}×$dificultad", color = Color.White.copy(alpha = 0.8f), fontWeight = FontWeight.Bold)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.rebote(0)) { AvatarDuelo(miJugador(), 72.dp) }
                Text("Tú", color = Color.White, fontWeight = FontWeight.Bold)
                Text("Listo ✓", color = VerdeSobreOscuro, style = MaterialTheme.typography.labelSmall)
            }
            Text("VS", Modifier.latido(1.15f, 700), color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Black)
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.rebote(200)) { AvatarDuelo(rival, 72.dp) }
                Text(rival?.nombre?.substringBefore(' ') ?: "Rival", color = Color.White, fontWeight = FontWeight.Bold)
                Text("Listo ✓", color = VerdeSobreOscuro, style = MaterialTheme.typography.labelSmall)
            }
        }
        // Cada número entra grande y se asienta; detrás, ondas como un latido.
        Box(Modifier.size(150.dp).ondas(NaranjaSobreOscuro), contentAlignment = Alignment.Center) {
            Text("$segundos", Modifier.rebote(clave = segundos), color = Color.White, fontSize = 104.sp, fontWeight = FontWeight.Black)
        }
        Text("¡Prepárate!", color = Color.White, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text("Los dos reciben la misma imagen y el mismo tablero.", color = Color.White.copy(alpha = 0.8f), textAlign = TextAlign.Center)
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color.White.copy(alpha = 0.1f)).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text("Reglas rápidas", color = Color.White, fontWeight = FontWeight.Bold)
            Text("• Desliza piezas solo hacia el espacio vacío", color = Color.White)
            Text("• Más rápido y menos movimientos = más puntos", color = Color.White)
            Text("• Sin pausa: el reloj corre para los dos", color = Color.White)
        }
    }
    }
}

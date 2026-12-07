package co.edu.univalle.puzzle.ui.pantallas.duelo

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import co.edu.univalle.puzzle.motor.FinPartida
import co.edu.univalle.puzzle.motor.Pistas
import co.edu.univalle.puzzle.motor.Puntaje
import co.edu.univalle.puzzle.ui.acceso.BotonPrincipal
import co.edu.univalle.puzzle.ui.juego.PartidaViewModel
import co.edu.univalle.puzzle.ui.juego.TableroPuzzle
import co.edu.univalle.puzzle.ui.juego.formatoPuntos
import co.edu.univalle.puzzle.ui.juego.formatoReloj
import co.edu.univalle.puzzle.ui.pantallas.partida.Herramienta

/**
 * Partida del duelo (T-38, RF-25): el mismo tablero para los dos, con el límite de la dificultad,
 * pistas (máximo 2) y sin pausa ni reinicio; para salir está «Abandonar duelo» (08d). Al terminar
 * se ve la 27 · Esperando al rival hasta que llega el final. El marcador en vivo del rival (08) y
 * la pantalla 09 · Resultado con el desglose son tarjetas del siguiente sprint.
 */
@Composable
fun PantallaPartidaDuelo(dueloId: String, alSalir: () -> Unit) {
    val context = LocalContext.current
    val vm: PartidaDueloViewModel = viewModel(
        key = "partida-duelo-$dueloId", factory = PartidaDueloViewModel.fabrica(dueloId, context, fuenteDuelos(context))
    )
    val e by vm.estado.collectAsStateWithLifecycle()
    var confirmarAbandono by remember { mutableStateOf(false) }
    val nombreRival = e.rival?.nombre?.substringBefore(' ')?.ifBlank { null } ?: "Tu rival"

    BackHandler {
        if (e.fase == FaseDuelo.JUGANDO) confirmarAbandono = true else alSalir()
    }

    if (confirmarAbandono) {
        AlertDialog(
            onDismissRequest = { confirmarAbandono = false },
            title = { Text("¿Abandonar el duelo?") },
            text = { Text("$nombreRival ganará por abandono") },
            confirmButton = {
                TextButton(onClick = {
                    confirmarAbandono = false
                    vm.abandonar()
                }) { Text("Abandonar duelo", color = RojoDuelo) }
            },
            dismissButton = { TextButton(onClick = { confirmarAbandono = false }) { Text("Seguir jugando") } }
        )
    }

    val duelo = e.duelo
    val mezclado = e.mezclado
    if (e.fase == FaseDuelo.CARGANDO || duelo == null || mezclado == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
    }
    when (e.fase) {
        FaseDuelo.TERMINADO -> Final(vm, e, nombreRival, alSalir)
        FaseDuelo.ENVIANDO, FaseDuelo.ESPERANDO_RIVAL -> EsperandoRival(vm, e, nombreRival)
        else -> {
            val partida: PartidaViewModel = viewModel(
                key = "tablero-duelo-$dueloId",
                factory = PartidaViewModel.fabrica(mezclado.tablero, e.limiteMs, alTerminar = vm::terminar, mezclado = mezclado)
            )
            Tablero(partida, e, duelo.dificultad, alAbandonar = { confirmarAbandono = true })
        }
    }
}

@Composable
private fun Tablero(vm: PartidaViewModel, e: EstadoPartidaDuelo, dificultad: Int, alAbandonar: () -> Unit) {
    val estado by vm.estado.collectAsStateWithLifecycle()
    val p = estado.partida
    val porPista = Puntaje.coeficientes(dificultad).porPista
    Column(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).systemBarsPadding()
            .verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Color(0xFF2B2740)).padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("DUELO EN VIVO · ${dificultad}×$dificultad · QUEDAN", color = Color.White.copy(alpha = 0.8f), style = MaterialTheme.typography.labelSmall)
            Text(
                formatoReloj(estado.segundosVisibles),
                color = if (estado.segundosVisibles <= 10) RojoDuelo else Color.White,
                style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold
            )
            Text("Tú vs ${e.rival?.nombre ?: "rival"}", color = Color.White)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Dato("${p.movimientos}", "Movimientos")
            Dato("${p.piezasEnSuLugar}/${p.totalPiezas}", "Piezas OK")
        }
        Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Color.White).padding(8.dp)) {
            TableroPuzzle(
                tablero = p.tablero,
                alMover = vm::mover,
                imagen = e.imagen,
                bloqueado = p.terminada,
                pista = estado.pista,
                modifier = Modifier.fillMaxWidth()
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Herramienta(
                "?", "Pista", "${Pistas.MAXIMO - p.pistas} · −$porPista pts",
                habilitada = p.puedePedirPista && estado.pista == null,
                colorIcono = NaranjaDuelo.copy(alpha = 0.25f),
                alTocar = vm::pedirPista
            )
            Herramienta("⚑", "Abandonar duelo", "Gana tu rival", habilitada = !p.terminada, alTocar = alAbandonar)
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.Dato(valor: String, etiqueta: String) {
    Column(
        Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(Color.White).padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(valor, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text(etiqueta, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** 27 · VS · Esperando al rival. */
@Composable
private fun EsperandoRival(vm: PartidaDueloViewModel, e: EstadoPartidaDuelo, nombreRival: String) {
    val mio = e.miResultado
    Column(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).systemBarsPadding().padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Esperando al rival", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text("Duelo en vivo · ${Desafios.etiqueta(e.duelo?.dificultad ?: 4)}", color = MaterialTheme.colorScheme.onSurfaceVariant)
        FilaJugador(
            null, "Tú",
            if (mio?.fin == FinPartida.COMPLETADA) "Completado · ${formatoPuntos(e.misPuntos)} pts" else "Sin completar · 0 pts",
            "Terminado", VerdeDuelo
        )
        FilaJugador(e.rival, e.rival?.nombre ?: "Rival", "Jugando…", "Jugando", NaranjaDuelo)
        TarjetaDuelo {
            Text("$nombreRival aún puede superarte", fontWeight = FontWeight.Bold)
            Text(
                "Quedan ${formatoReloj(e.restanteRivalMs / 1000)}. El resultado aparece cuando $nombreRival termine o venza el límite.",
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (e.error != null) {
            Text(e.error, color = RojoDuelo)
            BotonPrincipal("Reintentar", habilitado = true, alPulsar = vm::reintentar)
        } else if (e.fase == FaseDuelo.ENVIANDO) {
            Text("Enviando tu resultado…", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** Final del duelo: ganador, empate o cancelado, y los trofeos (SRS 3.2.4). */
@Composable
private fun Final(vm: PartidaDueloViewModel, e: EstadoPartidaDuelo, nombreRival: String, alSalir: () -> Unit) {
    val cancelado = e.duelo?.estado == EstadoDuelo.CANCELADO
    val gane = vm.soyGanador()
    val (titulo, color) = when {
        cancelado -> "Duelo cancelado" to MaterialTheme.colorScheme.onSurfaceVariant
        gane == true -> "¡Ganaste!" to VerdeDuelo
        gane == false -> "Ganó $nombreRival" to RojoDuelo
        else -> "Empate" to NaranjaDuelo
    }
    Column(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).systemBarsPadding().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically)
    ) {
        Text(titulo, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = color)
        if (!cancelado) {
            Text("+${vm.trofeos()} trofeos", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            e.miResultado?.let {
                Text(
                    "Tu partida: ${formatoPuntos(e.misPuntos)} pts · ${formatoReloj(it.tiempoMs / 1000)} · ${it.movimientos} movimientos",
                    textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            Text("Sin ganador ni trofeos.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        BotonPrincipal("Volver a Mis duelos", habilitado = true, alPulsar = alSalir)
    }
}

@Composable
private fun FilaJugador(jugador: JugadorEncontrado?, nombre: String, detalle: String, estado: String, color: Color) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color.White).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        AvatarDuelo(jugador ?: JugadorEncontrado("", nombre, 0), 40.dp)
        Column(Modifier.weight(1f)) {
            Text(nombre, fontWeight = FontWeight.SemiBold)
            Text(detalle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text(estado, color = color, fontWeight = FontWeight.Bold)
    }
}

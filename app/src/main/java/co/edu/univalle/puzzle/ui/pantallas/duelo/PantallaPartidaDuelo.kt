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
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import co.edu.univalle.puzzle.dominio.duelo.ActividadRival
import co.edu.univalle.puzzle.dominio.duelo.AvanceDuelo
import co.edu.univalle.puzzle.dominio.duelo.Conexion
import co.edu.univalle.puzzle.dominio.duelo.TipoAviso
import co.edu.univalle.puzzle.dominio.duelo.EstadoValidacion
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.height
import androidx.compose.material3.OutlinedButton
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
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
 * se ve la 27 · Esperando al rival hasta que llega el final.
 * T-39 (RF-27): la pantalla 08 muestra en vivo el avance y los puntos estimados del rival.
 */
@Composable
fun PantallaPartidaDuelo(dueloId: String, alSalir: () -> Unit) {
    val context = LocalContext.current
    val vm: PartidaDueloViewModel = viewModel(
        key = "partida-duelo-$dueloId", factory = PartidaDueloViewModel.fabrica(dueloId, context, fuenteDuelos(context))
    )
    val e by vm.estado.collectAsStateWithLifecycle()
    var confirmarAbandono by remember { mutableStateOf(false) }
    // T-40: en segundo plano no se envía la señal de vida (cuenta como perder la conexión).
    val ciclo = LocalLifecycleOwner.current.lifecycle
    val estadoCiclo by ciclo.currentStateFlow.collectAsState()
    LaunchedEffect(estadoCiclo) { vm.enPrimerPlano(estadoCiclo.isAtLeast(Lifecycle.State.STARTED)) }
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
            Tablero(partida, vm, e, duelo.dificultad, nombreRival, alAbandonar = { confirmarAbandono = true })
        }
    }
}

/** 08 · VS · Partida en vivo (T-39). */
@Composable
private fun Tablero(
    vm: PartidaViewModel,
    duelo: PartidaDueloViewModel,
    e: EstadoPartidaDuelo,
    dificultad: Int,
    nombreRival: String,
    alAbandonar: () -> Unit
) {
    val estado by vm.estado.collectAsStateWithLifecycle()
    val p = estado.partida
    // Cada movimiento o pista se publica para el rival (RF-27).
    LaunchedEffect(p.movimientos, p.pistas) { duelo.avanzar(p.piezasEnSuLugar, p.totalPiezas, p.movimientos, p.pistas) }
    val c = Puntaje.coeficientes(dificultad)
    val jugadoS = (e.limiteMs / 1000 - estado.segundosVisibles).coerceAtLeast(0)
    Column(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).systemBarsPadding()
            .verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        MarcadorVs(
            dificultad = dificultad,
            segundos = estado.segundosVisibles,
            mio = AvanceDuelo(p.piezasEnSuLugar, p.totalPiezas, p.movimientos, jugadoS * 1000, p.pistas),
            rival = e.avanceRival ?: AvanceDuelo.inicial(dificultad),
            jugadorRival = e.rival,
            nombreRival = nombreRival,
            conexionPropia = e.senalPropia.conexion,
            conexionRival = e.senalRival.conexion,
            alCerrar = alAbandonar
        )
        // T-74: 08 · avance del rival, 08b · rival sin conexión con «Esperando rival» y 15 s, 08c · sin conexión.
        val aviso = ActividadRival.aviso(nombreRival, e.avanceRival, e.senalRival, e.senalPropia, e.ahoraMs - e.rivalVistoEnMs)
        val colorAviso = when (aviso.tipo) {
            TipoAviso.RIVAL_JUGANDO -> VerdeDuelo
            TipoAviso.RIVAL_SIN_SENAL -> NaranjaDuelo
            TipoAviso.SIN_CONEXION -> RojoDuelo
        }
        TarjetaDuelo {
            Text("Actividad del rival", fontWeight = FontWeight.Bold)
            Row(
                Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(Modifier.size(10.dp).clip(CircleShape).background(colorAviso))
                Text(aviso.texto, modifier = Modifier.weight(1f), fontWeight = if (aviso.tipo == TipoAviso.RIVAL_JUGANDO) FontWeight.Normal else FontWeight.SemiBold)
                aviso.detalle?.let {
                    Text(
                        it,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (aviso.tipo == TipoAviso.RIVAL_JUGANDO) MaterialTheme.colorScheme.onSurfaceVariant else colorAviso,
                        fontWeight = if (aviso.tipo == TipoAviso.RIVAL_SIN_SENAL) FontWeight.Bold else FontWeight.Normal
                    )
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Dato("${p.movimientos}", "Movimientos")
            Dato("${p.piezasEnSuLugar}/${p.totalPiezas}", "Piezas OK")
            Dato(formatoReloj(jugadoS), "Tiempo jugado")
        }
        Text(
            "Fórmula de puntos: ${formatoPuntos(c.base)} − ${formatoDecimal(c.porSegundo)} por segundo − " +
                "${formatoDecimal(c.porMovimiento)} por movimiento − ${c.porPista} por pista",
            style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant
        )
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
                "?", "Pista", "${Pistas.MAXIMO - p.pistas} · −${c.porPista} pts",
                habilitada = p.puedePedirPista && estado.pista == null,
                colorIcono = NaranjaDuelo.copy(alpha = 0.25f),
                alTocar = vm::pedirPista
            )
        }
        // T-74 (RF-29): «Abandonar duelo» pide confirmación (08d) y el rival gana de inmediato.
        OutlinedButton(
            onClick = alAbandonar,
            enabled = !p.terminada,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, RojoDuelo),
            modifier = Modifier.fillMaxWidth().height(52.dp)
        ) { Text("Abandonar duelo", color = RojoDuelo, fontWeight = FontWeight.SemiBold) }
    }
}

/** Marcador VS de la pantalla 08: tiempo que queda y el avance de cada jugador. */
@Composable
private fun MarcadorVs(
    dificultad: Int,
    segundos: Long,
    mio: AvanceDuelo,
    rival: AvanceDuelo,
    jugadorRival: JugadorEncontrado?,
    nombreRival: String,
    conexionPropia: Conexion,
    conexionRival: Conexion,
    alCerrar: () -> Unit
) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Color(0xFF2B2740)).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = alCerrar) { Text("×", color = Color.White, style = MaterialTheme.typography.titleLarge) }
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("DUELO EN VIVO · ${dificultad}×$dificultad · QUEDAN", color = Color.White.copy(alpha = 0.8f), style = MaterialTheme.typography.labelSmall)
                Text(
                    formatoReloj(segundos),
                    color = if (segundos <= 10) RojoDuelo else Color.White,
                    style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold
                )
            }
            Box(Modifier.size(48.dp))
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            JugadorEnVivo(null, "Tú", mio, null, conexionPropia, Modifier.weight(1f))
            Box(Modifier.size(36.dp).clip(CircleShape).background(NaranjaDuelo), contentAlignment = Alignment.Center) {
                Text("VS", color = Color.White, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
            }
            JugadorEnVivo(jugadorRival, nombreRival, rival, rival.puntosEstimados(dificultad), conexionRival, Modifier.weight(1f))
        }
    }
}

/** Un jugador del marcador: avatar, piezas, barra y, para el rival, los puntos estimados (RF-27). */
@Composable
private fun JugadorEnVivo(
    jugador: JugadorEncontrado?,
    nombre: String,
    avance: AvanceDuelo,
    estimados: Int?,
    conexion: Conexion,
    modifier: Modifier
) {
    Column(
        modifier.clip(RoundedCornerShape(14.dp)).background(Color.White.copy(alpha = 0.08f)).padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AvatarDuelo(jugador ?: JugadorEncontrado("", nombre, 0), 32.dp)
            Text(nombre, color = Color.White, fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
        Text("${avance.piezas}/${avance.total} piezas", color = Color.White, style = MaterialTheme.typography.bodySmall)
        LinearProgressIndicator(
            progress = { avance.progreso },
            modifier = Modifier.fillMaxWidth(),
            color = if (jugador == null) MaterialTheme.colorScheme.primary else VerdeDuelo,
            trackColor = Color.White.copy(alpha = 0.2f)
        )
        if (estimados != null) {
            Text("≈ ${formatoPuntos(estimados)} pts", color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.labelSmall)
        }
        // T-40: «Conectado» o «Sin conexión» según la señal de vida.
        val conectado = conexion == Conexion.CONECTADO
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Box(Modifier.size(8.dp).clip(CircleShape).background(if (conectado) VerdeDuelo else RojoDuelo))
            Text(
                if (conectado) "Conectado" else "Sin conexión",
                color = if (conectado) VerdeDuelo else RojoDuelo, style = MaterialTheme.typography.labelSmall
            )
        }
    }
}

/** 1.5 → «1,5» y 1.0 → «1». */
private fun formatoDecimal(n: Double): String =
    if (n % 1.0 == 0.0) n.toInt().toString() else n.toString().replace('.', ',')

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
            // T-41: el envío se reintenta solo si falla la conexión.
            Text(
                if (e.intentoEnvio <= 1) "Enviando tu resultado…" else "Sin conexión · reintentando (${e.intentoEnvio} de 5)…",
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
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
        e.validacion == EstadoValidacion.VALIDANDO -> "Validando resultado…" to MaterialTheme.colorScheme.onSurfaceVariant
        e.validacion == EstadoValidacion.SIN_CONFIRMAR -> "Resultado sin confirmar" to NaranjaDuelo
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
        EstadoResultado(e.validacion)
        BotonPrincipal("Volver a Mis duelos", habilitado = true, alPulsar = alSalir)
    }
}

/** Estado del resultado (T-41): 09e validando, 09 confirmado por los dos teléfonos o 09c sin confirmar. */
@Composable
private fun EstadoResultado(validacion: EstadoValidacion) {
    val (etiqueta, texto, color) = when (validacion) {
        EstadoValidacion.VALIDANDO -> Triple("Validando", "Comprobando los movimientos de ambos", NaranjaDuelo)
        EstadoValidacion.CONFIRMADO -> Triple("✓ Confirmado", "Validado por ambos teléfonos", VerdeDuelo)
        EstadoValidacion.SIN_CONFIRMAR -> Triple("Sin confirmar", "Falta la validación del rival", RojoDuelo)
        EstadoValidacion.NO_APLICA -> return
    }
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(color.copy(alpha = 0.12f)).padding(14.dp)
            .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (validacion == EstadoValidacion.VALIDANDO) {
            CircularProgressIndicator(Modifier.size(18.dp), color = color, strokeWidth = 2.dp)
        }
        Text(etiqueta, color = color, fontWeight = FontWeight.Bold)
        Text(texto, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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

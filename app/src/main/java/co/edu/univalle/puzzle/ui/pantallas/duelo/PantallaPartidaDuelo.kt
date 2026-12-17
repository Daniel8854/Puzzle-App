package co.edu.univalle.puzzle.ui.pantallas.duelo

import androidx.compose.ui.unit.sp
import co.edu.univalle.puzzle.ui.tema.EmojiSobrio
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import co.edu.univalle.puzzle.dominio.duelo.CeldaDesglose
import co.edu.univalle.puzzle.dominio.duelo.DesgloseDuelo
import co.edu.univalle.puzzle.dominio.duelo.FilaDesglose
import co.edu.univalle.puzzle.dominio.duelo.ResultadoSubido
import co.edu.univalle.puzzle.dominio.duelo.TituloResultado
import co.edu.univalle.puzzle.ui.pantallas.perfil.AnuncioLogro
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.height
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedButton
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import co.edu.univalle.puzzle.ui.tema.Iconos
import co.edu.univalle.puzzle.ui.tema.PuzzleTheme
import co.edu.univalle.puzzle.ui.tema.DialogoPuzzly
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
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
import co.edu.univalle.puzzle.ui.juego.rememberEfectos
import co.edu.univalle.puzzle.ui.juego.formatoPuntos
import co.edu.univalle.puzzle.ui.juego.formatoReloj
import co.edu.univalle.puzzle.ui.pantallas.partida.Herramienta

/**
 * Partida del duelo (T-38, RF-25): el mismo tablero para los dos, con el límite de la dificultad,
 * pistas (3, 5 u 8 según el tamaño) y sin pausa ni reinicio; para salir está «Abandonar duelo» (08d). Al terminar
 * se ve la 27 · Esperando al rival hasta que llega el final.
 * T-39 (RF-27): la pantalla 08 muestra en vivo el avance y los puntos estimados del rival.
 */
@Composable
fun PantallaPartidaDuelo(
    dueloId: String,
    alSalir: () -> Unit,
    alInicio: () -> Unit = alSalir,
    alRevancha: (String) -> Unit = {}
) {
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
        DialogoPuzzly(
            titulo = "¿Abandonar el duelo?",
            mensaje = "$nombreRival ganará por abandono",
            icono = Iconos.Bandera, peligro = true,
            textoConfirmar = "Abandonar duelo",
            alConfirmar = {
                confirmarAbandono = false
                vm.abandonar()
            },
            textoCancelar = "Seguir jugando", alCancelar = { confirmarAbandono = false }
        )
    }

    val duelo = e.duelo
    val mezclado = e.mezclado
    if (e.fase == FaseDuelo.CARGANDO || duelo == null || mezclado == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
    }
    when (e.fase) {
        FaseDuelo.TERMINADO -> Final(vm, e, nombreRival, alInicio, alRevancha)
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
    val efectos = rememberEfectos()
    var movimientosAntes by remember { mutableStateOf(p.movimientos) }
    var verOriginal by remember { mutableStateOf(false) }
    LaunchedEffect(p.movimientos) {
        if (p.movimientos > movimientosAntes) efectos.mover()
        movimientosAntes = p.movimientos
    }
    // Cada movimiento o pista se publica para el rival (RF-27).
    LaunchedEffect(p.movimientos, p.pistas) { duelo.avanzar(p.piezasEnSuLugar, p.totalPiezas, p.movimientos, p.pistas) }
    val c = Puntaje.coeficientes(dificultad)
    val jugadoS = (e.limiteMs / 1000 - estado.segundosVisibles).coerceAtLeast(0)
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).systemBarsPadding()) {
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(20.dp),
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
            Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(MaterialTheme.colorScheme.surface).padding(8.dp)) {
                val original = e.imagen
                if (verOriginal && original != null) {
                    // RF-16 también en el duelo: mientras se mantiene presionada la vista previa se ve la imagen completa.
                    // El reloj del duelo sigue corriendo, así que mirar tiene su costo para los dos por igual.
                    androidx.compose.foundation.Image(
                        original, "Imagen original", contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                        modifier = Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(16.dp))
                    )
                } else TableroPuzzle(
                    tablero = p.tablero,
                    alMover = { posicion ->
                        val antes = vm.partidaActual().movimientos
                        vm.mover(posicion)
                        val ahora = vm.partidaActual()
                        if (ahora.movimientos == antes && !ahora.enPausa && !ahora.terminada) efectos.error()
                    },
                    imagen = e.imagen,
                    bloqueado = p.terminada,
                    pista = estado.pista,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            e.imagen?.let { imagen ->
                co.edu.univalle.puzzle.ui.pantallas.partida.VistaPrevia(imagen, alPresionar = { verOriginal = it })
            }
            // T-74 (RF-29): «Abandonar duelo» pide confirmación (08d) y el rival gana de inmediato.
            OutlinedButton(
                onClick = alAbandonar,
                enabled = !p.terminada,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, RojoDuelo),
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) { Text("Abandonar duelo", color = rojoTexto(), fontWeight = FontWeight.SemiBold) }
        }
        // La pista queda fija abajo: se ve sin desplazar la pantalla.
        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp)) {
            Herramienta(
                "?", "Pista", "${Pistas.maximo(p.tablero.tamano) - p.pistas} · −${c.porPista} pts",
                habilitada = p.puedePedirPista && estado.pista == null,
                colorIcono = NaranjaDuelo.copy(alpha = 0.25f),
                alTocar = vm::pedirPista
            )
        }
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
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(androidx.compose.ui.graphics.Brush.linearGradient(listOf(co.edu.univalle.puzzle.ui.tema.Morado, co.edu.univalle.puzzle.ui.tema.Rosa))).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = alCerrar, modifier = Modifier.size(48.dp)) {
                androidx.compose.material3.Icon(co.edu.univalle.puzzle.ui.tema.Iconos.Cerrar, contentDescription = "Cerrar", tint = Color.White)
            }
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("DUELO EN VIVO · ${dificultad}×$dificultad · QUEDAN", color = Color.White.copy(alpha = 0.8f), style = MaterialTheme.typography.labelSmall)
                Text(
                    formatoReloj(segundos),
                    color = if (segundos <= 10) Color(0xFFFFE08A) else Color.White,
                    style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold
                )
            }
            Box(Modifier.size(48.dp))
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            JugadorEnVivo(miJugador(), "Tú", mio, null, conexionPropia, Modifier.weight(1f), esMio = true)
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
    modifier: Modifier,
    esMio: Boolean = false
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
            color = if (esMio) MaterialTheme.colorScheme.primary else VerdeDuelo,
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
        Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.surface).padding(vertical = 12.dp),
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
            miJugador(), "Tú",
            if (mio?.fin == FinPartida.COMPLETADA) "Completado · ${formatoPuntos(e.misPuntos)} pts" else "Sin completar · 0 pts",
            "Terminado", verdeTexto()
        )
        FilaJugador(e.rival, e.rival?.nombre ?: "Rival", "Jugando…", "Jugando", naranjaTexto())
        TarjetaDuelo {
            Text("$nombreRival aún puede superarte", fontWeight = FontWeight.Bold)
            Text(
                "Quedan ${formatoReloj(e.restanteRivalMs / 1000)}. El resultado aparece cuando $nombreRival termine o venza el límite.",
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (e.error != null) {
            Text(e.error, color = rojoTexto())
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

/**
 * 09 · VS · Resultado (T-42, RF-30): cabecera con el desenlace, los dos jugadores con sus puntos,
 * la tabla «Así se calcularon los puntos», el estado de la validación (T-41: 09, 09c, 09e) o del
 * abandono (09d), los trofeos y los botones «↻ Pedir revancha» e «Inicio».
 */
@Composable
private fun Final(
    vm: PartidaDueloViewModel,
    e: EstadoPartidaDuelo,
    nombreRival: String,
    alInicio: () -> Unit,
    alRevancha: (String) -> Unit
) {
    val d = e.duelo ?: return
    val yo = vm.miUid()
    val cancelado = d.estado == EstadoDuelo.CANCELADO
    val gane = vm.soyGanador()
    LaunchedEffect(e.revanchaId) { e.revanchaId?.let(alRevancha) }
    val mio = e.mio(yo)
    val delRival = e.delRival(yo)
    val colorCabecera = when {
        cancelado || e.validacion == EstadoValidacion.VALIDANDO -> co.edu.univalle.puzzle.ui.tema.TextoSecundario
        e.validacion == EstadoValidacion.SIN_CONFIRMAR -> NaranjaTexto
        gane == true -> VerdeTexto
        gane == false -> RojoTexto
        else -> NaranjaTexto
    }
    Column(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).systemBarsPadding()
            .verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Cabecera · Resultado VS
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(colorCabecera).padding(vertical = 22.dp, horizontal = 16.dp)
                .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(Modifier.size(56.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.22f)), contentAlignment = Alignment.Center) {
                EmojiSobrio("🏆", 28.sp)
            }
            Text(
                TituloResultado.para(d, yo, e.validacion, nombreRival),
                style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = Color.White, textAlign = TextAlign.Center
            )
            if (e.validacion != EstadoValidacion.VALIDANDO) {
                TituloResultado.explicacion(d, yo, mio, delRival, nombreRival)?.let {
                    Text(it, color = Color.White, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
                }
            }
            Text(
                listOfNotNull(e.tituloImagen, Desafios.etiqueta(d.dificultad), "En vivo").joinToString(" · "),
                color = Color.White.copy(alpha = 0.9f), style = MaterialTheme.typography.bodyMedium
            )
        }
        // Jugadores
        val validando = e.validacion == EstadoValidacion.VALIDANDO
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TarjetaResultado(
                miJugador(), "Tú", if (gane == true) "Ganador" else "Tú",
                if (validando) DesgloseDuelo.SIN_DATO else DesgloseDuelo.total(mio), gane == true, Modifier.weight(1f)
            )
            Box(Modifier.size(36.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant), contentAlignment = Alignment.Center) {
                Text("VS", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
            }
            TarjetaResultado(
                e.rival, nombreRival, if (gane == false) "Ganador" else "Rival",
                if (validando) DesgloseDuelo.SIN_DATO else DesgloseDuelo.total(delRival), gane == false, Modifier.weight(1f)
            )
        }
        // Tabla · Desglose de puntos
        // Aparece cuando termina la validación, igual que los puntos de las tarjetas.
        if (!cancelado && !validando) {
            Text("Así se calcularon los puntos", fontWeight = FontWeight.Bold)
            TablaDesglose(DesgloseDuelo.filas(d.dificultad, mio, delRival), nombreRival, gane)
            if (mio?.completada != true || delRival?.completada != true) {
                Text(
                    "Solo suma puntos quien termina el puzzle.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        // Estado · validación (T-41) o abandono (09d)
        val abandono = TituloResultado.abandono(d, yo, nombreRival)
        if (abandono != null) {
            EstadoResultado("Abandono", abandono, rojoTexto(), cargando = false)
        } else {
            EstadoResultado(e.validacion)
        }
        // T-59 (RF-46): logros desbloqueados con el duelo.
        e.logrosNuevos.forEach { AnuncioLogro(it) }
        if (!cancelado && !validando && vm.trofeos() > 0) {
            Text(
                "+${vm.trofeos()} trofeos de temporada",
                Modifier.fillMaxWidth(), textAlign = TextAlign.Center, fontWeight = FontWeight.Bold
            )
        }
        e.error?.let { Text(it, color = rojoTexto()) }
        // La revancha es para amigos (RF-31); contra un rival al azar se busca otro (T-44).
        if (!d.alAzar) {
            BotonPrincipal(
                if (e.pidiendoRevancha) "Enviando desafío…" else "↻ Pedir revancha",
                habilitado = !e.pidiendoRevancha && e.validacion != EstadoValidacion.VALIDANDO,
                alPulsar = vm::pedirRevancha
            )
        }
        OutlinedButton(
            onClick = alInicio,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().height(52.dp)
        ) { Text("Inicio", fontWeight = FontWeight.SemiBold) }
    }
}

@Composable
private fun TarjetaResultado(
    jugador: JugadorEncontrado?,
    nombre: String,
    rol: String,
    puntos: String,
    ganador: Boolean,
    modifier: Modifier
) {
    Column(
        modifier.clip(RoundedCornerShape(18.dp)).background(if (ganador) VerdeDuelo.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surface).padding(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        AvatarDuelo(jugador ?: JugadorEncontrado("", nombre, 0), 44.dp)
        Text(nombre, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(rol, style = MaterialTheme.typography.labelSmall, color = if (ganador) verdeTexto() else MaterialTheme.colorScheme.onSurfaceVariant)
        Text(puntos, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text("puntos", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/**
 * Tabla de puntos: cada celda lleva arriba los puntos y abajo de dónde salen (tiempo, movimientos, pistas),
 * así no se mezclan ni se parten en pantallas angostas. El total de quien ganó va en verde.
 */
@Composable
private fun TablaDesglose(filas: List<FilaDesglose>, nombreRival: String, gane: Boolean?) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surface)) {
        FilaTabla(destacada = true, criterio = { Text("") }, mio = { TituloColumna("Tú") }, delRival = { TituloColumna(nombreRival) })
        filas.forEachIndexed { i, f ->
            val total = i == filas.lastIndex
            if (i > 0 && !total) HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
            FilaTabla(
                destacada = total,
                criterio = {
                    Text(f.criterio, fontWeight = if (total) FontWeight.Bold else FontWeight.Medium)
                    f.regla?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                },
                mio = { Celda(f.mio, total, ganador = gane == true) },
                delRival = { Celda(f.delRival, total, ganador = gane == false) }
            )
        }
    }
}

@Composable
private fun FilaTabla(
    destacada: Boolean,
    criterio: @Composable () -> Unit,
    mio: @Composable () -> Unit,
    delRival: @Composable () -> Unit
) {
    Row(
        Modifier.fillMaxWidth()
            .background(if (destacada) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f) else Color.Transparent)
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Column(Modifier.weight(1.3f)) { criterio() }
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.End) { mio() }
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.End) { delRival() }
    }
}

@Composable
private fun TituloColumna(nombre: String) {
    Text(nombre, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
}

@Composable
private fun Celda(celda: CeldaDesglose, total: Boolean, ganador: Boolean) {
    Text(
        celda.puntos,
        fontWeight = if (total) FontWeight.ExtraBold else FontWeight.SemiBold,
        style = if (total) MaterialTheme.typography.titleLarge else MaterialTheme.typography.bodyLarge,
        color = if (total && ganador) verdeTexto() else MaterialTheme.colorScheme.onSurface,
        maxLines = 1
    )
    celda.detalle?.let {
        Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
    }
}

/** Estado del resultado (T-41): 09e validando, 09 confirmado por los dos teléfonos o 09c sin confirmar. */
@Composable
private fun EstadoResultado(validacion: EstadoValidacion) {
    when (validacion) {
        EstadoValidacion.VALIDANDO -> EstadoResultado("Validando", "Comprobando los movimientos de ambos", naranjaTexto(), cargando = true)
        EstadoValidacion.CONFIRMADO -> EstadoResultado("✓ Confirmado", "Validado por ambos teléfonos", verdeTexto(), cargando = false)
        EstadoValidacion.SIN_CONFIRMAR -> EstadoResultado("Sin confirmar", "Falta la validación del rival", rojoTexto(), cargando = false)
        EstadoValidacion.NO_APLICA -> Unit
    }
}

@Composable
private fun EstadoResultado(etiqueta: String, texto: String, color: Color, cargando: Boolean) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(color.copy(alpha = 0.12f)).padding(14.dp)
            .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (cargando) {
            CircularProgressIndicator(Modifier.size(18.dp), color = color, strokeWidth = 2.dp)
        }
        Text(etiqueta, color = color, fontWeight = FontWeight.Bold)
        Text(texto, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun FilaJugador(jugador: JugadorEncontrado?, nombre: String, detalle: String, estado: String, color: Color) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surface).padding(12.dp),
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

@Preview(showBackground = true, widthDp = 360, name = "09 · Tabla, los dos terminaron")
@Composable
private fun VistaTablaCompleta() = PuzzleTheme {
    Box(Modifier.padding(16.dp)) {
        TablaDesglose(
            DesgloseDuelo.filas(
                5, ResultadoSubido(true, 312, 525_000, 2, 2125, ""), ResultadoSubido(true, 1_048, 755_000, 8, 374, "")
            ),
            "Maximiliano", gane = true
        )
    }
}

@Preview(showBackground = true, widthDp = 360, name = "09 · Tabla, uno no terminó")
@Composable
private fun VistaTablaSinTerminar() = PuzzleTheme {
    Box(Modifier.padding(16.dp)) {
        TablaDesglose(
            DesgloseDuelo.filas(3, ResultadoSubido(false, 96, 300_000, 1, 0, ""), ResultadoSubido(true, 60, 90_000, 1, 785, "")),
            "Laura", gane = false
        )
    }
}

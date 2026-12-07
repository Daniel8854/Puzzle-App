package co.edu.univalle.puzzle.ui.pantallas.partida

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import android.view.SoundEffectConstants
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import co.edu.univalle.puzzle.datos.progreso.esFotoPropia
import co.edu.univalle.puzzle.motor.FinPartida
import co.edu.univalle.puzzle.motor.Pistas
import co.edu.univalle.puzzle.motor.Puntaje
import co.edu.univalle.puzzle.ui.acceso.BotonPrincipal
import co.edu.univalle.puzzle.ui.acceso.BotonSecundario
import co.edu.univalle.puzzle.ui.juego.PartidaViewModel
import co.edu.univalle.puzzle.ui.juego.TableroPuzzle
import co.edu.univalle.puzzle.ui.juego.formatoReloj
import co.edu.univalle.puzzle.ui.pantallas.modos.ModoJuego
import co.edu.univalle.puzzle.ui.pantallas.modos.dificultadDe

private val Verde = Color(0xFF3CC29A)
private val NaranjaPista = Color(0xFFF2A93B)
private val Rojo = Color(0xFFE8637A)
private const val SEGUNDOS_URGENTES = 10L

/**
 * Pantalla 05 · Partida y 13 · Pausa. Tablero con la imagen elegida, reloj, movimientos y progreso
 * (T-73); pausa, reiniciar, abandonar y guardado para continuar después (T-26); pistas (T-27);
 * vista previa y «Cómo se juega» (T-28); «Tiempo agotado» de Contrarreloj (T-31). Al completarla
 * muestra la pantalla 06 · Resultado con puntos y récord (T-32).
 *
 * Dos ViewModels: [PartidaViewModel] lleva el tablero y el reloj, y [EntornoPartidaViewModel]
 * carga la imagen, decide con qué tablero se empieza y guarda la partida y el resultado.
 */
@Composable
fun PantallaPartida(
    modo: String,
    dificultad: Int,
    imagenId: String,
    alVolver: () -> Unit,
    continuar: Boolean = false,
    alSiguiente: (modo: String, dificultad: Int, imagenId: String) -> Unit = { _, _, _ -> },
    alRetar: () -> Unit = {},
    alInicio: () -> Unit = alVolver,
    alCambiarDificultad: () -> Unit = alInicio
) {
    val context = LocalContext.current
    val modoJuego = ModoJuego.desde(modo)
    val nivel = dificultadDe(dificultad)

    val entorno: EntornoPartidaViewModel = viewModel(
        factory = EntornoPartidaViewModel.fabrica(imagenId, modoJuego.clave, nivel.tamano, context, continuar)
    )
    val entornoActual by entorno.estado.collectAsStateWithLifecycle()
    LaunchedEffect(entornoActual.siguiente) {
        entornoActual.siguiente?.let {
            entorno.navegacionHecha()
            alSiguiente(it.modo, it.dificultad, it.imagenId)
        }
    }

    val inicio = entornoActual.inicio
    if (entornoActual.tutorial == true) {
        // RF-18: antes de la primera partida; el reloj aún no empieza.
        PantallaComoSeJuega(alEntendido = entorno::cerrarTutorial, alVolver = alVolver, conCasilla = true)
        return
    }
    if (inicio == null || entornoActual.tutorial == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
    }
    // Al reiniciar cambia la ronda y se crea un tablero nuevo.
    val vm: PartidaViewModel = viewModel(
        key = "tablero-${inicio.ronda}",
        factory = PartidaViewModel.fabrica(
            tablero = inicio.mezclado.tablero,
            limiteMs = modoJuego.limiteMs(nivel),
            alTerminar = entorno::terminar,
            restaurada = inicio.restaurada,
            mezclado = inicio.mezclado
        )
    )
    val estado by vm.estado.collectAsStateWithLifecycle()
    val partida = estado.partida
    val porPista = Puntaje.coeficientes(nivel.tamano).porPista
    val ajustes = entornoActual.preferencias

    // RF-49: sonido y vibración en cada movimiento, si están activos en Configuración.
    val vista = LocalView.current
    val vibrar = LocalHapticFeedback.current
    var movimientosAntes by remember { mutableStateOf(partida.movimientos) }
    LaunchedEffect(partida.movimientos) {
        if (partida.movimientos > movimientosAntes) {
            if (ajustes.sonidos) vista.playSoundEffect(SoundEffectConstants.CLICK)
            if (ajustes.vibracion) vibrar.performHapticFeedback(HapticFeedbackType.LongPress)
        }
        movimientosAntes = partida.movimientos
    }

    // RNF-11: al salir o mandar la app a segundo plano, la partida se pausa y se guarda.
    val pausarYGuardar = {
        vm.pausar()
        entorno.guardar(vm.partidaActual())
    }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { pausarYGuardar() }
    val salir = {
        pausarYGuardar()
        alVolver()
    }
    BackHandler(onBack = salir)

    val final = entornoActual.final
    if (final != null && final.resultado.fin == FinPartida.COMPLETADA) {
        PantallaResultado(
            resumen = final,
            titulo = entornoActual.titulo,
            detalle = "${modoJuego.nombre} · ${nivel.tamano}×${nivel.tamano}",
            imagen = entornoActual.imagen,
            alSiguiente = entorno::siguiente,
            alRetar = alRetar,
            alInicio = alInicio,
            puedeRetar = !esFotoPropia(imagenId)
        )
        return
    }
    if (final != null && final.resultado.fin == FinPartida.TIEMPO_AGOTADO) {
        PantallaTiempoAgotado(
            resumen = final,
            tablero = partida.tablero,
            imagen = entornoActual.imagen,
            alReintentar = entorno::reiniciar,
            alCambiarDificultad = alCambiarDificultad,
            alInicio = alInicio
        )
        return
    }

    var confirmarAbandono by remember { mutableStateOf(false) }
    var verTutorial by remember { mutableStateOf(false) }
    var verOriginal by remember { mutableStateOf(false) }

    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .systemBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        EncabezadoPartida(
            titulo = entornoActual.titulo,
            subtitulo = "${modoJuego.nombre} · ${nivel.tamano}×${nivel.tamano} ${nivel.nombre}",
            alVolver = salir,
            alPausar = pausarYGuardar
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            val contrarreloj = modoJuego == ModoJuego.CONTRARRELOJ
            // RF-20: cuenta regresiva; en los últimos 10 segundos se pone roja.
            val urgente = contrarreloj && estado.segundosVisibles <= SEGUNDOS_URGENTES
            Dato(
                formatoReloj(estado.segundosVisibles),
                if (contrarreloj) "Quedan" else "Tiempo",
                if (urgente) Rojo else MaterialTheme.colorScheme.primary
            )
            Dato("${partida.movimientos}", "Movimientos", MaterialTheme.colorScheme.onSurface)
            Dato("${partida.piezasEnSuLugar}/${partida.totalPiezas}", "Piezas OK", Verde)
        }
        Box(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Color.White).padding(8.dp)
        ) {
            if (partida.enPausa) {
                // RF-14: en pausa el tablero se oculta.
                Box(
                    Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) { Text("Juego en pausa", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold) }
            } else {
                if (verOriginal && entornoActual.imagen != null) {
                    // RF-16: mientras se mantiene presionada la vista previa; el reloj sigue.
                    Image(
                        entornoActual.imagen!!, "Imagen original", contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(16.dp))
                    )
                } else TableroPuzzle(
                    tablero = partida.tablero,
                    alMover = vm::mover,
                    imagen = entornoActual.imagen,
                    bloqueado = partida.terminada,
                    pista = estado.pista,
                    flechas = ajustes.flechasAyuda,
                    mostrarNumeros = entornoActual.imagen == null || ajustes.numerosEnPiezas,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
        if (estado.pista != null) {
            // 05b · Pista: la pieza resaltada en naranja.
            Text(
                "Pista: mueve esta pieza (−${porPista} pts)",
                color = NaranjaPista,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(NaranjaPista.copy(alpha = 0.12f)).padding(12.dp)
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row {
                Text("Progreso", fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Text("${(partida.progreso * 100).toInt()}%", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            }
            LinearProgressIndicator(progress = { partida.progreso }, modifier = Modifier.fillMaxWidth())
        }
        entornoActual.imagen?.let { imagen ->
            VistaPrevia(imagen, alPresionar = { verOriginal = it })
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Herramienta(
                "?", "Pista", "${Pistas.MAXIMO - partida.pistas} · −$porPista pts",
                habilitada = partida.puedePedirPista && estado.pista == null,
                colorIcono = NaranjaPista.copy(alpha = 0.25f),
                alTocar = vm::pedirPista
            )
            Herramienta("↻", "Reiniciar", "Mezclar de nuevo", habilitada = !partida.terminada, alTocar = entorno::reiniciar)
            Herramienta("⚑", "Abandonar", "Sin resultado", habilitada = !partida.terminada) { confirmarAbandono = true }
        }
    }

    if (verTutorial) {
        Dialog(onDismissRequest = { verTutorial = false }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            PantallaComoSeJuega(alEntendido = { verTutorial = false })
        }
    } else if (partida.enPausa && final == null) {
        ModalPausa(
            resumen = "${formatoReloj(estado.segundosVisibles)} · ${partida.movimientos} movimientos",
            alContinuar = vm::reanudar,
            alReiniciar = entorno::reiniciar,
            alComoSeJuega = { verTutorial = true },
            alSalir = {
                entorno.guardar(vm.partidaActual())
                alInicio()
            }
        )
    }

    if (confirmarAbandono) {
        AlertDialog(
            onDismissRequest = { confirmarAbandono = false },
            title = { Text("¿Abandonar la partida?") },
            text = { Text("Verás la imagen resuelta y la partida queda como no completada, con 0 puntos.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmarAbandono = false
                    vm.rendirse()
                }) { Text("Abandonar") }
            },
            dismissButton = { TextButton(onClick = { confirmarAbandono = false }) { Text("Seguir jugando") } }
        )
    }

    if (final?.resultado?.fin == FinPartida.RENDIDA) {
        Solucion(entornoActual.imagen, alReintentar = entorno::reiniciar, alInicio = alInicio)
    }
}

@Composable
private fun EncabezadoPartida(titulo: String, subtitulo: String, alVolver: () -> Unit, alPausar: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        BotonCuadrado("←", "Volver", alVolver)
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(titulo, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(subtitulo, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        BotonCuadrado("❚❚", "Pausa", alPausar)
    }
}

@Composable
private fun BotonCuadrado(texto: String, descripcion: String, alTocar: () -> Unit) {
    Box(
        Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(Color.White)
            .clickable(role = Role.Button, onClickLabel = descripcion, onClick = alTocar),
        contentAlignment = Alignment.Center
    ) { Text(texto, fontWeight = FontWeight.Bold) }
}

@Composable
private fun RowScope.Dato(valor: String, etiqueta: String, color: Color) {
    Column(
        Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).background(Color.White).padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(valor, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = color)
        Text(etiqueta, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Botón de la fila de herramientas del Figma: icono, nombre y una línea de ayuda. */
@Composable
fun RowScope.Herramienta(
    icono: String,
    titulo: String,
    detalle: String,
    habilitada: Boolean = true,
    colorIcono: Color = MaterialTheme.colorScheme.primaryContainer,
    alTocar: () -> Unit
) {
    Column(
        Modifier
            .weight(1f)
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White)
            .clickable(enabled = habilitada, role = Role.Button, onClick = alTocar)
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(if (habilitada) colorIcono else Color(0xFFE6E4EE)),
            contentAlignment = Alignment.Center
        ) { Text(icono, fontWeight = FontWeight.Bold, fontSize = 18.sp) }
        Text(titulo, fontWeight = FontWeight.Bold, color = if (habilitada) Color.Unspecified else MaterialTheme.colorScheme.onSurfaceVariant)
        Text(detalle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Vista previa (T-28, RF-16): al mantenerla presionada se ve la imagen completa en lugar del tablero. */
@Composable
private fun VistaPrevia(imagen: ImageBitmap, alPresionar: (Boolean) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White)
            .pointerInput(Unit) {
                detectTapGestures(onPress = {
                    alPresionar(true)
                    tryAwaitRelease()
                    alPresionar(false)
                })
            }
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Image(imagen, null, contentScale = ContentScale.Crop, modifier = Modifier.size(56.dp).clip(RoundedCornerShape(10.dp)))
        Column {
            Text("Imagen original", fontWeight = FontWeight.Bold)
            Text("Mantén presionado para verla completa", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** 13 · Pausa: el reloj está detenido mientras se ve este cuadro (RF-14). */
@Composable
private fun ModalPausa(
    resumen: String,
    alContinuar: () -> Unit,
    alReiniciar: () -> Unit,
    alComoSeJuega: () -> Unit,
    alSalir: () -> Unit
) {
    Dialog(onDismissRequest = alContinuar) {
        Column(
            Modifier.clip(RoundedCornerShape(24.dp)).background(Color.White).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Juego en pausa", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(resumen, color = MaterialTheme.colorScheme.onSurfaceVariant)
            BotonPrincipal("▶  Continuar", habilitado = true, alPulsar = alContinuar)
            BotonSecundario("↻  Reiniciar puzzle", alReiniciar)
            BotonSecundario("?  Cómo se juega", alComoSeJuega)
            TextButton(onClick = alSalir) { Text("Salir al inicio") }
        }
    }
}

/** Rendirse (RF-17): se ve la imagen resuelta y la partida queda sin completar (0 puntos). */
@Composable
private fun Solucion(imagen: ImageBitmap?, alReintentar: () -> Unit, alInicio: () -> Unit) {
    Dialog(onDismissRequest = {}) {
        Column(
            Modifier.clip(RoundedCornerShape(24.dp)).background(Color.White).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Así se veía resuelto", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            if (imagen != null) {
                Image(
                    imagen, "Imagen resuelta", contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(16.dp))
                )
            }
            Text("La partida quedó sin completar: 0 puntos.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            BotonPrincipal("↻  Intentar otra vez", habilitado = true, alPulsar = alReintentar)
            TextButton(onClick = alInicio) { Text("Volver al inicio") }
        }
    }
}

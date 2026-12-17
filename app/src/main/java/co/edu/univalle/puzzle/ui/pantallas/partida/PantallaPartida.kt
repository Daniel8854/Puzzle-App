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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import co.edu.univalle.puzzle.ui.tema.DialogoPuzzly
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
import androidx.compose.ui.platform.LocalContext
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
import co.edu.univalle.puzzle.dominio.reto.RetoSemanal
import co.edu.univalle.puzzle.motor.FinPartida
import co.edu.univalle.puzzle.motor.Pistas
import co.edu.univalle.puzzle.motor.Puntaje
import co.edu.univalle.puzzle.ui.acceso.BotonPrincipal
import co.edu.univalle.puzzle.ui.tema.BotonAtras
import co.edu.univalle.puzzle.ui.tema.Iconos
import co.edu.univalle.puzzle.ui.tema.tarjeta
import androidx.compose.material3.Icon
import androidx.compose.foundation.shape.CircleShape
import co.edu.univalle.puzzle.ui.acceso.BotonSecundario
import co.edu.univalle.puzzle.ui.juego.PartidaViewModel
import co.edu.univalle.puzzle.ui.juego.TableroPuzzle
import co.edu.univalle.puzzle.ui.juego.rememberEfectos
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
    /** Semilla del reto semanal; null en una partida normal. */
    semillaReto: Long? = null,
    alSiguiente: (modo: String, dificultad: Int, imagenId: String) -> Unit = { _, _, _ -> },
    alRetar: () -> Unit = {},
    alInicio: () -> Unit = alVolver,
    alCambiarDificultad: () -> Unit = alInicio,
    alJuegoNuevo: (modo: String, dificultad: Int) -> Unit = { _, _ -> }
) {
    val context = LocalContext.current
    val modoJuego = ModoJuego.desde(modo)
    val nivel = dificultadDe(dificultad)
    // El reto semanal usa tableros de 6×6 y 7×7, que no están entre las dificultades de los otros modos.
    val tamano = if (dificultad in RetoSemanal.TAMANOS) dificultad else nivel.tamano
    val nombreModo = if (semillaReto != null) "Reto semanal" else modoJuego.nombre

    val entorno: EntornoPartidaViewModel = viewModel(
        factory = EntornoPartidaViewModel.fabrica(imagenId, modoJuego.clave, tamano, context, continuar, semillaReto)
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
    val porPista = Puntaje.coeficientes(tamano).porPista
    val ajustes = entornoActual.preferencias

    // RF-49: sonido y vibración en cada movimiento, si están activos en Configuración.
    val efectos = rememberEfectos()
    var movimientosAntes by remember { mutableStateOf(partida.movimientos) }
    LaunchedEffect(partida.movimientos) {
        if (partida.movimientos > movimientosAntes) efectos.mover()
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
    LaunchedEffect(final) { if (final?.resultado?.fin == FinPartida.COMPLETADA) efectos.victoria() }
    if (final != null && final.resultado.fin == FinPartida.COMPLETADA) {
        PantallaResultado(
            resumen = final,
            titulo = entornoActual.titulo,
            detalle = "$nombreModo · $tamano×$tamano",
            imagen = entornoActual.imagen,
            alSiguiente = entorno::siguiente,
            preparando = entornoActual.preparandoSiguiente,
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
    ) {
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            EncabezadoPartida(
                titulo = entornoActual.titulo,
                subtitulo = "$nombreModo · $tamano×$tamano ${if (tamano == nivel.tamano) nivel.nombre else "Experto"}",
                alVolver = salir,
                alPausar = pausarYGuardar
            )
            Row(Modifier.fillMaxWidth().tarjeta(RoundedCornerShape(18.dp))) {
                val contrarreloj = modoJuego == ModoJuego.CONTRARRELOJ
                // RF-20: cuenta regresiva; en los últimos 10 segundos se pone roja.
                val urgente = contrarreloj && estado.segundosVisibles <= SEGUNDOS_URGENTES
                Dato(
                    formatoReloj(estado.segundosVisibles),
                    if (contrarreloj) "Quedan" else "Tiempo",
                    if (urgente) Rojo else MaterialTheme.colorScheme.primary
                )
                Dato("${partida.movimientos}", "Movimientos", MaterialTheme.colorScheme.onSurface)
                // Los puntos bajan con el tiempo, los movimientos y las pistas: se ven en vivo para entender el puntaje.
                val jugadoS = if (contrarreloj) ((modoJuego.limiteMs(nivel) ?: 0L) / 1000 - estado.segundosVisibles).coerceAtLeast(0) else estado.segundosVisibles
                val puntosAhora = Puntaje.calcular(tamano, true, jugadoS * 1000, partida.movimientos, partida.pistas)
                Dato(co.edu.univalle.puzzle.ui.juego.formatoPuntos(puntosAhora), "Puntos", Verde)
            }
            Box(
                Modifier.fillMaxWidth().tarjeta(RoundedCornerShape(20.dp)).padding(8.dp)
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
                        alMover = { posicion ->
                            val antes = vm.partidaActual().movimientos
                            vm.mover(posicion)
                            val ahora = vm.partidaActual()
                            if (ahora.movimientos == antes && !ahora.enPausa && !ahora.terminada) efectos.error()
                        },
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
            LinearProgressIndicator(
                progress = { partida.progreso },
                modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                trackColor = MaterialTheme.colorScheme.primaryContainer,
                strokeCap = androidx.compose.ui.graphics.StrokeCap.Round
            )
            entornoActual.imagen?.let { imagen ->
                VistaPrevia(imagen, alPresionar = { verOriginal = it })
            }
        }
        // Pista, Reiniciar y Abandonar quedan fijos abajo: se ven sin desplazar la pantalla.
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Herramienta(
                "?", "Pista", "${Pistas.maximo(tamano) - partida.pistas} · −$porPista pts",
                habilitada = partida.puedePedirPista && estado.pista == null,
                colorIcono = NaranjaPista.copy(alpha = 0.25f),
                alTocar = vm::pedirPista
            )
            Herramienta("↻", "Reiniciar", if (semillaReto != null) "Desde el inicio" else "Mezclar de nuevo", habilitada = !partida.terminada, alTocar = entorno::reiniciar)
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
            alJuegoNuevo = { alJuegoNuevo(modoJuego.clave, tamano) },
            alComoSeJuega = { verTutorial = true },
            alSalir = {
                entorno.guardar(vm.partidaActual())
                alInicio()
            }
        )
    }

    if (confirmarAbandono) {
        DialogoPuzzly(
            titulo = "¿Abandonar la partida?",
            mensaje = "Verás la imagen resuelta y la partida queda como no completada, con 0 puntos.",
            icono = Iconos.Bandera, peligro = true,
            textoConfirmar = "Abandonar",
            alConfirmar = {
                confirmarAbandono = false
                vm.rendirse()
            },
            textoCancelar = "Seguir jugando", alCancelar = { confirmarAbandono = false }
        )
    }

    if (final?.resultado?.fin == FinPartida.RENDIDA) {
        Solucion(entornoActual.imagen, alReintentar = entorno::reiniciar, alInicio = alInicio)
    }
}

@Composable
private fun EncabezadoPartida(titulo: String, subtitulo: String, alVolver: () -> Unit, alPausar: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        BotonAtras(alVolver)
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(titulo, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(subtitulo, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Box(
            Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.primary)
                .clickable(role = Role.Button, onClickLabel = "Pausa", onClick = alPausar),
            contentAlignment = Alignment.Center
        ) { Icon(Iconos.Pausa, contentDescription = "Pausa", tint = MaterialTheme.colorScheme.onPrimary) }
    }
}

@Composable
private fun RowScope.Dato(valor: String, etiqueta: String, color: Color) {
    Column(
        Modifier.weight(1f).padding(vertical = 8.dp),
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
            .tarjeta()
            .clickable(enabled = habilitada, role = Role.Button, onClick = alTocar)
            .padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Box(
            Modifier.size(36.dp).clip(RoundedCornerShape(12.dp)).background(if (habilitada) colorIcono else MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            val vector = when (icono) {
                "?" -> Iconos.Ayuda
                "↻" -> Iconos.Reiniciar
                "⚑" -> Iconos.Bandera
                else -> null
            }
            if (vector != null) {
                Icon(vector, null, tint = if (habilitada) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(22.dp))
            } else Text(icono, fontWeight = FontWeight.Bold, fontSize = 18.sp)
        }
        Text(titulo, fontWeight = FontWeight.Bold, color = if (habilitada) Color.Unspecified else MaterialTheme.colorScheme.onSurfaceVariant)
        Text(detalle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Vista previa (T-28, RF-16): al mantenerla presionada se ve la imagen completa en lugar del tablero. */
@Composable
internal fun VistaPrevia(imagen: ImageBitmap, alPresionar: (Boolean) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .tarjeta()
            .pointerInput(Unit) {
                detectTapGestures(onPress = {
                    alPresionar(true)
                    tryAwaitRelease()
                    alPresionar(false)
                })
            }
            .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Image(imagen, null, contentScale = ContentScale.Crop, modifier = Modifier.size(44.dp).clip(RoundedCornerShape(10.dp)))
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
    alJuegoNuevo: () -> Unit,
    alComoSeJuega: () -> Unit,
    alSalir: () -> Unit
) {
    Dialog(onDismissRequest = alContinuar) {
        Column(
            Modifier.clip(RoundedCornerShape(24.dp)).background(MaterialTheme.colorScheme.surface).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Juego en pausa", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(resumen, color = MaterialTheme.colorScheme.onSurfaceVariant)
            BotonPrincipal("▶  Continuar", habilitado = true, alPulsar = alContinuar)
            BotonSecundario("＋  Juego nuevo", alJuegoNuevo)
            BotonSecundario("↻  Reiniciar puzzle", alReiniciar)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton(onClick = alComoSeJuega) { Text("Cómo se juega") }
                TextButton(onClick = alSalir) { Text("Salir al inicio") }
            }
        }
    }
}

/** Rendirse (RF-17): se ve la imagen resuelta y la partida queda sin completar (0 puntos). */
@Composable
private fun Solucion(imagen: ImageBitmap?, alReintentar: () -> Unit, alInicio: () -> Unit) {
    Dialog(onDismissRequest = {}) {
        Column(
            Modifier.clip(RoundedCornerShape(24.dp)).background(MaterialTheme.colorScheme.surface).padding(24.dp),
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

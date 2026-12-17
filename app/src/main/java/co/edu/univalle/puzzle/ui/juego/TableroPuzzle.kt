package co.edu.univalle.puzzle.ui.juego

import androidx.compose.animation.core.animateIntOffsetAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitTouchSlopOrCancellation
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import co.edu.univalle.puzzle.motor.posicionesMovibles
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.dp
import co.edu.univalle.puzzle.motor.Mezcla
import co.edu.univalle.puzzle.motor.Recortes
import co.edu.univalle.puzzle.motor.Tablero
import co.edu.univalle.puzzle.ui.tema.PuzzleTheme

/** Pieza que se está arrastrando y cuántos píxeles va corrida hacia el hueco. */
private data class Arrastre(val posicion: Int, val direccion: Direccion, val avance: Float)

/**
 * Tablero del puzzle. Una pieza junto al hueco se mueve al tocarla o al arrastrarla: mientras se arrastra
 * sigue el dedo, y al soltarla llega al hueco o vuelve a su lugar. Solo se mueve la pieza que se toca.
 */
// alMover entrega la posición tocada; si es legal lo decide Tablero.mover.
@Composable
fun TableroPuzzle(
    tablero: Tablero,
    alMover: (posicion: Int) -> Unit,
    modifier: Modifier = Modifier,
    imagen: ImageBitmap? = null,
    mostrarNumeros: Boolean = imagen == null,
    bloqueado: Boolean = false,
    /** Posición resaltada en naranja por una pista (T-27). */
    pista: Int? = null,
    /** Flechas en las piezas que se pueden mover (Configuración, T-61). */
    flechas: Boolean = false
) {
    val tableroActual by rememberUpdatedState(tablero)
    val moverActual by rememberUpdatedState(alMover)
    val bloqueadoActual by rememberUpdatedState(bloqueado)
    var arrastre by remember { mutableStateOf<Arrastre?>(null) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
    ) {
        val n = tablero.tamano
        val ladoPx = with(LocalDensity.current) { maxWidth.toPx() }
        val ladoPiezaPx = ladoPx / n
        val ladoPiezaDp = maxWidth / n

        Box(
            Modifier
                .matchParentSize()
                .pointerInput(n, ladoPiezaPx) {
                    awaitEachGesture {
                        val abajo = awaitFirstDown(requireUnconsumed = false)
                        if (bloqueadoActual) return@awaitEachGesture
                        val fila = (abajo.position.y / ladoPiezaPx).toInt().coerceIn(0, n - 1)
                        val columna = (abajo.position.x / ladoPiezaPx).toInt().coerceIn(0, n - 1)
                        val posicion = tableroActual.indiceDe(fila, columna)
                        var total = Offset.Zero
                        val inicio = awaitTouchSlopOrCancellation(abajo.id) { cambio, sobrante ->
                            cambio.consume()
                            total = sobrante
                        }
                        if (inicio == null) {
                            // No hubo arrastre: si levantó el dedo fue un toque.
                            val fin = currentEvent.changes.firstOrNull { it.id == abajo.id }
                            if (fin != null && fin.changedToUp()) {
                                fin.consume()
                                if (!bloqueadoActual) moverActual(posicion)
                            }
                            return@awaitEachGesture
                        }
                        val direccion = tableroActual.direccionAlHueco(posicion)
                        fun avance() = direccion?.avance(total.x, total.y, ladoPiezaPx) ?: 0f
                        try {
                            if (direccion != null) arrastre = Arrastre(posicion, direccion, avance())
                            val solto = drag(inicio.id) { cambio ->
                                total += cambio.positionChange()
                                cambio.consume()
                                if (direccion != null) arrastre = Arrastre(posicion, direccion, avance())
                            }
                            // Una pieza que no está junto al hueco también avisa, para que suene el error.
                            val distancia = if (direccion != null) avance() else total.getDistance()
                            if (solto && !bloqueadoActual && llegaAlHueco(distancia, ladoPiezaPx)) moverActual(posicion)
                        } finally {
                            arrastre = null
                        }
                    }
                }
        ) {
            val movibles = tablero.posicionesMovibles()
            for (posicion in 0 until tablero.totalCasillas) {
                val pieza = tablero.piezaEn(posicion)
                if (pieza == Tablero.VACIA) continue
                key(pieza) {
                    val conDedo = arrastre?.takeIf { it.posicion == posicion }
                    val corridoX = conDedo?.let { it.direccion.dx * it.avance } ?: 0f
                    val corridoY = conDedo?.let { it.direccion.dy * it.avance } ?: 0f
                    val destino = IntOffset(
                        (tablero.columnaDe(posicion) * ladoPiezaPx + corridoX).toInt(),
                        (tablero.filaDe(posicion) * ladoPiezaPx + corridoY).toInt()
                    )
                    // Con el dedo encima va pegada a él; al soltarla termina el recorrido con una animación corta.
                    val desplazamiento by animateIntOffsetAsState(
                        destino, if (conDedo != null) snap() else tween(90), label = "pieza"
                    )
                    // T-67: con TalkBack cada pieza dice su número y su lugar; las que se pueden mover
                    // tienen la acción «Mover» (doble toque), igual que tocarlas.
                    val movible = !bloqueado && posicion in movibles
                    val accesible = Modifier.semantics {
                        contentDescription = "Pieza $pieza, fila ${tablero.filaDe(posicion) + 1}, columna ${tablero.columnaDe(posicion) + 1}"
                        stateDescription = if (movible) "Se puede mover" else "No se puede mover"
                        if (movible) onClick(label = "Mover") { moverActual(posicion); true }
                    }
                    Pieza(
                        pieza = pieza,
                        tamano = n,
                        imagen = imagen,
                        mostrarNumero = mostrarNumeros,
                        resaltada = posicion == pista,
                        flecha = if (flechas && !bloqueado) tablero.direccionAlHueco(posicion) else null,
                        lado = ladoPiezaDp,
                        modifier = Modifier.offset { desplazamiento }.size(ladoPiezaDp).then(accesible).padding(1.5.dp)
                    )
                }
            }
        }
    }
}

private val NaranjaPista = Color(0xFFF2A93B)

@Composable
private fun Pieza(
    pieza: Int,
    tamano: Int,
    imagen: ImageBitmap?,
    mostrarNumero: Boolean,
    resaltada: Boolean,
    lado: Dp,
    modifier: Modifier,
    flecha: Direccion? = null
) {
    Box(
        modifier
            .clip(RoundedCornerShape(6.dp))
            .then(if (resaltada) Modifier.border(3.dp, NaranjaPista, RoundedCornerShape(6.dp)) else Modifier)
            .background(if (imagen == null) MaterialTheme.colorScheme.primary else Color.Transparent),
        contentAlignment = Alignment.Center
    ) {
        if (imagen != null) {
            val recorte = Recortes.de(pieza, tamano, minOf(imagen.width, imagen.height))
            Canvas(Modifier.matchParentSize()) {
                drawImage(
                    image = imagen,
                    srcOffset = IntOffset(recorte.izquierda, recorte.arriba),
                    srcSize = IntSize(recorte.lado, recorte.lado),
                    dstSize = IntSize(size.width.toInt(), size.height.toInt())
                )
            }
        }
        if (mostrarNumero) {
            Text(
                "$pieza",
                color = if (imagen == null) MaterialTheme.colorScheme.onPrimary else Color.White,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleMedium,
                modifier = if (imagen != null) Modifier.align(Alignment.TopStart).padding(4.dp) else Modifier
            )
        }
        if (flecha != null) FlechaAlHueco(flecha, lado, sobreImagen = imagen != null)
    }
}

/**
 * Flecha de ayuda (RF-49): va centrada en el borde de la pieza que da al hueco, así no tapa el número ni el
 * centro de la imagen. Sobre una imagen lleva un círculo oscuro para que se vea con cualquier color.
 */
@Composable
private fun BoxScope.FlechaAlHueco(direccion: Direccion, ladoPieza: Dp, sobreImagen: Boolean) {
    val alineacion = when (direccion) {
        Direccion.ARRIBA -> Alignment.TopCenter
        Direccion.ABAJO -> Alignment.BottomCenter
        Direccion.IZQUIERDA -> Alignment.CenterStart
        Direccion.DERECHA -> Alignment.CenterEnd
    }
    // El dibujo apunta a la derecha y se gira según la dirección.
    val giro = when (direccion) {
        Direccion.DERECHA -> 0f
        Direccion.ABAJO -> 90f
        Direccion.IZQUIERDA -> 180f
        Direccion.ARRIBA -> 270f
    }
    val color = if (sobreImagen) Color.White else MaterialTheme.colorScheme.onPrimary
    Canvas(Modifier.align(alineacion).padding(4.dp).size((ladoPieza * 0.26f).coerceIn(13.dp, 20.dp))) {
        if (sobreImagen) drawCircle(Color.Black.copy(alpha = 0.5f))
        val punta = Path().apply {
            moveTo(size.width * 0.40f, size.height * 0.27f)
            lineTo(size.width * 0.63f, size.height * 0.50f)
            lineTo(size.width * 0.40f, size.height * 0.73f)
        }
        rotate(giro) {
            drawPath(punta, color, style = Stroke(size.width * 0.13f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun VistaTablero() = PuzzleTheme {
    TableroPuzzle(Mezcla.mezclar(4, 7L), alMover = {}, modifier = Modifier.padding(16.dp), flechas = true)
}

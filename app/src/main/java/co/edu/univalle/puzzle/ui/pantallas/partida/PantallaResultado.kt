package co.edu.univalle.puzzle.ui.pantallas.partida

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.animation.AnimatedVisibility
import co.edu.univalle.puzzle.motor.Puntaje
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import co.edu.univalle.puzzle.datos.progreso.ResumenPartida
import co.edu.univalle.puzzle.motor.FinPartida
import co.edu.univalle.puzzle.motor.ResultadoPartida
import co.edu.univalle.puzzle.ui.acceso.BotonPrincipal
import co.edu.univalle.puzzle.ui.acceso.BotonSecundario
import co.edu.univalle.puzzle.ui.juego.formatoPuntos
import co.edu.univalle.puzzle.ui.juego.formatoReloj
import co.edu.univalle.puzzle.ui.tema.PuzzleTheme
import co.edu.univalle.puzzle.ui.tema.Iconos
import co.edu.univalle.puzzle.ui.tema.tarjeta
import androidx.compose.material3.Icon
import androidx.compose.ui.graphics.drawscope.rotate
import kotlin.random.Random
import co.edu.univalle.puzzle.ui.pantallas.perfil.AnuncioLogro

private val Verde = Color(0xFF3CC29A)
private val Dorado = Color(0xFFF2A93B)
private val ColoresConfeti = listOf(Color(0xFF6C4CF1), Color(0xFFF2A93B), Color(0xFF3CC29A), Color(0xFFE8637A))

/**
 * Pantalla 06 · Resultado (T-32, RF-21): tiempo, movimientos con pistas, puntos según SRS 3.2.3
 * y «★ Nuevo récord» solo cuando se supera estrictamente el récord anterior.
 */
@Composable
fun PantallaResultado(
    resumen: ResumenPartida,
    titulo: String,
    detalle: String,
    imagen: ImageBitmap?,
    alSiguiente: () -> Unit,
    alRetar: () -> Unit,
    alInicio: () -> Unit,
    /** Con foto propia no se puede retar: las fotos nunca se usan en duelos (RNF-15). */
    puedeRetar: Boolean = true,
    /** Se está bajando la imagen del siguiente puzzle. */
    preparando: Boolean = false
) {
    val r = resumen.resultado
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Confeti(Modifier.fillMaxWidth().height(300.dp))
        Column(
            Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically)
        ) {
            Box(
                Modifier.size(72.dp).clip(CircleShape).background(Verde),
                contentAlignment = Alignment.Center
            ) { Icon(Iconos.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(40.dp)) }
            Text("¡Puzzle completado!", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text("$titulo · $detalle", color = MaterialTheme.colorScheme.onSurfaceVariant)

            Box(
                Modifier.fillMaxWidth(0.76f).aspectRatio(1f).tarjeta(RoundedCornerShape(26.dp)).padding(8.dp)
            ) {
                if (imagen != null) {
                    Image(imagen, titulo, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(18.dp)))
                }
                if (resumen.nuevoRecord) {
                    Text(
                        "★ Nuevo récord",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 10.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Dorado)
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }
            }

            Row(Modifier.fillMaxWidth().tarjeta(RoundedCornerShape(20.dp))) {
                Dato(formatoReloj(r.tiempoMs / 1000), "Tiempo")
                Dato("${r.movimientos}", "Mov. · ${r.pistas} ${if (r.pistas == 1) "pista" else "pistas"}")
                Dato(formatoPuntos(resumen.puntos), "Puntos", destacado = true)
            }

            // Cómo se llegó a los puntos: base menos lo que costaron el tiempo, los movimientos y las pistas.
            var verDesglose by rememberSaveable { mutableStateOf(false) }
            val tamano = Math.round(Math.sqrt((r.totalPiezas + 1).toDouble())).toInt()
            val desglose = runCatching { Puntaje.desglose(tamano, true, r.tiempoMs, r.movimientos, r.pistas) }.getOrNull()
            if (desglose != null) {
                TextButton(onClick = { verDesglose = !verDesglose }) {
                    Text(if (verDesglose) "Ocultar el cálculo" else "¿Cómo se calcularon los puntos?")
                }
                AnimatedVisibility(verDesglose) { DesglosePuntos(desglose, r.pistas) }
            }

            // T-59 (RF-46): los logros desbloqueados se anuncian aquí.
            resumen.logrosNuevos.forEach { AnuncioLogro(it) }

            BotonPrincipal("Siguiente puzzle", habilitado = !preparando, cargando = preparando, alPulsar = alSiguiente)
            if (puedeRetar) BotonSecundario("Retar a un amigo", alRetar)
            TextButton(onClick = alInicio) { Text("Volver al inicio") }
        }
    }
}

/** Base − tiempo − movimientos − pistas = total, con las mismas cifras que valida el servidor. */
@Composable
private fun DesglosePuntos(d: Puntaje.Desglose, pistas: Int) {
    Column(
        Modifier.fillMaxWidth().tarjeta(RoundedCornerShape(20.dp)).padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FilaDesglose("Puntos de base", "+${formatoPuntos(d.base)}")
        FilaDesglose("Tiempo", "−${formatoPuntos(d.tiempo)}")
        FilaDesglose("Movimientos", "−${formatoPuntos(d.movimientos)}")
        FilaDesglose("Pistas ($pistas)", "−${formatoPuntos(d.pistas)}")
        Box(Modifier.fillMaxWidth().height(1.dp).background(MaterialTheme.colorScheme.outlineVariant))
        FilaDesglose("Total", formatoPuntos(d.total), destacado = true)
    }
}

@Composable
private fun FilaDesglose(etiqueta: String, valor: String, destacado: Boolean = false) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            etiqueta, Modifier.weight(1f),
            fontWeight = if (destacado) FontWeight.Bold else FontWeight.Normal,
            color = if (destacado) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            valor,
            fontWeight = if (destacado) FontWeight.ExtraBold else FontWeight.SemiBold,
            color = if (destacado) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun RowScope.Dato(valor: String, etiqueta: String, destacado: Boolean = false) {
    Column(
        Modifier.weight(1f).padding(vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            valor,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = if (destacado) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
        )
        Text(etiqueta, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Confeti de fondo: puntos de colores fijos (la misma semilla siempre los pone igual). */
@Composable
private fun Confeti(modifier: Modifier) {
    Canvas(modifier) {
        val azar = Random(7)
        repeat(16) {
            val color = ColoresConfeti[it % ColoresConfeti.size].copy(alpha = 0.30f)
            val centro = Offset(azar.nextFloat() * size.width, azar.nextFloat() * size.height)
            if (it % 3 == 0) {
                rotate(azar.nextFloat() * 180f, pivot = centro) {
                    drawRoundRect(
                        color,
                        topLeft = Offset(centro.x - 3.dp.toPx(), centro.y - 7.dp.toPx()),
                        size = androidx.compose.ui.geometry.Size(6.dp.toPx(), 14.dp.toPx()),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(2.dp.toPx())
                    )
                }
            } else {
                drawCircle(color, radius = 3.dp.toPx() + azar.nextFloat() * 3.dp.toPx(), center = centro)
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 800, name = "06 · Resultado")
@Composable
private fun VistaResultado() = PuzzleTheme {
    PantallaResultado(
        ResumenPartida(ResultadoPartida(FinPartida.COMPLETADA, 48, 72_000, 15, 15), puntos = 1892, nuevoRecord = true),
        "Paisaje del Valle", "Clásico · 4×4", null, {}, {}, {}
    )
}

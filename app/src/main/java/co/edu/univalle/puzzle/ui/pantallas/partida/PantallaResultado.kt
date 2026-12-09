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
import androidx.compose.ui.unit.sp
import co.edu.univalle.puzzle.datos.progreso.ResumenPartida
import co.edu.univalle.puzzle.motor.FinPartida
import co.edu.univalle.puzzle.motor.ResultadoPartida
import co.edu.univalle.puzzle.ui.acceso.BotonPrincipal
import co.edu.univalle.puzzle.ui.acceso.BotonSecundario
import co.edu.univalle.puzzle.ui.juego.formatoPuntos
import co.edu.univalle.puzzle.ui.juego.formatoReloj
import co.edu.univalle.puzzle.ui.tema.PuzzleTheme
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
    puedeRetar: Boolean = true
) {
    val r = resumen.resultado
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Confeti(Modifier.fillMaxWidth().height(220.dp))
        Column(
            Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                Modifier.size(64.dp).clip(CircleShape).background(Verde),
                contentAlignment = Alignment.Center
            ) { Text("✓", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Bold) }
            Text("¡Puzzle completado!", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text("$titulo · $detalle", color = MaterialTheme.colorScheme.onSurfaceVariant)

            Box(
                Modifier.fillMaxWidth(0.72f).aspectRatio(1f).clip(RoundedCornerShape(20.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                if (imagen != null) {
                    Image(imagen, titulo, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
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

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Dato(formatoReloj(r.tiempoMs / 1000), "Tiempo")
                Dato("${r.movimientos}", "Mov. · ${r.pistas} ${if (r.pistas == 1) "pista" else "pistas"}")
                Dato(formatoPuntos(resumen.puntos), "Puntos", destacado = true)
            }

            // T-59 (RF-46): los logros desbloqueados se anuncian aquí.
            resumen.logrosNuevos.forEach { AnuncioLogro(it) }

            BotonPrincipal("Siguiente puzzle", habilitado = true, alPulsar = alSiguiente)
            if (puedeRetar) BotonSecundario("⚔ Retar amigo", alRetar)
            TextButton(onClick = alInicio) { Text("Volver al inicio") }
        }
    }
}

@Composable
private fun RowScope.Dato(valor: String, etiqueta: String, destacado: Boolean = false) {
    Column(
        Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(Color.White).padding(vertical = 12.dp),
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
        repeat(36) {
            drawCircle(
                color = ColoresConfeti[it % ColoresConfeti.size].copy(alpha = 0.55f),
                radius = 3.dp.toPx() + azar.nextFloat() * 3.dp.toPx(),
                center = Offset(azar.nextFloat() * size.width, azar.nextFloat() * size.height)
            )
        }
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 800, name = "06 · Resultado")
@Composable
private fun VistaResultado() = PuzzleTheme {
    PantallaResultado(
        ResumenPartida(ResultadoPartida(FinPartida.COMPLETADA, 48, 72_000, 15, 15), puntos = 1856, nuevoRecord = true),
        "Paisaje del Valle", "Clásico · 4×4", null, {}, {}, {}
    )
}

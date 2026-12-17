package co.edu.univalle.puzzle.ui.pantallas.partida

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import co.edu.univalle.puzzle.datos.progreso.ResumenPartida
import co.edu.univalle.puzzle.motor.FinPartida
import co.edu.univalle.puzzle.motor.Mezcla
import co.edu.univalle.puzzle.motor.ResultadoPartida
import co.edu.univalle.puzzle.motor.Tablero
import co.edu.univalle.puzzle.ui.acceso.BotonPrincipal
import co.edu.univalle.puzzle.ui.acceso.BotonSecundario
import co.edu.univalle.puzzle.ui.juego.TableroPuzzle
import co.edu.univalle.puzzle.ui.juego.formatoReloj
import co.edu.univalle.puzzle.ui.tema.PuzzleTheme
import co.edu.univalle.puzzle.ui.tema.Iconos
import co.edu.univalle.puzzle.ui.tema.tarjeta
import androidx.compose.material3.Icon

private val Rojo = Color(0xFFE8637A)
private val Verde = Color(0xFF3CC29A)

fun ResultadoPartida.piezasFuera(): Int = totalPiezas - piezasEnSuLugar

fun consejoTiempoAgotado(resumen: ResumenPartida, tamano: Int): String {
    val r = resumen.resultado
    val marca = resumen.mejorMarca?.let { "¡Casi! Tu mejor marca es $it/${r.totalPiezas}.\n" } ?: ""
    val practica = if (tamano > 3) "Prueba ${tamano - 1}×${tamano - 1} para practicar." else "Prueba el modo Clásico para practicar."
    return "${marca}Terminó con 0 puntos. $practica"
}

fun faltaron(n: Int): String = if (n == 1) "Te faltó 1 pieza" else "Te faltaron $n piezas"

@Composable
fun PantallaTiempoAgotado(
    resumen: ResumenPartida,
    tablero: Tablero,
    imagen: ImageBitmap?,
    alReintentar: () -> Unit,
    alCambiarDificultad: () -> Unit,
    alInicio: () -> Unit
) {
    val r = resumen.resultado
    val n = tablero.tamano
    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .systemBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically)
    ) {
        Box(Modifier.size(72.dp).clip(CircleShape).background(Rojo), contentAlignment = Alignment.Center) {
            Icon(Iconos.Reloj, contentDescription = null, tint = Color.White, modifier = Modifier.size(40.dp))
        }
        Text("Se acabó el tiempo", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text("Contrarreloj · ${n}×${n} · ${faltaron(r.piezasFuera())}", color = MaterialTheme.colorScheme.onSurfaceVariant)

        Box(Modifier.fillMaxWidth(0.8f)) {
            TableroPuzzle(tablero = tablero, alMover = {}, imagen = imagen, bloqueado = true)
            Text(
                "${r.piezasFuera()} ${if (r.piezasFuera() == 1) "pieza fuera" else "piezas fuera"}",
                color = Color.White,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 10.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Rojo)
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            )
        }

        Row(Modifier.fillMaxWidth().tarjeta(RoundedCornerShape(20.dp))) {
            Dato(formatoReloj(r.tiempoMs / 1000), "Tiempo", MaterialTheme.colorScheme.primary)
            Dato("${r.movimientos}", "Movimientos", MaterialTheme.colorScheme.onSurface)
            Dato("${r.piezasEnSuLugar}/${r.totalPiezas}", "Piezas OK", Verde)
        }

        Text(
            consejoTiempoAgotado(resumen, n),
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().tarjeta().padding(14.dp)
        )

        BotonPrincipal("Reintentar", habilitado = true, alPulsar = alReintentar)
        BotonSecundario("Cambiar dificultad", alCambiarDificultad)
        TextButton(onClick = alInicio) { Text("Volver al inicio") }
    }
}

@Composable
private fun RowScope.Dato(valor: String, etiqueta: String, color: Color) {
    Column(
        Modifier.weight(1f).padding(vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(valor, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = color)
        Text(etiqueta, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 800, name = "14 · Tiempo agotado")
@Composable
private fun VistaTiempoAgotado() = PuzzleTheme {
    PantallaTiempoAgotado(
        ResumenPartida(ResultadoPartida(FinPartida.TIEMPO_AGOTADO, 112, 360_000, 13, 15), 0, false, mejorMarca = 13),
        Mezcla.mezclar(4, 3L), null, {}, {}, {}
    )
}

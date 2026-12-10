package co.edu.univalle.puzzle.ui.pantallas.duelo

import co.edu.univalle.puzzle.ui.tema.EmojiSobrio
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import co.edu.univalle.puzzle.dominio.duelo.Desafios
import co.edu.univalle.puzzle.dominio.duelo.Duelo
import co.edu.univalle.puzzle.dominio.duelo.EstadoDuelo
import co.edu.univalle.puzzle.dominio.duelo.ReglasDuelo
import co.edu.univalle.puzzle.ui.acceso.EncabezadoCompacto
import co.edu.univalle.puzzle.ui.pantallas.amigos.TituloSeccion
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import co.edu.univalle.puzzle.ui.pantallas.amigos.AvatarJugador
import co.edu.univalle.puzzle.ui.pantallas.amigos.BotonFila
import co.edu.univalle.puzzle.ui.tema.Aparece
import co.edu.univalle.puzzle.ui.tema.Morado
import co.edu.univalle.puzzle.ui.tema.PestanasVivas
import co.edu.univalle.puzzle.ui.tema.Rosa
import co.edu.univalle.puzzle.ui.tema.TurquesaVivo
import co.edu.univalle.puzzle.ui.tema.toqueVivo

/**
 * Pantalla 17 · VS · Mis duelos (T-37, RF-24): dos accesos grandes para empezar un duelo, los desafíos
 * recibidos con «Aceptar», los enviados que esperan respuesta y el historial. Tocar un recibido abre su
 * detalle (15).
 */
@Composable
fun PantallaMisDuelos(
    alNuevoDuelo: () -> Unit,
    alRivalAlAzar: () -> Unit = {},
    alVerDesafio: (dueloId: String) -> Unit,
    alAbrirSala: (dueloId: String) -> Unit
) {
    val context = LocalContext.current
    val vm: MisDuelosViewModel = viewModel(key = "mis_duelos", factory = MisDuelosViewModel.fabrica(fuenteDuelos(context)))
    val e by vm.estado.collectAsStateWithLifecycle()

    LaunchedEffect(e.abrirSala) {
        e.abrirSala?.let {
            vm.navegacionHecha()
            alAbrirSala(it)
        }
    }
    LaunchedEffect(e.mensaje) {
        e.mensaje?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            vm.mensajeMostrado()
        }
    }

    Column(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).systemBarsPadding()
            .verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        EncabezadoCompacto("Mis duelos", "Desafíos en vivo", "⚔️")
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            AccesoDuelo("⚔️", "Nuevo duelo", "Reta a un amigo", listOf(Morado, Rosa), 150, Modifier.weight(1f), alNuevoDuelo)
            // T-44 (RF-32): duelo contra un jugador al azar de la misma dificultad.
            AccesoDuelo("🎲", "Rival al azar", "Contra cualquiera", listOf(TurquesaVivo, Color(0xFF3B82F6)), 260, Modifier.weight(1f), alRivalAlAzar)
        }
        Pestanas(e.pestana, e.totalDesafios, vm::elegirPestana)
        if (e.cargando) {
            Box(Modifier.fillMaxWidth().padding(40.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        } else if (e.pestana == PestanaDuelos.DESAFIOS) {
            TituloSeccion("Recibidos", e.lista.recibidos.size.takeIf { it > 0 })
            if (e.lista.recibidos.isEmpty()) Vacio("🎯", "No tienes desafíos por responder.")
            e.lista.recibidos.forEachIndexed { i, d ->
                FilaDuelo(
                    d, e, i, NaranjaDuelo,
                    detalle = "Te retó · ${d.dificultad}×${d.dificultad} ${Desafios.etiqueta(d.dificultad)}",
                    extra = "Expira en ${Desafios.formatoRestante(Desafios.restanteMs(d, e.ahoraMs))} · Límite ${Desafios.limite(d.dificultad)}",
                    alTocar = { alVerDesafio(d.id) }
                ) {
                    BotonFila("Aceptar", VerdeDueloBoton) { vm.aceptar(d) }
                }
            }
            TituloSeccion("Enviados", e.lista.enviados.size.takeIf { it > 0 })
            if (e.lista.enviados.isEmpty()) Vacio("📨", "No tienes desafíos enviados.")
            e.lista.enviados.forEachIndexed { i, d ->
                val esperando = d.estado == EstadoDuelo.ESPERANDO
                FilaDuelo(
                    d, e, i, if (esperando) Morado else RojoDuelo,
                    detalle = "${d.dificultad}×${d.dificultad} · ${if (esperando) "Esperando respuesta" else "Rechazó tu desafío"}",
                    extra = if (esperando) "Expira en ${Desafios.formatoRestante(Desafios.restanteMs(d, e.ahoraMs))}" else null,
                    alTocar = { if (esperando) alAbrirSala(d.id) }
                ) {
                    if (!esperando) Text("Rechazado", color = rojoTexto(), fontWeight = FontWeight.Bold)
                }
            }
            Consejo("Los desafíos llegan con la app abierta", "Expiran a los 2 min si nadie responde.")
        } else {
            if (e.lista.historial.isEmpty()) Vacio("🏁", "Aún no has terminado ningún duelo.")
            e.lista.historial.forEachIndexed { i, d ->
                val (texto, color) = when (d.ganador) {
                    e.miUid -> "Ganaste" to verdeTexto()
                    ReglasDuelo.EMPATE -> "Empate" to naranjaTexto()
                    else -> "Perdiste" to rojoTexto()
                }
                FilaDuelo(
                    d, e, i, color,
                    detalle = "${d.dificultad}×${d.dificultad} · ${Desafios.etiqueta(d.dificultad)}", extra = null, alTocar = {}
                ) {
                    Text(texto, color = color, fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}

private val VerdeDueloBoton = Color(0xFF1A9E7A)

/** Acceso para empezar un duelo: degradado suave con ícono y respuesta al tocar. */
@Composable
private fun AccesoDuelo(
    emoji: String, titulo: String, detalle: String, colores: List<Color>, retrasoMs: Int,
    modifier: Modifier, alPulsar: () -> Unit
) {
    Aparece(retrasoMs / 2, modifier, desplazamiento = 12.dp) {
        Column(
            Modifier.fillMaxWidth().toqueVivo(alPulsar).clip(RoundedCornerShape(24.dp))
                .background(Brush.linearGradient(colores)).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Box(
                Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(Color.White.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) { EmojiSobrio(emoji, 22.sp) }
            Spacer(Modifier.height(6.dp))
            Text(titulo, color = Color.White, fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.titleMedium)
            Text(detalle, color = Color.White.copy(alpha = 0.92f), style = MaterialTheme.typography.bodySmall)
        }
    }
}

/** Pestañas «Desafíos · Historial». */
@Composable
private fun Pestanas(elegida: PestanaDuelos, desafios: Int, alElegir: (PestanaDuelos) -> Unit) {
    PestanasVivas(
        PestanaDuelos.entries.map { if (it == PestanaDuelos.DESAFIOS && desafios > 0) "${it.titulo} ($desafios)" else it.titulo },
        elegida.ordinal, { alElegir(PestanaDuelos.entries[it]) }
    )
}

@Composable
private fun Vacio(emoji: String, texto: String) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)).padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(texto, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun Consejo(titulo: String, texto: String) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        EmojiSobrio("💡", 18.sp)
        Text("$titulo. $texto", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Un duelo: avatar del rival, qué es y cuánto falta, con una barra de color a la izquierda según el estado. */
@Composable
private fun FilaDuelo(
    d: Duelo,
    e: EstadoMisDuelos,
    orden: Int,
    acento: Color,
    detalle: String,
    extra: String?,
    alTocar: () -> Unit,
    accion: @Composable () -> Unit
) {
    val rival = e.rival(d)
    Aparece(minOf(orden, 8) * 50, Modifier.fillMaxWidth(), desplazamiento = 10.dp) {
        Row(
            Modifier.fillMaxWidth().toqueVivo(alTocar).clip(RoundedCornerShape(20.dp)).background(MaterialTheme.colorScheme.surface)
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp)).height(IntrinsicSize.Min),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.width(6.dp).fillMaxHeight().background(acento))
            Row(
                Modifier.weight(1f).padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (rival != null) AvatarJugador(rival, 40.dp) else AvatarDuelo(null, 48.dp)
                Column(Modifier.weight(1f)) {
                    Text(rival?.nombre ?: "Jugador", fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(detalle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    extra?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = naranjaTexto()) }
                }
                accion()
            }
        }
    }
}

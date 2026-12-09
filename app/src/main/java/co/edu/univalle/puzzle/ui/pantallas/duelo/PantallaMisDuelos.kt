package co.edu.univalle.puzzle.ui.pantallas.duelo

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.height
import androidx.compose.material3.OutlinedButton
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import co.edu.univalle.puzzle.dominio.duelo.Desafios
import co.edu.univalle.puzzle.dominio.duelo.Duelo
import co.edu.univalle.puzzle.dominio.duelo.EstadoDuelo
import co.edu.univalle.puzzle.dominio.duelo.ReglasDuelo
import co.edu.univalle.puzzle.ui.acceso.BotonPrincipal
import co.edu.univalle.puzzle.ui.acceso.EncabezadoAcceso
import co.edu.univalle.puzzle.ui.pantallas.amigos.TituloSeccion

/**
 * Pantalla 17 · VS · Mis duelos (T-37, RF-24): desafíos recibidos con «Aceptar», los enviados que
 * esperan respuesta y el historial. Tocar un recibido abre su detalle (15).
 */
@Composable
fun PantallaMisDuelos(
    alNuevoDuelo: () -> Unit,
    alRivalAlAzar: () -> Unit = {},
    alVerDesafio: (dueloId: String) -> Unit,
    alAbrirSala: (dueloId: String) -> Unit,
    alVolver: () -> Unit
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
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        EncabezadoAcceso("Mis duelos", "Desafíos en vivo", alVolver)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PestanaDuelos.entries.forEach { p ->
                val titulo = if (p == PestanaDuelos.DESAFIOS) "${p.titulo} (${e.totalDesafios})" else p.titulo
                FilterChip(selected = p == e.pestana, onClick = { vm.elegirPestana(p) }, label = { Text(titulo) })
            }
        }
        if (e.cargando) {
            Box(Modifier.fillMaxWidth().padding(40.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        } else if (e.pestana == PestanaDuelos.DESAFIOS) {
            TituloSeccion("Recibidos")
            if (e.lista.recibidos.isEmpty()) Vacio("No tienes desafíos por responder.")
            e.lista.recibidos.forEach { d ->
                FilaDuelo(
                    d, e,
                    detalle = "Te retó · En vivo · ${d.dificultad}×${d.dificultad}",
                    extra = "Expira en ${Desafios.formatoRestante(Desafios.restanteMs(d, e.ahoraMs))} · Límite ${Desafios.limite(d.dificultad)}",
                    alTocar = { alVerDesafio(d.id) }
                ) {
                    Button(onClick = { vm.aceptar(d) }) { Text("Aceptar") }
                }
            }
            TituloSeccion("Enviados")
            if (e.lista.enviados.isEmpty()) Vacio("No tienes desafíos enviados.")
            e.lista.enviados.forEach { d ->
                val esperando = d.estado == EstadoDuelo.ESPERANDO
                FilaDuelo(
                    d, e,
                    detalle = "${d.dificultad}×${d.dificultad} · ${if (esperando) "Esperando respuesta" else "Rechazó tu desafío"}",
                    extra = if (esperando) "Expira en ${Desafios.formatoRestante(Desafios.restanteMs(d, e.ahoraMs))}" else null,
                    alTocar = { if (esperando) alAbrirSala(d.id) }
                ) {
                    if (!esperando) Text("Rechazado", color = RojoTexto, fontWeight = FontWeight.Bold)
                }
            }
            TarjetaDuelo {
                Text("Los desafíos llegan con la app abierta", fontWeight = FontWeight.Bold)
                Text(
                    "Expiran a los 2 min si nadie responde.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            if (e.lista.historial.isEmpty()) Vacio("Aún no has terminado ningún duelo.")
            e.lista.historial.forEach { d ->
                val (texto, color) = when (d.ganador) {
                    e.miUid -> "Ganaste" to VerdeTexto
                    ReglasDuelo.EMPATE -> "Empate" to NaranjaTexto
                    else -> "Perdiste" to RojoTexto
                }
                FilaDuelo(d, e, detalle = "${d.dificultad}×${d.dificultad} · ${Desafios.etiqueta(d.dificultad)}", extra = null, alTocar = {}) {
                    Text(texto, color = color, fontWeight = FontWeight.Bold)
                }
            }
        }
        BotonPrincipal("⚔ Nuevo duelo", habilitado = true, alPulsar = alNuevoDuelo)
        // T-44 (RF-32): duelo contra un jugador al azar de la misma dificultad.
        OutlinedButton(
            onClick = alRivalAlAzar,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().height(52.dp)
        ) { Text("🎲 Rival al azar", fontWeight = FontWeight.SemiBold) }
    }
}

@Composable
private fun Vacio(texto: String) {
    Text(texto, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun FilaDuelo(
    d: Duelo,
    e: EstadoMisDuelos,
    detalle: String,
    extra: String?,
    alTocar: () -> Unit,
    accion: @Composable () -> Unit
) {
    val rival = e.rival(d)
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color.White)
            .clickable(role = Role.Button, onClick = alTocar).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        AvatarDuelo(rival, 40.dp)
        Column(Modifier.weight(1f)) {
            Text(rival?.nombre ?: "Jugador", fontWeight = FontWeight.SemiBold)
            Text(detalle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            extra?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = NaranjaTexto) }
        }
        accion()
    }
}

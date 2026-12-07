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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import co.edu.univalle.puzzle.ui.acceso.BotonSecundario
import co.edu.univalle.puzzle.ui.acceso.EncabezadoAcceso

/**
 * Pantalla 16 · VS · Sala de espera (T-36, RF-24). El retador espera la respuesta con la cuenta de
 * 2 minutos y puede cancelar. Si el desafío se rechaza, se cancela o vence, se ve «Desafío cancelado».
 */
@Composable
fun PantallaSalaDuelo(dueloId: String, alSalir: () -> Unit) {
    val context = LocalContext.current
    val vm: SalaDueloViewModel = viewModel(key = "sala-$dueloId", factory = SalaDueloViewModel.fabrica(dueloId, fuenteDuelos(context)))
    val e by vm.estado.collectAsStateWithLifecycle()
    val duelo = e.duelo

    val salir = {
        vm.cancelar()
        alSalir()
    }
    BackHandler(onBack = salir)

    if (e.cancelado != null) {
        AlertDialog(
            onDismissRequest = alSalir,
            title = { Text("Desafío cancelado") },
            text = { Text(e.cancelado!!) },
            confirmButton = { TextButton(onClick = alSalir) { Text("Volver a Mis duelos") } }
        )
    }

    Column(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).systemBarsPadding()
            .verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        EncabezadoAcceso("Sala de espera", duelo?.let { "Duelo en vivo · ${Desafios.etiqueta(it.dificultad)}" }, salir)
        if (duelo == null) {
            Box(Modifier.fillMaxWidth().padding(40.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            return@Column
        }
        val nombre = e.rival?.nombre?.substringBefore(' ')?.ifBlank { null } ?: "tu rival"
        val esperando = duelo.estado == EstadoDuelo.ESPERANDO
        Jugador(null, "Tú", "Conectado", "Listo ✓", VerdeDuelo)
        Jugador(
            e.rival, e.rival?.nombre ?: "Rival",
            if (esperando) "Invitación enviada…" else "Conectado",
            if (esperando) "Esperando" else "Listo ✓",
            if (esperando) NaranjaDuelo else VerdeDuelo
        )
        if (esperando && e.soyRetador) {
            TarjetaDuelo {
                Text("Esperando a que $nombre acepte", fontWeight = FontWeight.Bold)
                Text(
                    "El desafío expira si $nombre no responde en ${Desafios.formatoRestante(e.restanteMs)}.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            Text(
                "Preparando la partida…",
                textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth()
            )
        }
        BotonSecundario(if (e.soyRetador) "Cancelar desafío" else "Salir de la sala", salir)
    }
}

@Composable
private fun Jugador(jugador: JugadorEncontrado?, nombre: String, detalle: String, estado: String, color: Color) {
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

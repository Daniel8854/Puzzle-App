package co.edu.univalle.puzzle.ui.pantallas.duelo

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import co.edu.univalle.puzzle.dominio.amigos.JugadorEncontrado
import co.edu.univalle.puzzle.dominio.duelo.Desafios
import co.edu.univalle.puzzle.dominio.duelo.NoDisponible
import co.edu.univalle.puzzle.ui.acceso.BotonPrincipal
import co.edu.univalle.puzzle.ui.acceso.BotonSecundario

/**
 * Pantallas 15 · VS · Desafío recibido y 15c · Desafío no disponible (T-37, RF-24, RF-25).
 * Solo se acepta o se rechaza; la imagen se revela al empezar.
 */
@Composable
fun PantallaDesafioRecibido(
    dueloId: String,
    alAbrirSala: (dueloId: String) -> Unit,
    alVolver: () -> Unit
) {
    val context = LocalContext.current
    val vm: DesafioRecibidoViewModel = viewModel(
        key = "desafio-$dueloId", factory = DesafioRecibidoViewModel.fabrica(dueloId, fuenteDuelos(context))
    )
    val e by vm.estado.collectAsStateWithLifecycle()

    LaunchedEffect(e.abrirSala, e.cerrar) {
        val sala = e.abrirSala
        if (sala != null) {
            vm.navegacionHecha()
            alAbrirSala(sala)
        } else if (e.cerrar) {
            vm.navegacionHecha()
            alVolver()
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
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("NUEVO DESAFÍO", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            TextButton(onClick = alVolver, modifier = Modifier.size(48.dp)) { androidx.compose.material3.Icon(co.edu.univalle.puzzle.ui.tema.Iconos.Cerrar, contentDescription = "Cerrar", tint = MaterialTheme.colorScheme.onSurface) }
        }
        val d = e.duelo
        if (d == null) {
            Box(Modifier.fillMaxWidth().padding(40.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            return@Column
        }
        val nombre = e.rival?.nombre?.substringBefore(' ')?.ifBlank { null } ?: "Tu amigo"
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            AvatarDuelo(e.rival, 64.dp)
            Text("VS", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            AvatarDuelo(miJugador(), 64.dp)
        }
        val noDisponible = e.noDisponible
        Text(
            if (noDisponible == null) "¡$nombre te desafió!" else noDisponible.titulo,
            style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center
        )
        Text("${e.rival?.nombre ?: nombre} · Tu amigo", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            when (noDisponible) {
                null -> "⏱ Expira en ${Desafios.formatoRestante(e.restanteMs)}"
                NoDisponible.EXPIRO -> Desafios.haceCuanto(e.expiroHaceMs)
                else -> "Ya no se puede aceptar"
            },
            color = if (noDisponible == null) naranjaTexto() else rojoTexto(), fontWeight = FontWeight.Bold
        )

        TarjetaDuelo {
            Text("Detalles del duelo", fontWeight = FontWeight.Bold)
            DetalleDuelo("Modalidad", "⚡ En vivo")
            DetalleDuelo("Dificultad", "${Desafios.etiqueta(d.dificultad)} · ${Desafios.piezas(d.dificultad)} piezas")
            DetalleDuelo("Imagen", "Se revela al empezar")
            DetalleDuelo("Límite", "${Desafios.limite(d.dificultad)} · sin pausa")
        }

        if (noDisponible == null) {
            val h = e.historial
            if (h.ultima != null) {
                TarjetaDuelo {
                    Text("Historial contra $nombre", fontWeight = FontWeight.Bold)
                    Text("Tú ${h.ganados} · $nombre ${h.perdidos} · Última: ${h.ultima}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            BotonPrincipal("Aceptar desafío", habilitado = true, cargando = e.respondiendo, alPulsar = vm::aceptar)
            BotonSecundario("Rechazar", vm::rechazar)
        } else {
            BotonPrincipal("Volver a Mis duelos", habilitado = true, alPulsar = alVolver)
        }
    }
}

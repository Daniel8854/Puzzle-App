package co.edu.univalle.puzzle.ui.pantallas.duelo

import android.content.ClipData
import android.content.ClipboardManager
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import co.edu.univalle.puzzle.dominio.amigos.JugadorEncontrado
import co.edu.univalle.puzzle.ui.acceso.BotonPrincipal
import co.edu.univalle.puzzle.ui.acceso.EncabezadoCompacto
import co.edu.univalle.puzzle.ui.pantallas.amigos.TituloSeccion

/**
 * Pantalla 07 · VS · Crear desafío (T-36, RF-23). Sin amigos muestra la 25b · Duelos sin amigos con
 * el código propio para compartirlo.
 */
@Composable
fun PantallaCrearDesafio(
    alEnviado: (dueloId: String) -> Unit,
    alAgregarAmigos: () -> Unit,
    alVolver: () -> Unit,
    amigoInicial: String? = null
) {
    val context = LocalContext.current
    val vm: CrearDesafioViewModel = viewModel(factory = CrearDesafioViewModel.fabrica(fuenteDuelos(context), amigoInicial))
    val e by vm.estado.collectAsStateWithLifecycle()

    LaunchedEffect(e.creado) {
        e.creado?.let {
            vm.navegacionHecha()
            alEnviado(it)
        }
    }
    LaunchedEffect(e.mensaje) {
        e.mensaje?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            vm.mensajeMostrado()
        }
    }

    val amigos = e.amigos
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).systemBarsPadding()) {
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            EncabezadoCompacto("Duelo VS", "Reta a un amigo al mismo puzzle", "⚔️")
            when {
                amigos == null -> Box(Modifier.fillMaxWidth().padding(40.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                amigos.isEmpty() -> SinAmigos(e.miCodigo, alAgregarAmigos)
                else -> ConAmigos(e, amigos, vm)
            }
        }
        // «Enviar desafío» queda fijo abajo: se ve aunque la lista de amigos sea larga.
        if (!amigos.isNullOrEmpty()) {
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) { EnviarDesafio(e, vm) }
        }
    }
}

@Composable
private fun ConAmigos(e: EstadoCrearDesafio, amigos: List<JugadorEncontrado>, vm: CrearDesafioViewModel) {
    TituloSeccion("Amigos")
    amigos.forEach { amigo ->
        val elegido = amigo.uid == e.elegido
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surface)
                .then(if (elegido) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(16.dp)) else Modifier)
                .clickable(role = Role.RadioButton) { vm.elegir(amigo.uid) }
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AvatarDuelo(amigo, 40.dp)
            Text(amigo.nombre, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            if (elegido) {
                Box(Modifier.size(24.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary), contentAlignment = Alignment.Center) {
                    Text("✓", color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
    TituloSeccion("Dificultad")
    ChipsDificultad(e.dificultad, vm::cambiarDificultad)
    TarjetaDuelo {
        Text("¿Cómo se gana?", fontWeight = FontWeight.Bold)
        Text(
            "Mismo tablero y una imagen al azar para los dos. Gana quien lo complete; si ambos lo hacen, gana el de más puntos.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** Botón de enviar con su aviso: a quién se reta y cuánto tiempo tiene para aceptar. */
@Composable
private fun EnviarDesafio(e: EstadoCrearDesafio, vm: CrearDesafioViewModel) {
    val nombre = e.amigoElegido?.nombre?.substringBefore(' ').orEmpty()
    if (e.activo != null) {
        Text(
            "Ya tienes un duelo en curso. Termínalo para retar a alguien más.",
            color = rojoTexto(), style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
    BotonPrincipal("Enviar desafío a $nombre", habilitado = e.puedeEnviar, cargando = e.enviando, alPulsar = vm::enviar)
    Text(
        "$nombre tiene 2 min para aceptar dentro de la app",
        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()
    )
}

/** 25b · Duelos sin amigos. */
@Composable
private fun SinAmigos(codigo: String?, alAgregarAmigos: () -> Unit) {
    val context = LocalContext.current
    Column(Modifier.fillMaxWidth().padding(top = 24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        AvatarDuelo(null, 72.dp)
        Text("Todavía no tienes rivales", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text(
            "Agrega amigos con su código para retarlos a un duelo en vivo.",
            textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
    if (codigo != null) {
        TarjetaDuelo {
            Text("Tu código", color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(codigo, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                TextButton(onClick = {
                    context.getSystemService(ClipboardManager::class.java)
                        ?.setPrimaryClip(ClipData.newPlainText("Código de amigo", codigo))
                    Toast.makeText(context, "Código copiado", Toast.LENGTH_SHORT).show()
                }) { Text("Copiar") }
            }
        }
    }
    BotonPrincipal("+ Agregar amigos", habilitado = true, alPulsar = alAgregarAmigos)
}

package co.edu.univalle.puzzle.ui.pantallas.amigos

import co.edu.univalle.puzzle.ui.tema.EmojiSobrio
import co.edu.univalle.puzzle.ui.tema.Iconos
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import co.edu.univalle.puzzle.ui.acceso.BotonPrincipal
import co.edu.univalle.puzzle.ui.acceso.EncabezadoCompacto
import co.edu.univalle.puzzle.ui.tema.Aparece
import co.edu.univalle.puzzle.ui.tema.AvatarIlustrado
import co.edu.univalle.puzzle.ui.tema.MoradoVivo
import co.edu.univalle.puzzle.ui.tema.Rosa
import co.edu.univalle.puzzle.ui.tema.flota
import co.edu.univalle.puzzle.ui.tema.toqueVivo

/**
 * Pantalla 18b · Mis amigos (T-53): la lista de amigos aceptados. Las solicitudes recibidas se
 * responden en la 18 · Agregar amigo. Los datos están en [MisAmigosViewModel].
 */
@Composable
fun PantallaMisAmigos(
    alAgregar: () -> Unit,
    alAbrirAmigo: (uid: String) -> Unit,
    alRetar: (uid: String) -> Unit,
    /** Se llegó desde «Retar a un amigo»: el encabezado pregunta a quién. */
    retando: Boolean = false,
    vm: MisAmigosViewModel = viewModel(factory = MisAmigosViewModel.fabrica())
) {
    val context = LocalContext.current
    val estado by vm.estado.collectAsStateWithLifecycle()
    val amigos = estado.amigos

    LaunchedEffect(estado.mensaje) {
        estado.mensaje?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            vm.mensajeMostrado()
        }
    }

    Column(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).systemBarsPadding()
            .verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (retando) EncabezadoCompacto("¿A quién retas?", "Toca Retar o abre su perfil", "⚔️")
        else EncabezadoCompacto("Mis amigos", if (amigos.size == 1) "1 amigo" else "${amigos.size} amigos", "👥")
        if (estado.solicitudes.isNotEmpty()) AvisoSolicitudes(estado.solicitudes.size, alAgregar)
        if (amigos.isEmpty()) SinAmigos()
        else {
            TituloSeccion("Tu equipo", amigos.size)
            amigos.forEachIndexed { i, amigo ->
                FilaJugador(amigo, if (retando) "Toca para ver su perfil" else "Toca para ver su perfil y retarlo", orden = i, alTocar = { alAbrirAmigo(amigo.uid) }) {
                    BotonFila("Retar", Rosa) { alRetar(amigo.uid) }
                }
            }
        }
        BotonPrincipal("+ Agregar amigo", habilitado = true, alPulsar = alAgregar)
    }
}

/** Tarjeta que invita a responder y lleva directo a las solicitudes. */
@Composable
private fun AvisoSolicitudes(n: Int, alAbrir: () -> Unit) {
    Aparece(150, Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().toqueVivo(alAbrir).clip(RoundedCornerShape(20.dp))
                .background(Brush.horizontalGradient(listOf(Rosa, MoradoVivo))).padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            EmojiSobrio("🔔", 26.sp)
            Column(Modifier.weight(1f)) {
                Text(
                    if (n == 1) "Tienes 1 solicitud nueva" else "Tienes $n solicitudes nuevas",
                    color = Color.White, fontWeight = FontWeight.ExtraBold
                )
                Text("Toca para responder", color = Color.White.copy(alpha = 0.92f), style = MaterialTheme.typography.bodySmall)
            }
            Icon(Iconos.Siguiente, null, tint = Color.White)
        }
    }
}

/** Sin amigos todavía: tres personajes que saltan invitan a agregar el primero. */
@Composable
private fun SinAmigos() {
    Column(
        Modifier.fillMaxWidth().padding(vertical = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(Modifier.height(88.dp).padding(top = 8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy((-14).dp), verticalAlignment = Alignment.CenterVertically) {
                listOf(1 to 2200, 4 to 1800, 5 to 2600).forEach { (avatar, ms) ->
                    Box(Modifier.flota(8.dp, ms)) { AvatarIlustrado(avatar, 72.dp) }
                }
            }
        }
        Text("Aún no tienes amigos", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
        Text(
            "Pasa tu código a un amigo o escribe el suyo, y reta a todos a un duelo.",
            textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

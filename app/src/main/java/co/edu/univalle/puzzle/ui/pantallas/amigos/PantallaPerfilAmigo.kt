package co.edu.univalle.puzzle.ui.pantallas.amigos

import co.edu.univalle.puzzle.ui.tema.EmojiSobrio
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import co.edu.univalle.puzzle.dominio.amigos.JugadorEncontrado
import co.edu.univalle.puzzle.dominio.duelo.CaraACara
import co.edu.univalle.puzzle.ui.acceso.BotonPrincipal
import co.edu.univalle.puzzle.ui.pantallas.duelo.fuenteDuelos
import co.edu.univalle.puzzle.ui.tema.Aparece
import co.edu.univalle.puzzle.ui.tema.CabeceraDegradada
import co.edu.univalle.puzzle.ui.tema.NaranjaModo
import co.edu.univalle.puzzle.ui.tema.Rosa
import co.edu.univalle.puzzle.ui.tema.TurquesaVivo
import co.edu.univalle.puzzle.ui.tema.contarHasta
import co.edu.univalle.puzzle.ui.tema.ondas

/**
 * Perfil de un amigo: su avatar o foto grande con ondas, el cara a cara de los duelos que han jugado
 * y el botón para retarlo, que lleva directo a crear el desafío con él ya elegido.
 */
@Composable
fun PantallaPerfilAmigo(uid: String, alRetar: (String) -> Unit) {
    val context = LocalContext.current
    val fuente = remember { fuenteDuelos(context) }
    var amigo by remember { mutableStateOf<JugadorEncontrado?>(null) }
    var cargado by remember { mutableStateOf(false) }
    var cara by remember { mutableStateOf(CaraACara()) }

    LaunchedEffect(uid) {
        fuente.amigos().collect { lista ->
            amigo = lista.firstOrNull { it.uid == uid }
            cargado = true
        }
    }
    LaunchedEffect(uid) {
        fuente.duelos().collect { duelos ->
            val yo = fuente.miUid() ?: return@collect
            cara = CaraACara.entre(duelos, yo, uid)
        }
    }

    val a = amigo
    when {
        !cargado -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        a == null -> Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
            Text("Este jugador ya no está en tu lista de amigos.", textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        else -> Contenido(a, cara, alRetar)
    }
}

@Composable
private fun Contenido(a: JugadorEncontrado, cara: CaraACara, alRetar: (String) -> Unit) {
    val primero = a.nombre.substringBefore(' ')
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).verticalScroll(rememberScrollState())) {
        CabeceraDegradada {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Spacer(Modifier.height(12.dp))
                Box(Modifier.padding(26.dp).ondas(Color.White), contentAlignment = Alignment.Center) {
                    AvatarJugador(a, 104.dp)
                }
                Text(a.nombre, color = Color.White, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(8.dp))
                Text(
                    "Amigo",
                    Modifier.clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = 0.22f)).padding(horizontal = 14.dp, vertical = 6.dp),
                    color = Color.White, fontWeight = FontWeight.Bold
                )
            }
        }
        Column(
            Modifier.fillMaxWidth().navigationBarsPadding().padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            TituloSeccion("Cara a cara")
            Aparece(100, Modifier.fillMaxWidth()) {
                if (cara.total == 0) SinDuelos(primero) else Marcador(cara)
            }
            Aparece(250, Modifier.fillMaxWidth()) {
                BotonPrincipal("Retar a $primero", habilitado = true) { alRetar(a.uid) }
            }
            Text(
                "Mismo tablero para los dos. Tiene 2 min para aceptar dentro de la app.",
                Modifier.fillMaxWidth(), textAlign = TextAlign.Center,
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SinDuelos(nombre: String) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)).padding(18.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        EmojiSobrio("🥊", 34.sp)
        Column {
            Text("Aún no se han medido", fontWeight = FontWeight.ExtraBold)
            Text("Reta a $nombre y abre el marcador.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun Marcador(cara: CaraACara) {
    val forma = RoundedCornerShape(20.dp)
    Row(
        Modifier.fillMaxWidth().clip(forma).background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outline, forma).padding(vertical = 18.dp),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        Cifra("Ganaste", cara.ganados, TurquesaVivo)
        Cifra("Empates", cara.empates, NaranjaModo)
        Cifra("Perdiste", cara.perdidos, Rosa)
    }
}

@Composable
private fun RowScope.Cifra(titulo: String, valor: Int, color: Color) {
    val n = contarHasta(valor)
    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("$n", color = color, fontSize = 38.sp, fontWeight = FontWeight.Black)
        Text(titulo, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

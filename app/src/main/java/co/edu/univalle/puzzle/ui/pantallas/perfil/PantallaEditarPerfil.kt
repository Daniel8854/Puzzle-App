package co.edu.univalle.puzzle.ui.pantallas.perfil

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Icon
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import co.edu.univalle.puzzle.ui.acceso.AvisoError
import co.edu.univalle.puzzle.ui.acceso.BotonPrincipal
import co.edu.univalle.puzzle.ui.acceso.CampoAcceso
import co.edu.univalle.puzzle.ui.tema.AvatarIlustrado
import co.edu.univalle.puzzle.ui.tema.Iconos
import co.edu.univalle.puzzle.ui.tema.OpcionAvatar
import co.edu.univalle.puzzle.ui.tema.TotalAvatares
import co.edu.univalle.puzzle.ui.acceso.EncabezadoCompacto

/** Editar perfil (T-58, RF-48): nombre y avatar (personaje o foto propia). */
@Composable
fun PantallaEditarPerfil(alGuardar: () -> Unit, alVolver: () -> Unit) {
    val context = LocalContext.current
    val vm: EditarPerfilViewModel = viewModel(key = "editar_perfil", factory = EditarPerfilViewModel.fabrica(context))
    val e by vm.estado.collectAsStateWithLifecycle()
    LaunchedEffect(e.guardado) { if (e.guardado) alGuardar() }
    val galeria = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) vm.usarFoto(MiniaturaFoto.desdeUri(context, uri))
    }
    Column(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).systemBarsPadding()
            .verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        EncabezadoCompacto("Editar perfil", "Nombre y avatar", "🎨")
        if (e.cargando) {
            Box(Modifier.fillMaxWidth().padding(40.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            return@Column
        }
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            AvatarPerfil(e.avatar, e.foto, 104.dp)
            OutlinedButton(
                onClick = { galeria.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Icon(Iconos.Fotos, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(if (e.foto == null) "Elegir una foto de la galería" else "Cambiar foto")
            }
            if (e.foto != null) TextButton(onClick = vm::quitarFoto) { Text("Quitar foto") }
            Text(
                "Tu foto la verán tus amigos, el ranking y tus rivales. Si no pones una, verán tu personaje.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
        Text("O elige un personaje", fontWeight = FontWeight.Bold)
        // Dos filas de 4: cada avatar mide 56 dp (RNF-20) y caben en pantallas de 4,7" (RNF-07).
        (0 until TotalAvatares).chunked(4).forEach { fila ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                fila.forEach { i ->
                    OpcionAvatar(i, e.foto == null && e.avatar == i, MaterialTheme.colorScheme.primary) { vm.elegirAvatar(i) }
                }
            }
        }
        CampoAcceso(
            etiqueta = "Nombre de jugador",
            valor = e.nombre,
            alCambiar = vm::cambiarNombre,
            ayuda = "De 3 a 20 caracteres. Tus amigos y el ranking verán el nombre nuevo.",
            error = e.errorNombre
        )
        e.error?.let { AvisoError(it) }
        BotonPrincipal("Guardar", habilitado = e.hayCambios && !e.guardando, cargando = e.guardando, alPulsar = vm::guardar)
    }
}

/** Avatar del perfil: la foto propia si la hay, o el personaje elegido. */
@Composable
fun AvatarPerfil(avatar: Int, foto: String?, tamano: Dp) {
    val imagen = remember(foto) { foto?.let(MiniaturaFoto::imagen) }
    if (imagen != null) {
        Image(
            imagen, contentDescription = "Foto de perfil",
            modifier = Modifier.size(tamano).clip(CircleShape), contentScale = ContentScale.Crop
        )
    } else AvatarIlustrado(avatar, tamano)
}

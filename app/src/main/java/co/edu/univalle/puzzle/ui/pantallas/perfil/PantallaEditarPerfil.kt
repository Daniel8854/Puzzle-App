package co.edu.univalle.puzzle.ui.pantallas.perfil

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import co.edu.univalle.puzzle.ui.acceso.AvisoError
import co.edu.univalle.puzzle.ui.acceso.BotonPrincipal
import co.edu.univalle.puzzle.ui.acceso.CampoAcceso
import co.edu.univalle.puzzle.ui.acceso.ColoresAvatar
import co.edu.univalle.puzzle.ui.acceso.EncabezadoAcceso

/** Editar perfil (T-58, RF-48): nombre y avatar (color predefinido o foto propia). */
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
        EncabezadoAcceso("Editar perfil", "Nombre y avatar", alVolver)
        if (e.cargando) {
            Box(Modifier.fillMaxWidth().padding(40.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            return@Column
        }
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            AvatarPerfil(e.nombre, e.avatar, e.foto, 96.dp)
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = {
                    galeria.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }) { Text(if (e.foto == null) "Usar una foto" else "Cambiar foto") }
                if (e.foto != null) TextButton(onClick = vm::quitarFoto) { Text("Quitar foto") }
            }
        }
        Text("O elige un color", fontWeight = FontWeight.Bold)
        // Dos filas de 4: cada color mide 44 dp (RNF-20) y caben en pantallas de 4,7" (RNF-07).
        ColoresAvatar.withIndex().chunked(4).forEach { fila ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                fila.forEach { (i, color) ->
                    val elegido = e.foto == null && e.avatar == i
                    Box(
                        Modifier.size(44.dp).clip(CircleShape).background(color)
                            .then(if (elegido) Modifier.border(3.dp, MaterialTheme.colorScheme.onBackground, CircleShape) else Modifier)
                            .clickable(role = Role.RadioButton) { vm.elegirAvatar(i) }
                            .semantics { contentDescription = "Color ${i + 1}"; selected = elegido }
                    )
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

/** Avatar del perfil: la foto propia si la hay, o el color con la inicial. */
@Composable
fun AvatarPerfil(nombre: String, avatar: Int, foto: String?, tamano: Dp) {
    val imagen = remember(foto) { foto?.let(MiniaturaFoto::imagen) }
    if (imagen != null) {
        Image(
            imagen, contentDescription = "Foto de perfil",
            modifier = Modifier.size(tamano).clip(CircleShape), contentScale = ContentScale.Crop
        )
    } else {
        Box(
            Modifier.size(tamano).clip(CircleShape).background(ColoresAvatar[avatar.mod(ColoresAvatar.size)]),
            contentAlignment = Alignment.Center
        ) {
            Text(
                nombre.firstOrNull()?.uppercase() ?: "?", color = Color.White, fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.headlineMedium
            )
        }
    }
}

package co.edu.univalle.puzzle.ui.pantallas.fotos

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import co.edu.univalle.puzzle.ui.pantallas.BarraSuperior
import co.edu.univalle.puzzle.ui.tema.PuzzleTheme

/**
 * Agregar foto: un solo paso. La galería usa el selector del sistema (no pide permiso) y la cámara
 * pide su permiso solo cuando el jugador toca «Tomar foto».
 */
@Composable
fun PantallaNuevaFoto(
    alFotoGuardada: (fotoId: Long) -> Unit,
    alVolver: () -> Unit,
    vm: NuevaFotoViewModel = viewModel(factory = NuevaFotoViewModel.fabrica(LocalContext.current))
) {
    val context = LocalContext.current
    val estado by vm.estado.collectAsStateWithLifecycle()
    var uriCamara by rememberSaveable { mutableStateOf<Uri?>(null) }
    var camaraSinPermiso by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(estado.fotoGuardada) {
        estado.fotoGuardada?.let {
            vm.navegacionHecha()
            alFotoGuardada(it)
        }
    }

    val galeria = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        vm.fotoElegida(uri?.toString())
    }
    val camara = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        if (ok) vm.fotoElegida(uriCamara?.toString())
    }
    fun abrirCamara() {
        val uri = vm.nuevoArchivoCamara()
        uriCamara = uri
        camara.launch(uri)
    }
    val pedirCamara = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        camaraSinPermiso = !ok
        if (ok) abrirCamara()
    }

    ContenidoNuevaFoto(
        guardando = estado.guardando,
        error = estado.error,
        camaraSinPermiso = camaraSinPermiso,
        alElegirGaleria = {
            galeria.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        },
        alTomarFoto = {
            val concedido = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
            if (concedido) abrirCamara() else pedirCamara.launch(Manifest.permission.CAMERA)
        },
        alAbrirAjustes = { context.startActivity(intentAjustes(context)) },
        alVolver = alVolver
    )
}

@Composable
fun ContenidoNuevaFoto(
    guardando: Boolean,
    error: String?,
    camaraSinPermiso: Boolean,
    alElegirGaleria: () -> Unit,
    alTomarFoto: () -> Unit,
    alAbrirAjustes: () -> Unit,
    alVolver: () -> Unit
) {
    Scaffold(topBar = { BarraSuperior("Agregar foto", alVolver) }) { relleno ->
        Column(
            Modifier.fillMaxSize().padding(relleno).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically)
        ) {
            if (guardando) {
                CircularProgressIndicator(Modifier.size(48.dp))
                Text("Preparando tu foto…")
            } else {
                co.edu.univalle.puzzle.ui.tema.InsigniaIcono(
                    co.edu.univalle.puzzle.ui.tema.Iconos.Fotos, MaterialTheme.colorScheme.primaryContainer,
                    MaterialTheme.colorScheme.primary, tamano = 88.dp
                )
                Text("¿De dónde sacamos la foto?", style = MaterialTheme.typography.titleLarge)
                Text(
                    "Tus fotos son privadas: solo tú las ves y se quedan en este teléfono. " +
                        "Se guarda una copia reducida (máximo 1080×1080 px) para jugar sin conexión.",
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                val forma = RoundedCornerShape(14.dp)
                Button(onClick = alElegirGaleria, shape = forma, modifier = Modifier.fillMaxWidth().height(52.dp)) {
                    Text("Elegir de la galería")
                }
                OutlinedButton(onClick = alTomarFoto, shape = forma, modifier = Modifier.fillMaxWidth().height(52.dp)) {
                    Text("Tomar foto")
                }
                if (camaraSinPermiso) {
                    Text(
                        "Sin permiso para usar la cámara. Puedes activarlo en los ajustes del teléfono o elegir una foto de la galería.",
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    TextButton(onClick = alAbrirAjustes, modifier = Modifier.height(48.dp)) { Text("Abrir ajustes") }
                }
                error?.let { Text(it, color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center) }
            }
        }
    }
}

private fun intentAjustes(context: Context) =
    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

@Preview(showBackground = true, widthDp = 360, heightDp = 760)
@Composable
private fun VistaNuevaFoto() = PuzzleTheme { ContenidoNuevaFoto(false, null, false, {}, {}, {}, {}) }

@Preview(showBackground = true, widthDp = 360, heightDp = 760, name = "Cámara sin permiso")
@Composable
private fun VistaNuevaFotoSinCamara() = PuzzleTheme { ContenidoNuevaFoto(false, null, true, {}, {}, {}, {}) }

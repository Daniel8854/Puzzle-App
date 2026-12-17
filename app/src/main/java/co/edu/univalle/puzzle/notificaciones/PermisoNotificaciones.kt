package co.edu.univalle.puzzle.notificaciones

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import co.edu.univalle.puzzle.ui.tema.DialogoPuzzly
import co.edu.univalle.puzzle.ui.tema.Iconos

/** Cuántas veces se explica el permiso: igual que Android, que deja de preguntar tras dos negativas. */
private const val MAXIMO_AVISOS = 2

private fun veces(context: Context) =
    context.getSharedPreferences("permisos", Context.MODE_PRIVATE).getInt("notificaciones_explicado", 0)

private fun sumarVez(context: Context) {
    val prefs = context.getSharedPreferences("permisos", Context.MODE_PRIVATE)
    prefs.edit().putInt("notificaciones_explicado", prefs.getInt("notificaciones_explicado", 0) + 1).apply()
}

/**
 * En Android 13 o más explica para qué sirven los avisos con un cuadro de Puzzly y, solo si el
 * jugador toca «Activar», sale el cuadro del sistema (T-62). Con «Ahora no» no se gasta el permiso
 * y se vuelve a preguntar la próxima vez (hasta [MAXIMO_AVISOS]); si lo niega la app sigue sin avisos.
 */
@Composable
fun PedirPermisoNotificaciones() {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
    val context = LocalContext.current
    val lanzador = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    var explicar by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        val concedido = ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        if (!concedido && veces(context) < MAXIMO_AVISOS) explicar = true
    }
    if (explicar) {
        DialogoPuzzly(
            titulo = "Activa los avisos",
            mensaje = "Te avisamos cuando un amigo te agrega, te reta a un duelo o termina una partida contra ti. Nada de spam.",
            icono = Iconos.Campana,
            textoConfirmar = "Activar avisos",
            alConfirmar = {
                explicar = false
                sumarVez(context)
                lanzador.launch(Manifest.permission.POST_NOTIFICATIONS)
            },
            textoCancelar = "Ahora no",
            alCancelar = {
                explicar = false
                sumarVez(context)
            }
        )
    }
}

package co.edu.univalle.puzzle.ui.juego

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import co.edu.univalle.puzzle.datos.catalogo.Sonidos
import co.edu.univalle.puzzle.datos.local.Preferencias

/** Sonidos y vibración del juego; cada uno respeta su interruptor de Configuración (RF-49). */
class EfectosJuego internal constructor(
    private val sonidos: Sonidos,
    private val vibracion: HapticFeedback,
    private val ajustes: State<Preferencias>
) {
    fun mover() {
        sonidos.reproducir(Sonidos.Tipo.MOVER, ajustes.value.sonidos)
        if (ajustes.value.vibracion) vibracion.performHapticFeedback(HapticFeedbackType.LongPress)
    }

    /** Se tocó una pieza que no se puede mover. */
    fun error() = sonidos.reproducir(Sonidos.Tipo.ERROR, ajustes.value.sonidos)

    fun victoria() = sonidos.reproducir(Sonidos.Tipo.VICTORIA, ajustes.value.sonidos)
}

/** Crea los efectos de la pantalla (las opciones de sonido y vibración las da el ViewModel) y libera los sonidos al salir de ella. */
@Composable
fun rememberEfectos(): EfectosJuego {
    val context = LocalContext.current.applicationContext
    val sonidos = remember { Sonidos(context) }
    DisposableEffect(sonidos) { onDispose { sonidos.liberar() } }
    val vm: AjustesJuegoViewModel = viewModel(key = "ajustes_juego", factory = AjustesJuegoViewModel.fabrica(context))
    val ajustes = vm.preferencias.collectAsStateWithLifecycle()
    val vibracion = LocalHapticFeedback.current
    return remember(sonidos, vibracion, ajustes) { EfectosJuego(sonidos, vibracion, ajustes) }
}

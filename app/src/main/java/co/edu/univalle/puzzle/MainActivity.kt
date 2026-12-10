package co.edu.univalle.puzzle

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.lifecycle.lifecycleScope
import co.edu.univalle.puzzle.datos.cuenta.ServicioCuentaFirebase
import co.edu.univalle.puzzle.datos.local.SesionLocal
import co.edu.univalle.puzzle.datos.nube.Nube
import co.edu.univalle.puzzle.datos.ranking.SincronizadorResultados
import co.edu.univalle.puzzle.notificaciones.AvisosEnVivo
import co.edu.univalle.puzzle.notificaciones.Notificaciones
import co.edu.univalle.puzzle.ui.navegacion.NavegacionPuzzle
import co.edu.univalle.puzzle.ui.tema.PuzzleTheme
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    /** Pantalla que pidió abrir una notificación (T-62). */
    private val rutaPendiente = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        Notificaciones.crearCanal(this)
        // Si el sistema mató la app en segundo plano, la cuenta de Firebase sigue abierta pero la
        // sesión local vuelve a «invitado»: se restaura antes de dibujar cualquier pantalla.
        ServicioCuentaFirebase(applicationContext).haySesion()
        rutaPendiente.value = Notificaciones.rutaSegura(intent?.getStringExtra(Notificaciones.EXTRA_RUTA))
        escucharAvisos()
        setContent {
            PuzzleTheme {
                // Fondo del tema detrás de todas las pantallas: en modo oscuro nunca se asoma el blanco.
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    NavegacionPuzzle(
                        rutaPendiente = rutaPendiente.value,
                        alAbrirRuta = { rutaPendiente.value = null }
                    )
                }
            }
        }
    }

    /** Mientras haya una cuenta con sesión se escuchan sus avisos (T-62); el invitado no recibe. */
    private fun escucharAvisos() {
        if (!Nube.disponible(this)) return
        SincronizadorResultados.alVolverLaConexion(applicationContext)
        val avisos = AvisosEnVivo(this)
        lifecycleScope.launch {
            SesionLocal.cuentaId.collectLatest { cuenta ->
                // Al iniciar sesión se suben las partidas jugadas sin conexión (T-35).
                if (cuenta != SesionLocal.INVITADO) SincronizadorResultados.pedir(applicationContext)
                if (cuenta != SesionLocal.INVITADO) avisos.escuchar(cuenta)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        rutaPendiente.value = Notificaciones.rutaSegura(intent.getStringExtra(Notificaciones.EXTRA_RUTA))
    }
}

package co.edu.univalle.puzzle.ui.navegacion

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import co.edu.univalle.puzzle.datos.local.ModoInvitado
import co.edu.univalle.puzzle.datos.local.SesionLocal
import co.edu.univalle.puzzle.datos.nube.Nube
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/**
 * Lo que la navegación necesita saber de la sesión: si es invitado, si falta completar el perfil
 * y si hay nube. Así la navegación no toca los datos directamente.
 */
class SesionViewModel(
    private val perfilIncompleto: () -> Boolean,
    private val hayNube: () -> Boolean,
    private val entrarComoInvitado: () -> Unit,
    cuentaId: StateFlow<String> = SesionLocal.cuentaId
) : ViewModel() {
    val esInvitado: StateFlow<Boolean> = cuentaId
        .map { it == SesionLocal.INVITADO }
        .stateIn(viewModelScope, SharingStarted.Eagerly, cuentaId.value == SesionLocal.INVITADO)

    /** Quien entró con Google por primera vez aún debe completar su perfil (T-16). */
    val perfilPendiente: Boolean get() = perfilIncompleto()

    val nubeDisponible: Boolean get() = hayNube()

    /** «Jugar como invitado»: usa los datos locales y se recuerda para la próxima vez que se abra la app. */
    fun jugarComoInvitado() = entrarComoInvitado()

    companion object {
        fun fabrica(context: Context, perfilIncompleto: () -> Boolean): ViewModelProvider.Factory = viewModelFactory {
            val app = context.applicationContext
            initializer {
                SesionViewModel(
                    perfilIncompleto = perfilIncompleto,
                    hayNube = { Nube.disponible(app) },
                    entrarComoInvitado = {
                        SesionLocal.usarInvitado()
                        ModoInvitado.fijar(app, true)
                    }
                )
            }
        }
    }
}

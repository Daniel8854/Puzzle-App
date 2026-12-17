package co.edu.univalle.puzzle.ui.juego

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import co.edu.univalle.puzzle.datos.local.Preferencias
import co.edu.univalle.puzzle.datos.local.RepositorioPreferencias
import co.edu.univalle.puzzle.datos.local.SesionLocal
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

/** Las opciones de Configuración que cambian el juego (sonido y vibración, RF-49), listas para la pantalla. */
class AjustesJuegoViewModel(ajustes: Flow<Preferencias>) : ViewModel() {
    val preferencias: StateFlow<Preferencias> =
        ajustes.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Preferencias())

    companion object {
        fun fabrica(context: Context): ViewModelProvider.Factory = viewModelFactory {
            initializer { AjustesJuegoViewModel(RepositorioPreferencias(context.applicationContext).de(SesionLocal.cuentaId.value)) }
        }
    }
}

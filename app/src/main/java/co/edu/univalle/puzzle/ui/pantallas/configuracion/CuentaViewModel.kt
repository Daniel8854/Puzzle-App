package co.edu.univalle.puzzle.ui.pantallas.configuracion

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import co.edu.univalle.puzzle.datos.cuenta.BorradoCuentaFirebase
import co.edu.univalle.puzzle.datos.local.SesionLocal
import co.edu.univalle.puzzle.dominio.cuenta.CuentaParaBorrar
import co.edu.univalle.puzzle.dominio.cuenta.ErrorBorrado
import co.edu.univalle.puzzle.dominio.cuenta.ResultadoBorrado
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class EstadoCuenta(
    val esInvitado: Boolean = true,
    val usaGoogle: Boolean = false,
    val contrasena: String = "",
    val confirmarCierre: Boolean = false,
    val eliminando: Boolean = false,
    val error: String? = null,
    /** La sesión se cerró o la cuenta se eliminó: la app vuelve a la pantalla de acceso. */
    val salir: Boolean = false
)

/** Cerrar sesión (RF-05) y pantalla 30 · Eliminar cuenta (RF-07) — T-20. */
class CuentaViewModel(private val cuenta: CuentaParaBorrar, esInvitado: Boolean) : ViewModel() {
    private val _estado = MutableStateFlow(EstadoCuenta(esInvitado = esInvitado, usaGoogle = !esInvitado && cuenta.usaGoogle()))
    val estado: StateFlow<EstadoCuenta> = _estado.asStateFlow()

    fun pedirCierre() = _estado.update { it.copy(confirmarCierre = true) }
    fun cancelarCierre() = _estado.update { it.copy(confirmarCierre = false) }

    /** RF-05: tras confirmar, la app vuelve al acceso y al reabrirla no entra con la cuenta anterior. */
    fun cerrarSesion() {
        cuenta.cerrarSesion()
        _estado.update { it.copy(confirmarCierre = false, salir = true) }
    }

    fun cambiarContrasena(valor: String) = _estado.update { it.copy(contrasena = valor, error = null) }

    /** [pedirTokenGoogle] lo da la pantalla: el selector de cuentas necesita la actividad. */
    fun eliminar(pedirTokenGoogle: suspend () -> String? = { null }) {
        val e = _estado.value
        if (e.eliminando || e.esInvitado) return
        if (!e.usaGoogle && e.contrasena.isEmpty()) {
            _estado.update { it.copy(error = "Escribe tu contraseña para confirmar") }
            return
        }
        _estado.update { it.copy(eliminando = true, error = null) }
        viewModelScope.launch {
            val r = runCatching { cuenta.eliminar(e.contrasena.takeIf { !e.usaGoogle }, pedirTokenGoogle) }
                .getOrElse { ResultadoBorrado.Error(ErrorBorrado.DESCONOCIDO) }
            _estado.update {
                when (r) {
                    ResultadoBorrado.Exito -> it.copy(eliminando = false, contrasena = "", salir = true)
                    is ResultadoBorrado.Error -> it.copy(eliminando = false, contrasena = "", error = r.error.mensaje)
                }
            }
        }
    }

    fun salidaHecha() = _estado.update { it.copy(salir = false) }

    companion object {
        fun fabrica(context: Context): ViewModelProvider.Factory = viewModelFactory {
            initializer { CuentaViewModel(BorradoCuentaFirebase(context.applicationContext), SesionLocal.esInvitado) }
        }
    }
}

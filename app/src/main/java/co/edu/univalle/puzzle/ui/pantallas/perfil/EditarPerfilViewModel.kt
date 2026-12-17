package co.edu.univalle.puzzle.ui.pantallas.perfil

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import co.edu.univalle.puzzle.datos.perfil.EdicionPerfilNube
import co.edu.univalle.puzzle.datos.perfil.FuentePerfil
import co.edu.univalle.puzzle.datos.perfil.GuardadoPerfil
import co.edu.univalle.puzzle.datos.perfil.fuentePerfil
import co.edu.univalle.puzzle.dominio.perfil.EdicionPerfil
import co.edu.univalle.puzzle.dominio.perfil.PerfilNube
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class EstadoEditarPerfil(
    val cargando: Boolean = true,
    val actual: PerfilNube? = null,
    val nombre: String = "",
    val avatar: Int = 0,
    val foto: String? = null,
    val errorNombre: String? = null,
    val guardando: Boolean = false,
    val guardado: Boolean = false,
    val error: String? = null
) {
    val hayCambios: Boolean get() = actual != null && EdicionPerfil.cambios(actual, nombre, avatar, foto) != null
}

/** Editar nombre y avatar (T-58, RF-48). */
class EditarPerfilViewModel(
    private val fuente: FuentePerfil,
    private val guardado: GuardadoPerfil
) : ViewModel() {
    private val _estado = MutableStateFlow(EstadoEditarPerfil())
    val estado: StateFlow<EstadoEditarPerfil> = _estado.asStateFlow()

    init {
        viewModelScope.launch {
            val p = runCatching { fuente.perfil() }.getOrNull()
            _estado.update {
                if (p == null) it.copy(cargando = false, error = "No se pudo cargar tu perfil. Revisa tu conexión.")
                else it.copy(cargando = false, actual = p, nombre = p.nombre, avatar = p.avatar, foto = p.foto)
            }
        }
    }

    fun cambiarNombre(n: String) = _estado.update { it.copy(nombre = n, errorNombre = null, error = null) }

    /** Elegir un color predefinido quita la foto. */
    fun elegirAvatar(a: Int) = _estado.update { it.copy(avatar = a, foto = null, error = null) }

    fun usarFoto(base64: String?) {
        if (base64 == null) {
            _estado.update { it.copy(error = "No se pudo leer la foto.") }
            return
        }
        _estado.update { it.copy(foto = base64, error = null) }
    }

    fun quitarFoto() = _estado.update { it.copy(foto = null) }

    fun guardar() {
        val e = _estado.value
        val actual = e.actual ?: return
        EdicionPerfil.errorNombre(e.nombre)?.let { msg -> _estado.update { it.copy(errorNombre = msg) }; return }
        val cambios = EdicionPerfil.cambios(actual, e.nombre, e.avatar, e.foto) ?: run {
            _estado.update { it.copy(guardado = true) }
            return
        }
        _estado.update { it.copy(guardando = true, error = null) }
        viewModelScope.launch {
            val error = guardado.guardar(cambios)
            _estado.update {
                when (error) {
                    null -> it.copy(guardando = false, guardado = true)
                    co.edu.univalle.puzzle.dominio.perfil.ErrorEdicion.NOMBRE_EN_USO -> it.copy(guardando = false, errorNombre = error.mensaje)
                    else -> it.copy(guardando = false, error = error.mensaje)
                }
            }
        }
    }

    companion object {
        fun fabrica(context: Context): ViewModelProvider.Factory = viewModelFactory {
            initializer { EditarPerfilViewModel(fuentePerfil(context), EdicionPerfilNube()) }
        }
    }
}

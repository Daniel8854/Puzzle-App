package co.edu.univalle.puzzle.ui.pantallas.perfil

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import co.edu.univalle.puzzle.datos.perfil.FuentePerfil
import co.edu.univalle.puzzle.datos.perfil.fuentePerfil
import co.edu.univalle.puzzle.dominio.perfil.PerfilNube
import co.edu.univalle.puzzle.dominio.perfil.Trofeos
import co.edu.univalle.puzzle.dominio.ranking.Temporada
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class EstadoPerfil(
    val cargando: Boolean = true,
    val perfil: PerfilNube? = null,
    val puzzles: Int = 0,
    val racha: Int = 0,
    val records: Map<Int, Int> = emptyMap(),
    val victorias: Int? = null,
    val trofeos: Trofeos? = null,
    /** Logros obtenidos (T-59): los demás se ven bloqueados con su condición. */
    val logros: Set<String> = emptySet(),
    val sinConexion: Boolean = false
)

/** 12 · Perfil (T-57, RF-45): avatar, nombre, código, puzzles, victorias VS, trofeos y racha. */
class PerfilViewModel(
    private val fuente: FuentePerfil,
    private val reloj: () -> Long = System::currentTimeMillis
) : ViewModel() {
    private val _estado = MutableStateFlow(EstadoPerfil())
    val estado: StateFlow<EstadoPerfil> = _estado.asStateFlow()

    init {
        viewModelScope.launch { fuente.completadas().collect { n -> _estado.update { it.copy(puzzles = n) } } }
        viewModelScope.launch { fuente.racha().collect { n -> _estado.update { it.copy(racha = n) } } }
        viewModelScope.launch { fuente.records().collect { r -> _estado.update { it.copy(records = r) } } }
        viewModelScope.launch { fuente.logros().collect { l -> _estado.update { it.copy(logros = l) } } }
        recargar()
    }

    private var mostrado = false

    /** La pantalla se mostró: la primera vez ya se está cargando; al volver (de editar) se recarga. */
    fun alMostrar() {
        if (mostrado) recargar() else mostrado = true
    }

    /** Vuelve a leer la nube: al abrir la pantalla y al volver de editar el perfil. */
    fun recargar() {
        viewModelScope.launch {
            val perfil = runCatching { fuente.perfil() }
            val victorias = runCatching { fuente.victorias() }.getOrNull()
            val trofeos = runCatching { fuente.trofeos(Temporada.clave(reloj())) }.getOrNull()
            _estado.update {
                it.copy(
                    cargando = false,
                    perfil = perfil.getOrNull() ?: it.perfil,
                    victorias = victorias ?: it.victorias,
                    trofeos = trofeos ?: it.trofeos,
                    sinConexion = perfil.isFailure || victorias == null || trofeos == null
                )
            }
        }
    }

    companion object {
        fun fabrica(context: Context): ViewModelProvider.Factory = viewModelFactory {
            initializer { PerfilViewModel(fuentePerfil(context)) }
        }
    }
}

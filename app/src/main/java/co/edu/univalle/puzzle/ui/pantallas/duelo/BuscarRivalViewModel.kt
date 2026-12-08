package co.edu.univalle.puzzle.ui.pantallas.duelo

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import co.edu.univalle.puzzle.datos.catalogo.RepositorioCatalogo
import co.edu.univalle.puzzle.datos.duelo.FuenteEmparejamiento
import co.edu.univalle.puzzle.datos.duelo.RepositorioEmparejamiento
import co.edu.univalle.puzzle.dominio.duelo.Emparejamiento
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class FaseBusqueda { ELIGIENDO, BUSCANDO, SIN_RIVAL, EMPAREJADO }

data class EstadoBuscarRival(
    val dificultad: Int = 4,
    val fase: FaseBusqueda = FaseBusqueda.ELIGIENDO,
    val restanteS: Long = Emparejamiento.ESPERA_MS / 1000,
    val dueloId: String? = null,
    val error: String? = null
)

class BuscarRivalViewModel(
    private val fuente: FuenteEmparejamiento,
    private val reloj: () -> Long = System::currentTimeMillis,
    pulsos: Flow<Unit> = cadaSegundo()
) : ViewModel() {
    private val _estado = MutableStateFlow(EstadoBuscarRival())
    val estado: StateFlow<EstadoBuscarRival> = _estado.asStateFlow()
    private var inicioMs = 0L
    private var ultimoIntentoMs = 0L
    private var intentando = false
    private var escucha: Job? = null

    init {
        viewModelScope.launch { pulsos.collect { pulso() } }
    }

    fun elegirDificultad(d: Int) {
        if (_estado.value.fase == FaseBusqueda.BUSCANDO) return
        _estado.update { it.copy(dificultad = d, fase = FaseBusqueda.ELIGIENDO) }
    }

    fun buscar() {
        if (_estado.value.fase == FaseBusqueda.BUSCANDO || fuente.miUid() == null) return
        inicioMs = reloj()
        _estado.update { it.copy(fase = FaseBusqueda.BUSCANDO, restanteS = Emparejamiento.ESPERA_MS / 1000, error = null, dueloId = null) }
        viewModelScope.launch {
            if (intentarEmparejar()) return@launch
            val ok = runCatching { fuente.publicar(_estado.value.dificultad) }.isSuccess
            if (!ok) {
                _estado.update { it.copy(fase = FaseBusqueda.ELIGIENDO, error = "No se pudo buscar rival. Revisa tu conexión.") }
                return@launch
            }
            escucha = viewModelScope.launch {
                fuente.miBusqueda().collect { b ->
                    val id = b?.dueloId ?: return@collect
                    if (_estado.value.fase != FaseBusqueda.BUSCANDO) return@collect
                    runCatching { fuente.cancelar() }
                    emparejado(id)
                }
            }
        }
    }

    private suspend fun intentarEmparejar(): Boolean {
        if (intentando) return false
        intentando = true
        ultimoIntentoMs = reloj()
        val e = _estado.value
        val yo = fuente.miUid() ?: return false.also { intentando = false }
        val candidatos = runCatching { fuente.candidatos(e.dificultad) }.getOrDefault(emptyList()).toMutableList()
        var id: String? = null
        while (id == null) {
            val rival = Emparejamiento.elegir(yo, e.dificultad, candidatos, reloj()) ?: break
            candidatos.remove(rival)
            id = runCatching { fuente.emparejar(rival.uid, e.dificultad) }.getOrNull()
        }
        intentando = false
        if (id != null && _estado.value.fase == FaseBusqueda.BUSCANDO) emparejado(id)
        return id != null
    }

    private fun emparejado(id: String) {
        escucha?.cancel()
        _estado.update { it.copy(fase = FaseBusqueda.EMPAREJADO, dueloId = id) }
    }

    private fun pulso() {
        if (_estado.value.fase != FaseBusqueda.BUSCANDO) return
        val restante = Emparejamiento.restanteS(inicioMs, reloj())
        _estado.update { it.copy(restanteS = restante) }
        if (restante == 0L) {
            terminar(FaseBusqueda.SIN_RIVAL)
            return
        }
        if (reloj() - ultimoIntentoMs >= Emparejamiento.REINTENTO_MS) {
            viewModelScope.launch { intentarEmparejar() }
        }
    }

    fun cancelar() = terminar(FaseBusqueda.ELIGIENDO)

    private fun terminar(fase: FaseBusqueda) {
        if (_estado.value.fase != FaseBusqueda.BUSCANDO) return
        escucha?.cancel()
        _estado.update { it.copy(fase = fase) }
        viewModelScope.launch { runCatching { fuente.cancelar() } }
    }

    fun salaAbierta() = _estado.update { it.copy(dueloId = null) }

    override fun onCleared() {
        if (_estado.value.fase == FaseBusqueda.BUSCANDO) {
            kotlinx.coroutines.MainScope().launch { runCatching { fuente.cancelar() } }
        }
    }

    companion object {
        fun fabrica(context: Context): ViewModelProvider.Factory = viewModelFactory {
            initializer { BuscarRivalViewModel(RepositorioEmparejamiento(RepositorioCatalogo(context.applicationContext))) }
        }
    }
}

package co.edu.univalle.puzzle.ui.pantallas.ranking

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import co.edu.univalle.puzzle.datos.ranking.FuenteRanking
import co.edu.univalle.puzzle.datos.ranking.RepositorioRanking
import co.edu.univalle.puzzle.dominio.ranking.FilaVista
import co.edu.univalle.puzzle.dominio.ranking.PestanaRanking
import co.edu.univalle.puzzle.dominio.ranking.Posicion
import co.edu.univalle.puzzle.dominio.ranking.TablaRanking
import co.edu.univalle.puzzle.dominio.ranking.Temporada
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class EstadoRanking(
    val pestana: PestanaRanking = PestanaRanking.GLOBAL,
    val temporada: String = "",
    val actual: String = "",
    val cargando: Boolean = true,
    val filas: List<FilaVista> = emptyList(),
    val error: String? = null
) {
    val esActual: Boolean get() = temporada == actual
    val podio: List<FilaVista> get() = filas.take(3)
    val resto: List<FilaVista> get() = filas.drop(3)
}

class RankingViewModel(
    private val fuente: FuenteRanking,
    reloj: () -> Long = System::currentTimeMillis
) : ViewModel() {
    private val actual = Temporada.clave(reloj())
    private val _estado = MutableStateFlow(EstadoRanking(temporada = actual, actual = actual))
    val estado: StateFlow<EstadoRanking> = _estado.asStateFlow()
    private var carga: Job? = null

    init { cargar() }

    fun elegirPestana(p: PestanaRanking) {
        if (p == _estado.value.pestana) return
        _estado.update { it.copy(pestana = p) }
        cargar()
    }

    fun cambiarTemporada() {
        val e = _estado.value
        _estado.update { it.copy(temporada = if (e.esActual) Temporada.anterior(actual) else actual) }
        cargar()
    }

    fun reintentar() = cargar()

    private fun cargar() {
        carga?.cancel()
        val e = _estado.value
        _estado.update { it.copy(cargando = true, error = null) }
        carga = viewModelScope.launch {
            val r = runCatching { posiciones(e.pestana, e.temporada) }
            r.onSuccess { pos ->
                val perfiles = runCatching { fuente.perfiles(pos.map { it.fila.uid }) }.getOrDefault(emptyMap())
                val filas = pos.map { p ->
                    val j = perfiles[p.fila.uid]
                    FilaVista(p.puesto, p.fila.uid, j?.nombre?.ifBlank { null } ?: "Jugador", j?.avatar ?: 0, p.fila.total)
                }
                _estado.update { it.copy(cargando = false, filas = filas) }
            }
            r.onFailure { _estado.update { it.copy(cargando = false, error = "No se pudo cargar el ranking. Revisa tu conexión.") } }
        }
    }

    private suspend fun posiciones(p: PestanaRanking, temporada: String): List<Posicion> = when (p) {
        PestanaRanking.AMIGOS -> {
            val uids = fuente.amigos() + listOfNotNull(fuente.miUid())
            TablaRanking.deAmigos(fuente.totales(temporada, uids, p.porTrofeos))
        }
        else -> fuente.tabla(temporada, p.porTrofeos)
    }

    companion object {
        fun fabrica(): ViewModelProvider.Factory = viewModelFactory { initializer { RankingViewModel(RepositorioRanking()) } }
    }
}

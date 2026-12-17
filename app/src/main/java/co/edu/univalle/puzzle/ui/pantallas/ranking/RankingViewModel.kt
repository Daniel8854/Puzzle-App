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
import co.edu.univalle.puzzle.dominio.ranking.Top10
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
    val propia: FilaVista? = null,
    val textoPropio: String = "",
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
                    FilaVista(p.puesto, p.fila.uid, j?.nombre?.ifBlank { null } ?: "Jugador", j?.avatar ?: 0, p.fila.total, j?.foto)
                }
                val (propia, texto) = runCatching { propia(e.pestana, e.temporada, filas) }
                    .getOrDefault(null to Top10.sinTotal(e.pestana))
                _estado.update { it.copy(cargando = false, filas = filas, propia = propia, textoPropio = texto) }
            }
            r.onFailure { _estado.update { it.copy(cargando = false, error = "No se pudo cargar el ranking. Revisa tu conexión.") } }
        }
    }

    private suspend fun propia(p: PestanaRanking, temporada: String, filas: List<FilaVista>): Pair<FilaVista?, String> {
        val yo = fuente.miUid() ?: return null to Top10.sinTotal(p)
        val decimo = filas.getOrNull(Top10.PUESTOS - 1)?.total
        filas.firstOrNull { it.uid == yo }?.let { return it to Top10.texto(it.puesto, it.total, decimo, p.unidad) }
        if (p == PestanaRanking.AMIGOS) return null to Top10.sinTotal(p)
        val mia = fuente.totales(temporada, listOf(yo), p.porTrofeos).firstOrNull()?.takeIf { it.total > 0 }
            ?: return null to Top10.sinTotal(p)
        val puesto = fuente.puesto(temporada, p.porTrofeos, mia)
        val perfil = fuente.perfiles(listOf(yo))[yo]
        val fila = FilaVista(puesto, yo, perfil?.nombre?.ifBlank { null } ?: "Tú", perfil?.avatar ?: 0, mia.total, perfil?.foto)
        return fila to Top10.texto(puesto, mia.total, decimo, p.unidad)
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

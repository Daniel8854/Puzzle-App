package co.edu.univalle.puzzle.ui.pantallas.duelo

import android.content.Context
import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import co.edu.univalle.puzzle.datos.duelo.CierreDuelo
import co.edu.univalle.puzzle.datos.duelo.FuenteDuelos
import co.edu.univalle.puzzle.dominio.amigos.JugadorEncontrado
import co.edu.univalle.puzzle.dominio.duelo.ActividadRival
import co.edu.univalle.puzzle.dominio.duelo.AvanceDuelo
import co.edu.univalle.puzzle.dominio.duelo.Conexion
import co.edu.univalle.puzzle.dominio.duelo.EstadoSenal
import co.edu.univalle.puzzle.dominio.duelo.SenalDeVida
import co.edu.univalle.puzzle.dominio.duelo.EstadoValidacion
import co.edu.univalle.puzzle.dominio.duelo.ResultadoSubido
import co.edu.univalle.puzzle.dominio.duelo.ValidacionCruzada
import co.edu.univalle.puzzle.dominio.perfil.Logro
import co.edu.univalle.puzzle.dominio.perfil.ReglasLogros
import co.edu.univalle.puzzle.datos.logros.RepositorioLogros
import co.edu.univalle.puzzle.datos.perfil.fuentePerfil
import co.edu.univalle.puzzle.dominio.duelo.Desafios
import co.edu.univalle.puzzle.dominio.duelo.Duelo
import co.edu.univalle.puzzle.dominio.duelo.EstadoDuelo
import co.edu.univalle.puzzle.dominio.duelo.ReglasDuelo
import co.edu.univalle.puzzle.dominio.duelo.TrofeosDuelo
import co.edu.univalle.puzzle.motor.FinPartida
import co.edu.univalle.puzzle.motor.Mezclado
import co.edu.univalle.puzzle.motor.Partida
import co.edu.univalle.puzzle.motor.Puntaje
import co.edu.univalle.puzzle.motor.ResultadoPartida
import co.edu.univalle.puzzle.motor.TableroInicial
import co.edu.univalle.puzzle.ui.pantallas.modos.CatalogoJuego
import co.edu.univalle.puzzle.ui.pantallas.modos.catalogoJuego
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Cómo termina el duelo en la nube (T-80). Interfaz para probar sin Firestore. */
interface CierreDeDuelo {
    suspend fun terminar(duelo: Duelo, uid: String, resultado: ResultadoPartida)
    suspend fun abandonar(duelo: Duelo, uid: String)
    suspend fun cerrarPorTiempo(duelo: Duelo)
    /** T-81: el rival pasó 20 s sin señal. */
    suspend fun cerrarPorSenal(duelo: Duelo)
}

enum class FaseDuelo { CARGANDO, JUGANDO, ENVIANDO, ESPERANDO_RIVAL, TERMINADO }

data class EstadoPartidaDuelo(
    val fase: FaseDuelo = FaseDuelo.CARGANDO,
    val duelo: Duelo? = null,
    val rival: JugadorEncontrado? = null,
    /** El mismo tablero para los dos: imagen, dificultad y semilla del duelo (RF-25). */
    val mezclado: Mezclado? = null,
    val imagen: ImageBitmap? = null,
    /** Nombre de la imagen del catálogo, para «Paisaje del Valle · 4×4 · En vivo» (09). */
    val tituloImagen: String? = null,
    val limiteMs: Long = 0,
    val miResultado: ResultadoPartida? = null,
    val misPuntos: Int = 0,
    /** Tiempo que le queda al rival, para la pantalla 27. */
    val restanteRivalMs: Long = 0,
    /** Avance en vivo del rival (T-39, RF-27) y cuándo llegó, para «hace 1 s». */
    val avanceRival: AvanceDuelo? = null,
    val rivalVistoEnMs: Long = 0,
    /** Hora del teléfono en el último pulso: con ella se calcula «hace X s». */
    val ahoraMs: Long = 0,
    /** Señal de vida (T-40, RNF-12): la del rival y la propia, que confirma el servidor. */
    val senalRival: EstadoSenal = EstadoSenal(Conexion.CONECTADO),
    val senalPropia: EstadoSenal = EstadoSenal(Conexion.CONECTADO),
    /** Intento de envío del resultado en curso (T-41): 1 es el primero, después vienen los reintentos. */
    val intentoEnvio: Int = 0,
    /** Resultados subidos por los dos y estado de la validación cruzada (T-41, pantallas 09, 09c y 09e). */
    val resultados: Map<String, ResultadoSubido> = emptyMap(),
    val validacion: EstadoValidacion = EstadoValidacion.VALIDANDO,
    /** Logros desbloqueados con este duelo (T-59, RF-46). */
    val logrosNuevos: List<Logro> = emptyList(),
    /** Revancha (T-42): el nuevo desafío creado con el mismo rival y la misma dificultad. */
    val revanchaId: String? = null,
    val pidiendoRevancha: Boolean = false,
    val error: String? = null
) {
    /** Resultado propio: el que confirmó la nube o, mientras llega, el que se acaba de jugar. */
    fun mio(yo: String?): ResultadoSubido? = yo?.let { resultados[it] } ?: miResultado?.let {
        ResultadoSubido(it.fin == FinPartida.COMPLETADA, it.movimientos, it.tiempoMs, it.pistas, misPuntos, "")
    }

    fun delRival(yo: String?): ResultadoSubido? {
        val d = duelo ?: return null
        return resultados[if (d.retador == yo) d.retado else d.retador]
    }
}

/**
 * Arranque del duelo (T-38, RF-25, RF-26): al terminar la cuenta 3-2-1 los dos juegan el mismo
 * tablero con el límite de tiempo de la dificultad. Al terminar se sube el resultado (T-80) y se
 * espera al rival (27); el resultado del duelo llega cuando los dos terminan o vence el límite.
 */
class PartidaDueloViewModel(
    private val id: String,
    private val fuente: FuenteDuelos,
    private val catalogo: CatalogoJuego,
    private val cierre: CierreDeDuelo,
    private val reloj: () -> Long = System::currentTimeMillis,
    pulsos: Flow<Unit> = cadaSegundo(),
    /** T-59: otorga los logros de duelo al ganar; devuelve los nuevos. */
    private val logros: suspend () -> List<Logro> = { emptyList() }
) : ViewModel() {
    private val _estado = MutableStateFlow(EstadoPartidaDuelo())
    val estado: StateFlow<EstadoPartidaDuelo> = _estado.asStateFlow()
    private val yo: String? = fuente.miUid()
    private var empezoEnMs = 0L
    private var cerrando = false
    private var ultimoIntentoSenalMs = Long.MIN_VALUE / 2
    /** Último avance propio sin enviar: se envía uno cada [ActividadRival.ENVIO_MIN_MS] como mucho. */
    private val pendiente = MutableStateFlow<AvanceDuelo?>(null)
    /** Señal de vida (T-40): último avance enviado y cuándo, para repetirlo cada 2 s. */
    private var ultimoAvance: AvanceDuelo? = null
    private var ultimoEnvioMs = 0L
    private var latiendo = false
    private var enPrimerPlano = true
    /** Validación cruzada (T-41): cuándo terminó el duelo, lo que validó cada teléfono y si ya validé. */
    private var terminadoEnMs: Long? = null
    private var validaciones: Map<String, Boolean> = emptyMap()
    private var yaValide = false
    /** Última vez que el servidor confirmó mi señal: si pasan 5 s estoy sin conexión (08c). */
    private var yoVistoEnMs = 0L

    init {
        viewModelScope.launch {
            pendiente.filterNotNull().collect { a ->
                ultimoAvance = a
                ultimoEnvioMs = reloj()
                runCatching { fuente.publicarAvance(id, a) }
                delay(ActividadRival.ENVIO_MIN_MS)
            }
        }
        viewModelScope.launch {
            fuente.duelo(id).collect { d ->
                if (d == null) return@collect
                if (_estado.value.duelo == null) preparar(d)
                _estado.update { e ->
                    val fase = if (d.estado == EstadoDuelo.FINALIZADO || d.estado == EstadoDuelo.CANCELADO) FaseDuelo.TERMINADO else e.fase
                    e.copy(duelo = d, fase = fase)
                }
                if (d.estado.esFinal && terminadoEnMs == null) {
                    iniciarValidacion(d)
                    // T-59: al ganar se revisan «Primera victoria» y «Rival temible».
                    if (d.estado == EstadoDuelo.FINALIZADO && d.ganador != null && d.ganador == yo) {
                        viewModelScope.launch {
                            val nuevos = runCatching { logros() }.getOrDefault(emptyList())
                            if (nuevos.isNotEmpty()) _estado.update { it.copy(logrosNuevos = nuevos) }
                        }
                    }
                }
            }
        }
        viewModelScope.launch { pulsos.collect { revisarLimite() } }
    }

    private suspend fun preparar(d: Duelo) {
        val nivel = Desafios.nivel(d.dificultad)
        val mezclado = runCatching { TableroInicial.generar(d.dificultad, d.semilla) }.getOrNull()
        empezoEnMs = reloj()
        _estado.update {
            it.copy(
                mezclado = mezclado,
                limiteMs = Partida.limiteContrarreloj(nivel),
                fase = if (it.fase == FaseDuelo.CARGANDO) FaseDuelo.JUGANDO else it.fase
            )
        }
        val rivalUid = if (d.retador == yo) d.retado else d.retador
        // Los dos empiezan conectados: el reloj de la señal corre desde aquí.
        yoVistoEnMs = reloj()
        _estado.update { it.copy(rivalVistoEnMs = reloj()) }
        pendiente.value = AvanceDuelo.inicial(d.dificultad)
        yo?.let { uid ->
            viewModelScope.launch { fuente.avance(id, uid).collect { if (it != null) yoVistoEnMs = reloj() } }
        }
        viewModelScope.launch {
            fuente.avance(id, rivalUid).collect { a ->
                if (a != null) _estado.update { it.copy(avanceRival = a, rivalVistoEnMs = reloj()) }
            }
        }
        val rival = runCatching { fuente.jugador(rivalUid) }.getOrNull()
        _estado.update { it.copy(rival = rival) }
        val local = runCatching { catalogo.buscarLocal(d.imagenId) }.getOrNull()
        val img = runCatching { local?.let { catalogo.cargar(it) } }.getOrNull()
        _estado.update { it.copy(imagen = img, tituloImagen = local?.titulo) }
    }

    /** El tablero cambió (T-39): el avance se publica para que el rival lo vea en vivo (RF-27). */
    fun avanzar(piezas: Int, total: Int, movimientos: Int, pistas: Int) {
        if (_estado.value.duelo == null) return
        val jugado = (reloj() - empezoEnMs).coerceIn(0, _estado.value.limiteMs)
        pendiente.value = AvanceDuelo(piezas, total, movimientos, jugado, pistas)
    }

    /** La llama el tablero al completar o al agotarse el tiempo: sube el resultado (T-80). */
    fun terminar(resultado: ResultadoPartida) {
        val d = _estado.value.duelo ?: return
        val uid = yo ?: return
        val puntos = if (resultado.fin == FinPartida.COMPLETADA) Puntaje.de(d.dificultad, resultado) else 0
        _estado.update { it.copy(fase = FaseDuelo.ENVIANDO, miResultado = resultado, misPuntos = puntos, error = null, intentoEnvio = 1) }
        viewModelScope.launch {
            // T-41: si falla la red se reintenta solo, esperando 1, 2, 4 y 8 s; después se ofrece «Reintentar».
            var ok = runCatching { cierre.terminar(d, uid, resultado) }.isSuccess
            for ((n, espera) in ValidacionCruzada.ESPERAS_REINTENTO.withIndex()) {
                if (ok || _estado.value.fase == FaseDuelo.TERMINADO) break
                _estado.update { it.copy(intentoEnvio = n + 2) }
                delay(espera)
                ok = runCatching { cierre.terminar(d, uid, resultado) }.isSuccess
            }
            _estado.update {
                when {
                    it.fase == FaseDuelo.TERMINADO -> it
                    ok -> it.copy(fase = FaseDuelo.ESPERANDO_RIVAL)
                    else -> it.copy(fase = FaseDuelo.ENVIANDO, error = "No se pudo enviar tu resultado. Revisa tu conexión.")
                }
            }
        }
    }

    /** Reintenta subir el resultado si falló la conexión. */
    fun reintentar() = _estado.value.miResultado?.let(::terminar)

    /** «Abandonar duelo» (RF-29, 08d): el rival gana de inmediato. */
    fun abandonar() {
        val d = _estado.value.duelo ?: return
        val uid = yo ?: return
        viewModelScope.launch {
            val ok = runCatching { cierre.abandonar(d, uid) }.isSuccess
            if (!ok) _estado.update { it.copy(error = "No se pudo abandonar. Revisa tu conexión.") }
        }
    }

    /**
     * Validación cruzada (T-41): al terminar, este teléfono reproduce el resultado del rival y publica
     * si cuadra; el resultado queda confirmado cuando los dos teléfonos lo validaron.
     */
    private fun iniciarValidacion(d: Duelo) {
        terminadoEnMs = reloj()
        recalcularValidacion()
        if (ValidacionCruzada.estado(d, emptyMap(), false) == EstadoValidacion.NO_APLICA) return
        val rivalUid = if (d.retador == yo) d.retado else d.retador
        viewModelScope.launch {
            fuente.resultados(id).collect { r ->
                _estado.update { it.copy(resultados = r) }
                if (yaValide) return@collect
                yaValide = true
                val valido = ValidacionCruzada.valida(d, r[rivalUid])
                var ok = runCatching { fuente.validar(id, valido) }.isSuccess
                for (espera in ValidacionCruzada.ESPERAS_REINTENTO) {
                    if (ok) break
                    delay(espera)
                    ok = runCatching { fuente.validar(id, valido) }.isSuccess
                }
            }
        }
        viewModelScope.launch {
            fuente.validaciones(id).collect {
                validaciones = it
                recalcularValidacion()
            }
        }
    }

    private fun recalcularValidacion() {
        val d = _estado.value.duelo ?: return
        val desde = terminadoEnMs ?: return
        val vencida = reloj() - desde >= ValidacionCruzada.ESPERA_MS
        _estado.update { it.copy(validacion = ValidacionCruzada.estado(d, validaciones, vencida)) }
    }

    /** Si el rival no sube su resultado antes del límite, cualquiera cierra el duelo (T-80). */
    private fun revisarLimite() {
        val e = _estado.value
        val d = e.duelo ?: return
        if (e.fase == FaseDuelo.TERMINADO) {
            recalcularValidacion()
            return
        }
        val restante = (empezoEnMs + e.limiteMs - reloj()).coerceAtLeast(0)
        _estado.update {
            it.copy(
                restanteRivalMs = restante,
                ahoraMs = reloj(),
                senalRival = SenalDeVida.estado(it.rivalVistoEnMs, reloj()),
                senalPropia = SenalDeVida.estado(yoVistoEnMs, reloj())
            )
        }
        latir()
        // T-81: el rival no volvió en 15 s (y yo sigo conectado): se cierra el duelo por falta de señal.
        val ahora = _estado.value
        if (!cerrando && ahora.fase != FaseDuelo.TERMINADO && ahora.fase != FaseDuelo.CARGANDO
            && ahora.senalRival.conexion == Conexion.VENCIDA && ahora.senalPropia.conexion == Conexion.CONECTADO
            && reloj() - ultimoIntentoSenalMs >= SenalDeVida.INTERVALO_MS
        ) {
            cerrando = true
            ultimoIntentoSenalMs = reloj()
            viewModelScope.launch {
                runCatching { cierre.cerrarPorSenal(d) }
                cerrando = false
            }
            return
        }
        if (e.fase != FaseDuelo.ESPERANDO_RIVAL || cerrando) return
        if (!ReglasDuelo.tiempoAgotado(d, reloj(), e.limiteMs)) return
        cerrando = true
        viewModelScope.launch {
            runCatching { cierre.cerrarPorTiempo(d) }
            cerrando = false
        }
    }

    /** Repite la señal de vida cada 2 s mientras la app está en primer plano (RNF-12). */
    private fun latir() {
        val a = ultimoAvance ?: return
        if (!enPrimerPlano || latiendo || _estado.value.fase == FaseDuelo.TERMINADO) return
        if (!SenalDeVida.tocaLatido(ultimoEnvioMs, reloj())) return
        latiendo = true
        ultimoEnvioMs = reloj()
        viewModelScope.launch {
            runCatching { fuente.publicarAvance(id, a) }
            latiendo = false
        }
    }

    /**
     * La app pasó a segundo plano o volvió (T-40). En segundo plano no se envía la señal, así que
     * cuenta igual que perder la conexión (SRS 3.2.4).
     */
    fun enPrimerPlano(visible: Boolean) {
        enPrimerPlano = visible
        if (visible) latir()
    }

    /** Uid de la cuenta con sesión, para leer mi columna del desglose. */
    fun miUid(): String? = yo

    /** «↻ Pedir revancha» (T-42): nuevo desafío al mismo rival con la misma dificultad (RF-25). */
    fun pedirRevancha() {
        val d = _estado.value.duelo ?: return
        if (_estado.value.pidiendoRevancha || _estado.value.revanchaId != null) return
        val rivalUid = if (d.retador == yo) d.retado else d.retador
        _estado.update { it.copy(pidiendoRevancha = true, error = null) }
        viewModelScope.launch {
            val nuevo = runCatching { fuente.crear(rivalUid, d.dificultad) }.getOrNull()
            _estado.update {
                if (nuevo != null) it.copy(revanchaId = nuevo, pidiendoRevancha = false)
                else it.copy(pidiendoRevancha = false, error = "No se pudo pedir la revancha. Revisa tu conexión.")
            }
        }
    }

    /** Trofeos ganados en este duelo (SRS 3.2.4). */
    fun trofeos(): Int = _estado.value.duelo?.let { d -> yo?.let { TrofeosDuelo.para(it, d) } } ?: 0

    fun soyGanador(): Boolean? {
        val d = _estado.value.duelo ?: return null
        return when (d.ganador) {
            null, ReglasDuelo.EMPATE -> null
            else -> d.ganador == yo
        }
    }

    companion object {
        fun fabrica(id: String, context: Context, fuente: FuenteDuelos): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val nube = CierreDuelo()
                val cierre = object : CierreDeDuelo {
                    override suspend fun terminar(duelo: Duelo, uid: String, resultado: ResultadoPartida) = nube.terminar(duelo, uid, resultado)
                    override suspend fun abandonar(duelo: Duelo, uid: String) = nube.abandonar(duelo, uid)
                    override suspend fun cerrarPorTiempo(duelo: Duelo) = nube.cerrarPorTiempo(duelo)
                    override suspend fun cerrarPorSenal(duelo: Duelo) = nube.cerrarPorSenal(duelo)
                }
                val perfil = fuentePerfil(context)
                val repositorioLogros = RepositorioLogros(context.applicationContext)
                PartidaDueloViewModel(id, fuente, catalogoJuego(context), cierre) {
                    repositorioLogros.otorgar(ReglasLogros.porVictorias(perfil.victorias()))
                }
            }
        }
    }
}

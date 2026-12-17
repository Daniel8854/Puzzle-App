package co.edu.univalle.puzzle.dominio.duelo

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Cómo terminó un duelo para mí (RF-47). */
enum class ResultadoHistorial(val texto: String) {
    VICTORIA("Ganaste"), EMPATE("Empate"), DERROTA("Perdiste"), CANCELADO("Cancelado")
}

/** Una fila de «Últimos duelos» (T-60, RF-47). Los puntos son null si ese jugador no subió resultado. */
data class FilaHistorial(
    val duelo: Duelo,
    val rivalUid: String,
    val resultado: ResultadoHistorial,
    val misPuntos: Int?,
    val puntosRival: Int?,
    val trofeos: Int
)

/**
 * Historial de duelos (T-60, RF-47): los últimos 20, del más reciente al más antiguo, con rival,
 * fecha, dificultad, resultado, puntos de ambos y trofeos ganados. Entran los terminados y los que se
 * cancelaron ya jugando (los dos sin señal); los desafíos que nunca empezaron (rechazados, sin
 * respuesta o cancelados antes de la sala) no son duelos jugados y no salen.
 */
object HistorialDuelos {
    const val LIMITE = 20
    private val zona = ZoneId.of("America/Bogota")
    private val formatoFecha = DateTimeFormatter.ofPattern("d MMM", Locale.forLanguageTag("es-CO"))

    fun jugado(d: Duelo): Boolean =
        d.estado == EstadoDuelo.FINALIZADO || (d.estado == EstadoDuelo.CANCELADO && d.motivo == MotivoDuelo.SIN_SENAL)

    fun ultimos(duelos: List<Duelo>): List<Duelo> =
        duelos.filter(::jugado).sortedByDescending { it.actualizadoEnMs }.take(LIMITE)

    fun resultado(yo: String, d: Duelo): ResultadoHistorial = when {
        d.estado != EstadoDuelo.FINALIZADO -> ResultadoHistorial.CANCELADO
        d.ganador == yo -> ResultadoHistorial.VICTORIA
        d.ganador == ReglasDuelo.EMPATE -> ResultadoHistorial.EMPATE
        else -> ResultadoHistorial.DERROTA
    }

    fun fila(yo: String, d: Duelo, puntos: Map<String, Int>): FilaHistorial {
        val rival = if (d.retador == yo) d.retado else d.retador
        return FilaHistorial(d, rival, resultado(yo, d), puntos[yo], puntos[rival], TrofeosDuelo.para(yo, d))
    }

    /** «1.808 – 1.779»; «—» por el que no subió resultado. */
    fun marcador(f: FilaHistorial): String =
        "${f.misPuntos?.let(DesgloseDuelo::miles) ?: "—"} – ${f.puntosRival?.let(DesgloseDuelo::miles) ?: "—"}"

    /** «Hoy», «Ayer» o «12 nov», en hora de Colombia. */
    fun fecha(ms: Long, ahoraMs: Long): String {
        val dia = Instant.ofEpochMilli(ms).atZone(zona).toLocalDate()
        val hoy = Instant.ofEpochMilli(ahoraMs).atZone(zona).toLocalDate()
        return when (dia) {
            hoy -> "Hoy"
            hoy.minusDays(1) -> "Ayer"
            else -> dia.format(formatoFecha).replace(".", "")
        }
    }

    /** «Hoy · 4×4 · +30 🏆». */
    fun detalle(f: FilaHistorial, ahoraMs: Long): String {
        val n = f.duelo.dificultad
        val trofeos = if (f.trofeos > 0) " · +${f.trofeos} 🏆" else ""
        return "${fecha(f.duelo.actualizadoEnMs, ahoraMs)} · $n×$n$trofeos"
    }
}

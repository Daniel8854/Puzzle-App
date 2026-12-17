package co.edu.univalle.puzzle.dominio.duelo

import co.edu.univalle.puzzle.motor.Dificultad
import co.edu.univalle.puzzle.motor.Partida
import co.edu.univalle.puzzle.motor.Pistas
import co.edu.univalle.puzzle.motor.Puntaje
import co.edu.univalle.puzzle.motor.Reproduccion
import co.edu.univalle.puzzle.motor.Veredicto

/** Resultado de un jugador tal como quedó en «duelos/{id}/resultados/{uid}». */
data class ResultadoSubido(
    val completada: Boolean,
    val movimientos: Int,
    val tiempoMs: Long,
    val pistas: Int,
    val puntos: Int,
    val registro: String
)

/** Estado del resultado en la pantalla 09: 09e validando, 09 confirmado, 09c sin confirmar, 09d abandono. */
enum class EstadoValidacion { VALIDANDO, CONFIRMADO, SIN_CONFIRMAR, NO_APLICA }

/**
 * Validación cruzada del duelo (T-41, RNF-16). Con el plan Spark no hay servidor que reproduzca las
 * partidas: cada teléfono reproduce la del rival desde la semilla del duelo y su registro de
 * movimientos, y publica si cuadra en «duelos/{id}/validaciones/{uid}». El resultado queda
 * confirmado cuando los dos teléfonos lo validaron.
 */
object ValidacionCruzada {
    /** Tiempo máximo para recibir la validación del rival antes de mostrar «Sin confirmar» (09c). */
    const val ESPERA_MS = 15_000L

    /**
     * El resultado del rival es posible: el registro se reproduce desde la semilla, termina como dice,
     * con los mismos movimientos, dentro del límite, y los puntos salen de la fórmula de SRS 3.2.3.
     * Si el rival no subió nada (no terminó antes del límite) no hay nada que contradecir.
     */
    fun valida(duelo: Duelo, r: ResultadoSubido?): Boolean {
        if (r == null) return true
        val nivel = Dificultad.entries.firstOrNull { it.tamano == duelo.dificultad } ?: return false
        if (r.pistas !in 0..Pistas.maximo(duelo.dificultad)) return false
        val v = Reproduccion.reproducir(duelo.dificultad, duelo.semilla, r.registro, r.tiempoMs, Partida.limiteContrarreloj(nivel))
        if (v !is Veredicto.Valida) return false
        val puntos = if (r.completada) Puntaje.calcular(duelo.dificultad, true, r.tiempoMs, r.movimientos, r.pistas) else 0
        return v.partida.completada == r.completada && v.partida.movimientos == r.movimientos && r.puntos == puntos
    }

    /**
     * Estado de la pantalla 09. [validaciones] dice, por cada teléfono que ya validó, si el resultado
     * del otro cuadró. Un abandono o una desconexión no tienen nada que validar (09d).
     */
    fun estado(duelo: Duelo, validaciones: Map<String, Boolean>, esperaVencida: Boolean): EstadoValidacion = when {
        duelo.estado == EstadoDuelo.CANCELADO -> EstadoValidacion.NO_APLICA
        duelo.motivo == MotivoDuelo.ABANDONO || duelo.motivo == MotivoDuelo.SIN_SENAL -> EstadoValidacion.NO_APLICA
        validaciones.values.any { !it } -> EstadoValidacion.SIN_CONFIRMAR
        validaciones[duelo.retador] == true && validaciones[duelo.retado] == true -> EstadoValidacion.CONFIRMADO
        esperaVencida -> EstadoValidacion.SIN_CONFIRMAR
        else -> EstadoValidacion.VALIDANDO
    }

    /** Pausa antes de cada reintento de envío: 1 s, 2 s, 4 s y 8 s (T-41). */
    val ESPERAS_REINTENTO = listOf(1_000L, 2_000L, 4_000L, 8_000L)
}

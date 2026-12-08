package co.edu.univalle.puzzle.dominio.duelo

import co.edu.univalle.puzzle.motor.Puntaje
import kotlin.math.floor

/** Una fila de la tabla «Así se calcularon los puntos» (pantalla 09). */
data class FilaDesglose(val criterio: String, val regla: String?, val mio: String, val delRival: String)

/**
 * Desglose de puntos del resultado del duelo (T-42, SRS 3.2.3): base, tiempo, movimientos, pistas y
 * total de cada jugador, con los coeficientes de la dificultad. Quien no completó o no subió
 * resultado (abandono, desconexión, tiempo agotado) aparece con «—».
 */
object DesgloseDuelo {
    const val SIN_DATO = "—"

    fun filas(dificultad: Int, mio: ResultadoSubido?, delRival: ResultadoSubido?): List<FilaDesglose> {
        val c = Puntaje.coeficientes(dificultad)
        fun cuenta(r: ResultadoSubido?, valor: (ResultadoSubido) -> String) = if (r?.completada == true) valor(r) else SIN_DATO
        fun menos(x: Double) = "−${floor(x).toInt()}"
        fun tiempo(r: ResultadoSubido) = "${reloj(r.tiempoMs)} ${menos(c.porSegundo * r.tiempoMs / 1000.0)}"
        fun movimientos(r: ResultadoSubido) = "${r.movimientos} ${menos(c.porMovimiento * r.movimientos)}"
        fun pistas(r: ResultadoSubido) = if (r.pistas == 0) "0" else "${r.pistas} −${c.porPista * r.pistas}"
        return listOf(
            FilaDesglose("Base", null, cuenta(mio) { "${c.base}" }, cuenta(delRival) { "${c.base}" }),
            FilaDesglose("Tiempo", "${decimal(c.porSegundo)} pts/seg", cuenta(mio, ::tiempo), cuenta(delRival, ::tiempo)),
            FilaDesglose("Movimientos", "${decimal(c.porMovimiento)} pts/mov", cuenta(mio, ::movimientos), cuenta(delRival, ::movimientos)),
            FilaDesglose("Pistas", "${c.porPista} pts/pista", cuenta(mio, ::pistas), cuenta(delRival, ::pistas)),
            FilaDesglose("Total", null, total(mio), total(delRival))
        )
    }

    /** Total con separador de miles, como «1.808»; «—» si no completó. */
    fun total(r: ResultadoSubido?): String = if (r?.completada == true) miles(r.puntos) else SIN_DATO

    fun miles(n: Int): String = String.format(java.util.Locale.US, "%,d", n).replace(',', '.')

    private fun reloj(ms: Long): String {
        val s = ms / 1000
        return "%02d:%02d".format(s / 60, s % 60)
    }

    private fun decimal(n: Double): String = if (n % 1.0 == 0.0) n.toInt().toString() else n.toString().replace('.', ',')
}

/** Título de la cabecera de la pantalla 09 según cómo terminó el duelo y la validación (T-41, T-42). */
object TituloResultado {
    fun para(duelo: Duelo, yo: String?, validacion: EstadoValidacion, nombreRival: String): String {
        val gane = duelo.ganador != null && duelo.ganador == yo
        val porAbandono = duelo.motivo == MotivoDuelo.ABANDONO || duelo.motivo == MotivoDuelo.SIN_SENAL
        return when {
            duelo.estado == EstadoDuelo.CANCELADO -> "Duelo cancelado"
            validacion == EstadoValidacion.VALIDANDO -> "Validando resultado…"
            validacion == EstadoValidacion.SIN_CONFIRMAR -> "Resultado sin confirmar"
            gane && porAbandono -> "¡Ganaste por abandono!"
            gane -> "¡Ganaste el duelo!"
            duelo.ganador == ReglasDuelo.EMPATE -> "¡Empate!"
            porAbandono && duelo.motivo == MotivoDuelo.ABANDONO -> "Abandonaste el duelo"
            porAbandono -> "Perdiste por desconexión"
            else -> "Ganó $nombreRival"
        }
    }

    /** Texto del estado cuando el duelo terminó por abandono o desconexión (09d). */
    fun abandono(duelo: Duelo, yo: String?, nombreRival: String): String? = when {
        duelo.motivo == MotivoDuelo.ABANDONO && duelo.ganador == yo -> "$nombreRival abandonó el duelo"
        duelo.motivo == MotivoDuelo.ABANDONO -> "Abandonaste el duelo"
        duelo.motivo == MotivoDuelo.SIN_SENAL && duelo.estado == EstadoDuelo.CANCELADO -> "Los dos perdieron la conexión"
        duelo.motivo == MotivoDuelo.SIN_SENAL && duelo.ganador == yo -> "$nombreRival perdió la conexión"
        duelo.motivo == MotivoDuelo.SIN_SENAL -> "Perdiste la conexión más de 15 s"
        else -> null
    }
}

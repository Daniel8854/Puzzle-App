package co.edu.univalle.puzzle.dominio.duelo

import co.edu.univalle.puzzle.motor.Puntaje
import kotlin.math.abs

/** Lo que aporta un jugador en una fila: los [puntos] y, debajo, de dónde salen ([detalle]: «1:12», «48 mov.»). */
data class CeldaDesglose(val puntos: String, val detalle: String? = null)

/** Una fila de la tabla «Así se calcularon los puntos» (pantalla 09). */
data class FilaDesglose(val criterio: String, val regla: String?, val mio: CeldaDesglose, val delRival: CeldaDesglose)

/**
 * Desglose de puntos del resultado del duelo (T-42, SRS 3.2.3): base, tiempo, movimientos, pistas y
 * total de cada jugador, con los coeficientes de la dificultad. Las cifras de cada columna siempre suman
 * el total. Quien no completó ve lo que alcanzó a jugar, con 0 puntos; quien no subió resultado
 * (abandono, desconexión) aparece con «—».
 */
object DesgloseDuelo {
    const val SIN_DATO = "—"

    fun filas(dificultad: Int, mio: ResultadoSubido?, delRival: ResultadoSubido?): List<FilaDesglose> {
        val c = Puntaje.coeficientes(dificultad)
        val m = columna(dificultad, mio)
        val r = columna(dificultad, delRival)
        val reglas = listOf(
            "Base" to null,
            "Tiempo" to "−${decimal(c.porSegundo)} por segundo",
            "Movimientos" to "−${decimal(c.porMovimiento)} cada uno",
            "Pistas" to "−${c.porPista} cada una",
            "Total" to null
        )
        return reglas.mapIndexed { i, (criterio, regla) -> FilaDesglose(criterio, regla, m[i], r[i]) }
    }

    /** Base, tiempo, movimientos, pistas y total de un jugador. */
    private fun columna(dificultad: Int, r: ResultadoSubido?): List<CeldaDesglose> {
        if (r == null) return List(5) { CeldaDesglose(SIN_DATO) }
        val tiempo = reloj(r.tiempoMs)
        val movimientos = "${miles(r.movimientos)} mov."
        val pistas = when (r.pistas) { 0 -> "Ninguna"; 1 -> "1 pista"; else -> "${r.pistas} pistas" }
        if (!r.completada) {
            return listOf(
                CeldaDesglose(SIN_DATO), CeldaDesglose(SIN_DATO, tiempo), CeldaDesglose(SIN_DATO, movimientos),
                CeldaDesglose(SIN_DATO, pistas), CeldaDesglose("0", "Sin terminar")
            )
        }
        val d = Puntaje.desglose(dificultad, true, r.tiempoMs, r.movimientos, r.pistas)
        return listOf(
            CeldaDesglose(miles(d.base)), CeldaDesglose(menos(d.tiempo), tiempo), CeldaDesglose(menos(d.movimientos), movimientos),
            CeldaDesglose(menos(d.pistas), pistas), CeldaDesglose(miles(r.puntos))
        )
    }

    private fun menos(n: Int): String = if (n == 0) "0" else "−${miles(n)}"

    /** Total con separador de miles, como «1.808»; 0 si no completó y «—» si no subió resultado. */
    fun total(r: ResultadoSubido?): String = when {
        r == null -> SIN_DATO
        r.completada -> miles(r.puntos)
        else -> "0"
    }

    fun miles(n: Int): String = String.format(java.util.Locale.US, "%,d", n).replace(',', '.')

    private fun reloj(ms: Long): String {
        val s = ms / 1000
        return "%d:%02d".format(s / 60, s % 60)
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

    /** Por qué quedó así, en una frase: «Ganaste por 84 puntos». null si hubo abandono o faltan datos. */
    fun explicacion(duelo: Duelo, yo: String?, mio: ResultadoSubido?, delRival: ResultadoSubido?, nombreRival: String): String? {
        if (duelo.estado != EstadoDuelo.FINALIZADO || duelo.ganador == null) return null
        if (duelo.motivo == MotivoDuelo.ABANDONO || duelo.motivo == MotivoDuelo.SIN_SENAL) return null
        val termine = mio?.completada == true
        val termino = delRival?.completada == true
        val gane = duelo.ganador == yo
        if (duelo.ganador == ReglasDuelo.EMPATE) {
            return if (termine && termino) "Los mismos puntos y el mismo tiempo" else "Ninguno terminó el puzzle"
        }
        if (mio != null && delRival != null && termine && termino) {
            val diferencia = abs(mio.puntos - delRival.puntos)
            if (diferencia == 0) return if (gane) "Mismos puntos, pero tardaste menos" else "Mismos puntos, pero $nombreRival tardó menos"
            val puntos = if (diferencia == 1) "1 punto" else "${DesgloseDuelo.miles(diferencia)} puntos"
            return if (gane) "Ganaste por $puntos" else "Te ganó por $puntos"
        }
        return when {
            gane && termine -> "Terminaste el puzzle y $nombreRival no"
            !gane && termino -> "$nombreRival terminó el puzzle y tú no"
            else -> null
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

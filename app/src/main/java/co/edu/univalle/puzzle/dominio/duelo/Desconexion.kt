package co.edu.univalle.puzzle.dominio.duelo

/** Cómo termina un duelo por falta de señal (T-81). */
enum class Desenlace { GANA_RETADOR, GANA_RETADO, CANCELADO }

/**
 * Reglas de desconexión y abandono del duelo en vivo (T-81, RF-29, SRS 3.2.4). Son las mismas que
 * revisan las reglas de Firestore con la hora del servidor, a partir de la última señal de vida de
 * cada jugador («latido») y de si ya completó el puzzle:
 *
 * - Un jugador abandona cuando pasan 5 s sin señal más los 15 s de la ventana (20 s en total).
 * - Si en ese momento el rival seguía con señal (o ya había completado), gana el rival.
 * - Si el rival también estaba sin señal, el duelo se cancela sin ganador ni trofeos.
 * - Quien ya completó el puzzle no abandona por perder la señal: su resultado ya está registrado.
 * - Si los dos recuperan la señal antes de que venza la primera ventana, el duelo sigue.
 *
 * Una vez vencida su ventana, las reglas ya no aceptan más señales de ese jugador: si regresa, solo
 * ve el resultado.
 */
object ReglasDesconexion {

    /** Venció la ventana de quien dio su última señal en [latidoMs]. */
    fun vencio(latidoMs: Long, ahoraMs: Long): Boolean = ahoraMs > latidoMs + SenalDeVida.ABANDONO_MS

    /** Seguía con señal cuando venció la ventana del otro: su última señal es posterior a la ventana ajena. */
    private fun conSenalAlVencer(propioMs: Long, delOtroMs: Long): Boolean = propioMs > delOtroMs + SenalDeVida.VENTANA_MS

    /**
     * Desenlace por señal, o null si el duelo sigue. [latidoRetadorMs] y [latidoRetadoMs] son la
     * última señal de cada uno (o el inicio del duelo si todavía no envió ninguna).
     */
    fun desenlace(
        latidoRetadorMs: Long,
        latidoRetadoMs: Long,
        completoRetador: Boolean,
        completoRetado: Boolean,
        ahoraMs: Long
    ): Desenlace? {
        val venceRetador = vencio(latidoRetadorMs, ahoraMs) && !completoRetador
        val venceRetado = vencio(latidoRetadoMs, ahoraMs) && !completoRetado
        val ganaRetado = venceRetador && (conSenalAlVencer(latidoRetadoMs, latidoRetadorMs) || completoRetado)
        val ganaRetador = venceRetado && (conSenalAlVencer(latidoRetadorMs, latidoRetadoMs) || completoRetador)
        return when {
            ganaRetador -> Desenlace.GANA_RETADOR
            ganaRetado -> Desenlace.GANA_RETADO
            venceRetador || venceRetado -> if (!completoRetador && !completoRetado) Desenlace.CANCELADO else null
            else -> null
        }
    }
}

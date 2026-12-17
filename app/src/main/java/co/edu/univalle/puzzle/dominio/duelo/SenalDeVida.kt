package co.edu.univalle.puzzle.dominio.duelo

/** Cómo está la conexión de un jugador del duelo en vivo, según su última señal de vida. */
enum class Conexion {
    /** Envió su señal hace menos de 5 s. */
    CONECTADO,

    /** Lleva 5 s o más sin señal: corre la ventana de reconexión de 15 s (RF-28). */
    SIN_SENAL,

    /** Pasaron los 15 s de la ventana sin volver: es abandono (SRS 3.2.4). */
    VENCIDA
}

data class EstadoSenal(val conexion: Conexion, val restanteMs: Long = 0) {
    /** Segundos que quedan de la ventana, para la cuenta regresiva de «Esperando rival». */
    val restanteS: Long get() = (restanteMs + 999) / 1000
}

/**
 * Señal de vida del duelo en vivo (T-40, RNF-12, SRS 3.2.4). Cada app publica su avance con la hora
 * del servidor cada 2 s. Un jugador está sin señal cuando no llega nada suyo durante 5 s seguidos, y
 * desde ahí tiene 15 s para volver; si no vuelve, es abandono. Cerrar la app o mandarla a segundo
 * plano cuenta igual que perder la conexión, porque deja de enviar la señal.
 */
object SenalDeVida {
    const val INTERVALO_MS = 2_000L
    const val SIN_SENAL_MS = 5_000L
    const val VENTANA_MS = 15_000L

    /** Tiempo total sin señal tras el cual se declara abandono: 5 s + 15 s. */
    const val ABANDONO_MS = SIN_SENAL_MS + VENTANA_MS

    fun estado(ultimaSenalMs: Long, ahoraMs: Long): EstadoSenal {
        val sinSenal = (ahoraMs - ultimaSenalMs).coerceAtLeast(0)
        return when {
            sinSenal < SIN_SENAL_MS -> EstadoSenal(Conexion.CONECTADO)
            sinSenal < ABANDONO_MS -> EstadoSenal(Conexion.SIN_SENAL, ABANDONO_MS - sinSenal)
            else -> EstadoSenal(Conexion.VENCIDA)
        }
    }

    /** Toca enviar otra señal: pasaron 2 s desde la última. */
    fun tocaLatido(ultimoEnvioMs: Long, ahoraMs: Long): Boolean = ahoraMs - ultimoEnvioMs >= INTERVALO_MS
}

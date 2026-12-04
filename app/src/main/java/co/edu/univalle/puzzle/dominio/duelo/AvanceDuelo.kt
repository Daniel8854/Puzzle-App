package co.edu.univalle.puzzle.dominio.duelo

import co.edu.univalle.puzzle.motor.Puntaje

/**
 * Avance de un jugador durante el duelo en vivo (T-39, RF-27). Cada uno lo publica en
 * «duelos/{id}/vivo/{uid}» al mover una pieza y el rival lo ve con un retraso menor a 1 s (RNF-03).
 */
data class AvanceDuelo(
    val piezas: Int,
    val total: Int,
    val movimientos: Int,
    val tiempoMs: Long,
    val pistas: Int
) {
    val progreso: Float get() = if (total == 0) 0f else piezas.toFloat() / total

    /** Puntos que tendría si completara ahora, con la fórmula de SRS 3.2.3 (RF-27). */
    fun puntosEstimados(dificultad: Int): Int = Puntaje.calcular(dificultad, true, tiempoMs, movimientos, pistas)

    companion object {
        fun inicial(dificultad: Int) = AvanceDuelo(0, dificultad * dificultad - 1, 0, 0, 0)
    }
}

/** Textos de la tarjeta «Actividad del rival» de la pantalla 08. */
object ActividadRival {
    /** «Laura tiene 9 de 15 piezas en su lugar». */
    fun texto(nombre: String, avance: AvanceDuelo?): String =
        if (avance == null) "$nombre está empezando"
        else "$nombre tiene ${avance.piezas} de ${avance.total} piezas en su lugar"

    /** «hace 1 s», «hace 12 s» o «hace 2 min». */
    fun hace(ms: Long): String {
        val s = (ms / 1000).coerceAtLeast(0)
        return if (s < 60) "hace ${s.coerceAtLeast(1)} s" else "hace ${s / 60} min"
    }

    /** Envío del avance: como mucho uno cada este tiempo, para no gastar escrituras (plan Spark). */
    const val ENVIO_MIN_MS = 300L
}

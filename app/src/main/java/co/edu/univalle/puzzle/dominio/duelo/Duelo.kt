package co.edu.univalle.puzzle.dominio.duelo

enum class EstadoDuelo(val clave: String) {
    ESPERANDO("esperando"),
    SALA("sala"),
    EN_CURSO("en_curso"),
    FINALIZADO("finalizado"),
    CANCELADO("cancelado");

    val esFinal: Boolean get() = this == FINALIZADO || this == CANCELADO

    companion object {
        fun desde(clave: String?): EstadoDuelo? = entries.firstOrNull { it.clave == clave }
    }
}

enum class MotivoDuelo(val clave: String) {
    VICTORIA("victoria"),
    EMPATE("empate"),
    ABANDONO("abandono"),
    RECHAZADO("rechazado"),
    CANCELADO_POR_RETADOR("cancelado_por_retador"),
    SIN_RESPUESTA("sin_respuesta"),
    SALA_VENCIDA("sala_vencida"),
    SIN_SENAL("sin_senal")
}

enum class Actor { RETADOR, RETADO, SERVIDOR }

data class ResultadoDuelo(
    val completado: Boolean,
    val tiempoMs: Long,
    val movimientos: Int,
    val piezasEnSuLugar: Int,
    val puntos: Int = 0
)

data class Duelo(
    val id: String,
    val retador: String,
    val retado: String,
    val estado: EstadoDuelo,
    val dificultad: Int,
    val imagenId: String,
    val semilla: Long,
    val actualizadoEnMs: Long,
    val motivo: MotivoDuelo? = null,
    val ganador: String? = null,
    val alAzar: Boolean = false
)

object ReglasDuelo {
    const val ESPERA_RESPUESTA_MS = 2 * 60_000L

    const val ESPERA_SALA_MS = 30_000L

    fun permitida(de: EstadoDuelo, a: EstadoDuelo, actor: Actor): Boolean = when (de to a) {
        EstadoDuelo.ESPERANDO to EstadoDuelo.SALA -> actor == Actor.RETADO
        EstadoDuelo.ESPERANDO to EstadoDuelo.CANCELADO -> true
        EstadoDuelo.SALA to EstadoDuelo.EN_CURSO -> actor != Actor.SERVIDOR
        EstadoDuelo.SALA to EstadoDuelo.CANCELADO -> true
        EstadoDuelo.EN_CURSO to EstadoDuelo.FINALIZADO -> actor != Actor.SERVIDOR
        else -> false
    }

    fun vencido(duelo: Duelo, ahoraMs: Long): MotivoDuelo? {
        val transcurrido = ahoraMs - duelo.actualizadoEnMs
        return when {
            duelo.estado == EstadoDuelo.ESPERANDO && transcurrido >= ESPERA_RESPUESTA_MS -> MotivoDuelo.SIN_RESPUESTA
            duelo.estado == EstadoDuelo.SALA && transcurrido >= ESPERA_SALA_MS -> MotivoDuelo.SALA_VENCIDA
            else -> null
        }
    }

    fun ganador(retador: ResultadoDuelo?, retado: ResultadoDuelo?): Actor? {
        val a = retador?.completado == true
        val b = retado?.completado == true
        return when {
            a && !b -> Actor.RETADOR
            b && !a -> Actor.RETADO
            !a -> null
            retador!!.puntos != retado!!.puntos -> if (retador.puntos > retado.puntos) Actor.RETADOR else Actor.RETADO
            retador.tiempoMs != retado.tiempoMs -> if (retador.tiempoMs < retado.tiempoMs) Actor.RETADOR else Actor.RETADO
            else -> null
        }
    }

    const val MARGEN_CIERRE_MS = 15_000L

    fun tiempoAgotado(duelo: Duelo, ahoraMs: Long, limiteMs: Long): Boolean =
        duelo.estado == EstadoDuelo.EN_CURSO && ahoraMs > duelo.actualizadoEnMs + limiteMs + MARGEN_CIERRE_MS

    fun claveGanador(duelo: Duelo, actor: Actor?): String = when (actor) {
        Actor.RETADOR -> duelo.retador
        Actor.RETADO -> duelo.retado
        else -> EMPATE
    }

    const val EMPATE = "empate"

    fun ganadorPorAbandono(quienAbandona: Actor): Actor =
        if (quienAbandona == Actor.RETADOR) Actor.RETADO else Actor.RETADOR
}

object TrofeosDuelo {
    const val VICTORIA = 30
    const val EMPATE = 10
    const val DERROTA = 0

    fun para(uid: String, duelo: Duelo): Int = when {
        duelo.estado != EstadoDuelo.FINALIZADO -> 0
        duelo.ganador == uid -> VICTORIA
        duelo.ganador == ReglasDuelo.EMPATE -> EMPATE
        else -> DERROTA
    }
}

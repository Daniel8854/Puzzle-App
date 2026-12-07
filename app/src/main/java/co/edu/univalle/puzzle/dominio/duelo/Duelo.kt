package co.edu.univalle.puzzle.dominio.duelo

/**
 * Estados del duelo VS (T-75). Así se guardan en «duelos/{id}.estado».
 *
 *   ESPERANDO ──aceptar──▶ SALA ──los dos listos──▶ EN_CURSO ──▶ FINALIZADO
 *       │                    │                         │
 *       └──rechazar/cancelar/2 min──▶ CANCELADO ◀──30 s─┘ (sala)
 *
 * FINALIZADO y CANCELADO son finales. Con el plan Spark no hay servidor: cualquiera de los dos pasa
 * el duelo a FINALIZADO, y las reglas de Firestore solo lo aceptan con el ganador que sale de los
 * resultados guardados, o por abandono (T-80, RNF-16).
 */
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

/** Por qué terminó o se canceló el duelo. */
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

/** Quién hace el cambio de estado. */
enum class Actor { RETADOR, RETADO, SERVIDOR }

/** Resultado de un jugador en el duelo, con sus puntos de la fórmula de SRS 3.2.3. */
data class ResultadoDuelo(
    val completado: Boolean,
    val tiempoMs: Long,
    val movimientos: Int,
    val piezasEnSuLugar: Int,
    val puntos: Int = 0
)

/**
 * Duelo entre dos amigos (RF-25). Los dos juegan la misma imagen, la misma dificultad y la misma
 * mezcla ([semilla]), así el tablero es idéntico.
 */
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
    val ganador: String? = null
)

object ReglasDuelo {

    /** Tiempo que tiene el retado para responder el desafío. */
    const val ESPERA_RESPUESTA_MS = 2 * 60_000L

    /** Tiempo máximo en la sala antes de empezar. */
    const val ESPERA_SALA_MS = 30_000L

    /** Transiciones permitidas y quién puede hacer cada una. Lo demás se rechaza. */
    fun permitida(de: EstadoDuelo, a: EstadoDuelo, actor: Actor): Boolean = when (de to a) {
        EstadoDuelo.ESPERANDO to EstadoDuelo.SALA -> actor == Actor.RETADO
        EstadoDuelo.ESPERANDO to EstadoDuelo.CANCELADO -> true
        EstadoDuelo.SALA to EstadoDuelo.EN_CURSO -> actor != Actor.SERVIDOR
        EstadoDuelo.SALA to EstadoDuelo.CANCELADO -> true
        // Sin servidor (plan Spark) lo cierra cualquiera de los dos; las reglas revisan el ganador.
        EstadoDuelo.EN_CURSO to EstadoDuelo.FINALIZADO -> actor != Actor.SERVIDOR
        else -> false
    }

    /**
     * Motivo para cancelar un duelo que se quedó esperando demasiado, o null si sigue a tiempo.
     * Lo aplica cualquiera de los dos jugadores; las reglas de Firestore revisan los mismos tiempos.
     */
    fun vencido(duelo: Duelo, ahoraMs: Long): MotivoDuelo? {
        val transcurrido = ahoraMs - duelo.actualizadoEnMs
        return when {
            duelo.estado == EstadoDuelo.ESPERANDO && transcurrido >= ESPERA_RESPUESTA_MS -> MotivoDuelo.SIN_RESPUESTA
            duelo.estado == EstadoDuelo.SALA && transcurrido >= ESPERA_SALA_MS -> MotivoDuelo.SALA_VENCIDA
            else -> null
        }
    }

    /**
     * Quién gana (RF-30, SRS 3.2.4), igual que las reglas de Firestore:
     * 1. Quien completa gana a quien no completa, sin importar los puntos.
     * 2. Si los dos completan, gana quien tiene más puntos; con los mismos puntos, el menor tiempo.
     * 3. Si ninguno completa, o todo es igual, es empate y devuelve null.
     * Un resultado null es de quien no alcanzó a subirlo: cuenta como no completado.
     */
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

    /** Margen tras el límite de tiempo antes de cerrar un duelo sin el resultado del rival. */
    const val MARGEN_CIERRE_MS = 15_000L

    /** El duelo ya puede cerrarse sin esperar al rival: pasó el límite de la dificultad (RF-20). */
    fun tiempoAgotado(duelo: Duelo, ahoraMs: Long, limiteMs: Long): Boolean =
        duelo.estado == EstadoDuelo.EN_CURSO && ahoraMs > duelo.actualizadoEnMs + limiteMs + MARGEN_CIERRE_MS

    /** Valor de «ganador» en Firestore: el uid del ganador o «empate». */
    fun claveGanador(duelo: Duelo, actor: Actor?): String = when (actor) {
        Actor.RETADOR -> duelo.retador
        Actor.RETADO -> duelo.retado
        else -> EMPATE
    }

    const val EMPATE = "empate"

    /** Si un jugador abandona, gana el otro. */
    fun ganadorPorAbandono(quienAbandona: Actor): Actor =
        if (quienAbandona == Actor.RETADOR) Actor.RETADO else Actor.RETADOR
}

/** Trofeos de la temporada por duelo (SRS 3.2.4, RF-31). Un duelo cancelado no da trofeos. */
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

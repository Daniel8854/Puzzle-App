package co.edu.univalle.puzzle.dominio.partidas

import co.edu.univalle.puzzle.dominio.ranking.Temporada

/** Estado de una partida guardada en el teléfono respecto a la nube (T-35). Así se guarda en Room. */
object EstadoNube {
    /** Falta subirla: se jugó sin conexión o la subida falló. */
    const val PENDIENTE = 0
    const val SUBIDA = 1
    /** No cuenta para el ranking (invitado, foto propia, sin completar, alterada o de una temporada cerrada). */
    const val NO_CUENTA = 2
}

/** Qué hacer con una partida pendiente al sincronizar. */
sealed interface Decision {
    data class Subir(val partida: PartidaNube) : Decision
    /** No se sube nunca: se marca para no volver a revisarla. */
    data object Descartar : Decision
    /** Es de otra cuenta: se deja para cuando esa cuenta inicie sesión. */
    data object Esperar : Decision
}

/**
 * Juego sin conexión (T-35, RNF-13): Clásico y Contrarreloj se guardan siempre en el teléfono y se
 * suben al recuperar la conexión. Una partida suma a la temporada del mes en que se jugó, solo si esa
 * temporada sigue abierta al sincronizar (SRS 3.2.6).
 */
object Sincronizacion {

    fun decidir(
        uid: String,
        cuentaId: String,
        modo: String,
        dificultad: Int,
        imagenId: String,
        completada: Boolean,
        semilla: Long,
        registro: String,
        movimientos: Int,
        tiempoMs: Long,
        pistas: Int,
        jugadaEn: Long,
        ahoraMs: Long
    ): Decision {
        if (cuentaId != uid) return Decision.Esperar
        if (Temporada.clave(jugadaEn) != Temporada.clave(ahoraMs)) return Decision.Descartar
        val v = ValidacionPartida.validar(
            uid, modo, dificultad, imagenId, completada, semilla, registro, movimientos, tiempoMs, pistas, jugadaEn
        )
        return if (v is Validacion.Lista) Decision.Subir(v.partida) else Decision.Descartar
    }
}

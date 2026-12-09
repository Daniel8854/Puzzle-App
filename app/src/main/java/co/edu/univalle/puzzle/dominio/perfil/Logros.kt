package co.edu.univalle.puzzle.dominio.perfil

import co.edu.univalle.puzzle.motor.FinPartida
import co.edu.univalle.puzzle.motor.ResultadoPartida

/** Catálogo de logros de SRS 3.2.7 (T-59, RF-46). El id se guarda en el teléfono: no se cambia. */
enum class Logro(val id: String, val nombre: String, val condicion: String, val icono: String) {
    PRIMER_PASO("primer_paso", "Primer paso", "Completar la primera partida", "🧩"),
    RELAMPAGO("relampago", "Relámpago", "Completar un 3×3 en menos de 60 s", "⚡"),
    SIN_AYUDA("sin_ayuda", "Sin ayuda", "Completar un 4×4 sin usar pistas", "🧠"),
    GRAN_RETO("gran_reto", "Gran reto", "Completar un 5×5", "🏔"),
    CONTRA_EL_RELOJ("contra_el_reloj", "Contra el reloj", "Completar una partida Contrarreloj antes de que se agote el tiempo", "⏱"),
    CONSTANTE("constante", "Constante", "Jugar 7 días consecutivos", "🔥"),
    PRIMERA_VICTORIA("primera_victoria", "Primera victoria", "Ganar el primer Duelo VS", "⚔"),
    RIVAL_TEMIBLE("rival_temible", "Rival temible", "Ganar 10 duelos VS", "🏆");

    companion object {
        fun desde(id: String): Logro? = entries.firstOrNull { it.id == id }
    }
}

/**
 * Condiciones de los logros (T-59, RF-46). Se revisan al terminar una partida (pantalla 06, RF-21) o
 * un duelo (pantalla 09, RF-31); cada logro se otorga una sola vez.
 */
object ReglasLogros {
    const val RELAMPAGO_MS = 60_000L
    const val DIAS_CONSTANTE = 7
    const val VICTORIAS_TEMIBLE = 10

    /** Logros que cumple una partida terminada; [racha] son los días seguidos jugando contando esta. */
    fun porPartida(modo: String, dificultad: Int, r: ResultadoPartida, racha: Int): Set<Logro> {
        val completada = r.fin == FinPartida.COMPLETADA
        return buildSet {
            if (completada) add(Logro.PRIMER_PASO)
            if (completada && dificultad == 3 && r.tiempoMs < RELAMPAGO_MS) add(Logro.RELAMPAGO)
            if (completada && dificultad == 4 && r.pistas == 0) add(Logro.SIN_AYUDA)
            if (completada && dificultad == 5) add(Logro.GRAN_RETO)
            if (completada && modo == "contrarreloj") add(Logro.CONTRA_EL_RELOJ)
            if (racha >= DIAS_CONSTANTE) add(Logro.CONSTANTE)
        }
    }

    /** Logros de duelo según las victorias VS acumuladas. */
    fun porVictorias(victorias: Int): Set<Logro> = buildSet {
        if (victorias >= 1) add(Logro.PRIMERA_VICTORIA)
        if (victorias >= VICTORIAS_TEMIBLE) add(Logro.RIVAL_TEMIBLE)
    }

    /** Solo los que aún no tenía, en el orden del catálogo. */
    fun nuevos(cumplidos: Set<Logro>, obtenidos: Set<String>): List<Logro> =
        Logro.entries.filter { it in cumplidos && it.id !in obtenidos }
}

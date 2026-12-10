package co.edu.univalle.puzzle.dominio.duelo

import co.edu.univalle.puzzle.motor.Dificultad
import co.edu.univalle.puzzle.motor.Partida

/** Las listas de la pantalla 17 · Mis duelos (T-36, T-37). */
data class ListaDuelos(
    val recibidos: List<Duelo> = emptyList(),
    val enviados: List<Duelo> = emptyList(),
    val historial: List<Duelo> = emptyList()
)

/** Por qué un desafío recibido ya no se puede aceptar (pantalla 15c). */
enum class NoDisponible(val titulo: String) {
    EXPIRO("El desafío expiró"),
    CANCELADO("El desafío fue cancelado"),
    YA_RESPONDIDO("Ya respondiste este desafío")
}

/**
 * Reglas de los desafíos que ve la app (RF-23, RF-24). Los tiempos son los de [ReglasDuelo] y las
 * reglas de Firestore los vuelven a revisar.
 */
object Desafios {

    /** Cuánto falta para que el desafío o la sala venzan; 0 si ya vencieron o no esperan nada. */
    fun restanteMs(duelo: Duelo, ahoraMs: Long): Long {
        val espera = when (duelo.estado) {
            EstadoDuelo.ESPERANDO -> ReglasDuelo.ESPERA_RESPUESTA_MS
            EstadoDuelo.SALA -> ReglasDuelo.ESPERA_SALA_MS
            else -> return 0
        }
        return (duelo.actualizadoEnMs + espera - ahoraMs).coerceAtLeast(0)
    }

    private fun vigente(d: Duelo, ahoraMs: Long) = ReglasDuelo.vencido(d, ahoraMs) == null

    /** Arma las listas de Mis duelos: recibidos y enviados vigentes, y el historial de terminados. */
    fun lista(duelos: List<Duelo>, uid: String, ahoraMs: Long): ListaDuelos = ListaDuelos(
        recibidos = duelos
            .filter { it.retado == uid && it.estado == EstadoDuelo.ESPERANDO && vigente(it, ahoraMs) }
            .sortedBy { restanteMs(it, ahoraMs) },
        // Los enviados muestran los que esperan respuesta y los rechazados de los últimos 10 minutos.
        enviados = duelos
            .filter {
                it.retador == uid && (
                    (it.estado == EstadoDuelo.ESPERANDO && vigente(it, ahoraMs)) ||
                        (it.motivo == MotivoDuelo.RECHAZADO && ahoraMs - it.actualizadoEnMs < 10 * 60_000L)
                    )
            }
            .sortedByDescending { it.actualizadoEnMs },
        historial = duelos.filter { it.estado == EstadoDuelo.FINALIZADO }.sortedByDescending { it.actualizadoEnMs }
    )

    /**
     * Duelo vigente del jugador: un desafío enviado sin respuesta, una sala o una partida en curso.
     * Con uno así no puede retar a nadie más (RF-23).
     */
    fun activo(duelos: List<Duelo>, uid: String, ahoraMs: Long): Duelo? = duelos.firstOrNull {
        (it.retador == uid || it.retado == uid) && when (it.estado) {
            EstadoDuelo.ESPERANDO -> it.retador == uid && vigente(it, ahoraMs)
            EstadoDuelo.SALA -> vigente(it, ahoraMs)
            EstadoDuelo.EN_CURSO -> true
            else -> false
        }
    }

    /** Si el retado todavía puede aceptar el desafío; si no, por qué (15c). */
    fun disponibilidad(duelo: Duelo, uid: String, ahoraMs: Long): NoDisponible? = when {
        duelo.estado == EstadoDuelo.ESPERANDO && duelo.retado == uid ->
            if (vigente(duelo, ahoraMs)) null else NoDisponible.EXPIRO
        duelo.motivo == MotivoDuelo.SIN_RESPUESTA -> NoDisponible.EXPIRO
        duelo.motivo == MotivoDuelo.CANCELADO_POR_RETADOR -> NoDisponible.CANCELADO
        else -> NoDisponible.YA_RESPONDIDO
    }

    /** «1:45». */
    fun formatoRestante(ms: Long): String {
        val s = (ms + 999) / 1000
        return "%d:%02d".format(s / 60, s % 60)
    }

    /** «Expiró hace 10 s» o «Expiró hace 3 min». */
    fun haceCuanto(ms: Long): String {
        val s = ms / 1000
        return if (s < 60) "Expiró hace $s s" else "Expiró hace ${s / 60} min"
    }

    fun nivel(tamano: Int): Dificultad = Dificultad.entries.firstOrNull { it.tamano == tamano } ?: Dificultad.MEDIO

    /** «4×4 Medio». */
    fun etiqueta(tamano: Int): String = "${tamano}×$tamano ${
        when (nivel(tamano)) {
            Dificultad.FACIL -> "Fácil"
            Dificultad.MEDIO -> "Medio"
            Dificultad.DIFICIL -> "Difícil"
        }
    }"

    /** Límite del duelo: el de Contrarreloj de esa dificultad (RF-20). «10 min». */
    fun limite(tamano: Int): String = "${Partida.limiteContrarreloj(nivel(tamano)) / 60_000} min"

    fun piezas(tamano: Int): Int = tamano * tamano - 1
}

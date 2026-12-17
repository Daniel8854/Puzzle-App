package co.edu.univalle.puzzle.motor

/** Un movimiento válido: la posición tocada y el instante de la partida (sin pausas) en que se hizo. */
data class Movimiento(val posicion: Int, val enMs: Long)

/**
 * Registro de movimientos (T-72, RNF-16). Se guarda como texto corto para subirlo con el
 * resultado: «posición@ms» separados por «;». Ejemplo: «7@820;8@1430».
 */
object RegistroMovimientos {

    fun codificar(movimientos: List<Movimiento>): String =
        movimientos.joinToString(";") { "${it.posicion}@${it.enMs}" }

    /** Devuelve null si el texto está mal formado. */
    fun decodificar(texto: String): List<Movimiento>? {
        if (texto.isBlank()) return emptyList()
        return texto.split(";").map { parte ->
            val (posicion, enMs) = parte.split("@").takeIf { it.size == 2 } ?: return null
            Movimiento(posicion.toIntOrNull() ?: return null, enMs.toLongOrNull() ?: return null)
        }
    }
}

/** Lo que queda al reproducir una partida válida. */
data class Reproducida(
    val tablero: Tablero,
    val completada: Boolean,
    val movimientos: Int,
    val tiempoMs: Long
)

enum class MotivoInvalida {
    REGISTRO_ILEGIBLE,
    MOVIMIENTO_ILEGAL,
    TIEMPO_HACIA_ATRAS,
    DEMASIADO_RAPIDO,
    FUERA_DEL_LIMITE,
    MOVIMIENTOS_DESPUES_DE_TERMINAR,
    TIEMPO_FINAL_INCOHERENTE
}

sealed interface Veredicto {
    data class Valida(val partida: Reproducida) : Veredicto
    data class Invalida(val motivo: MotivoInvalida) : Veredicto
}

/**
 * Reproduce una partida desde su tablero inicial para comprobar que el resultado es real (T-72).
 * Con el plan Spark no hay servidor que lo haga: lo usa la validación de partidas (T-79) y el
 * teléfono del rival en los duelos. Rechaza movimientos ilegales, tiempos que retroceden, toques
 * imposibles de tan rápidos, movimientos después de terminar y tiempos finales que no cuadran.
 */
object Reproduccion {

    /** Tiempo mínimo entre dos movimientos de una persona (valor propuesto). */
    const val MS_MINIMOS_POR_MOVIMIENTO = 50L

    fun reproducir(inicial: Tablero, movimientos: List<Movimiento>, tiempoFinalMs: Long, limiteMs: Long? = null): Veredicto {
        var tablero = inicial
        var anteriorMs = 0L
        for ((i, movimiento) in movimientos.withIndex()) {
            if (tablero.estaResuelto()) return Veredicto.Invalida(MotivoInvalida.MOVIMIENTOS_DESPUES_DE_TERMINAR)
            if (movimiento.enMs < anteriorMs) return Veredicto.Invalida(MotivoInvalida.TIEMPO_HACIA_ATRAS)
            if (movimiento.enMs - (if (i == 0) 0 else anteriorMs) < MS_MINIMOS_POR_MOVIMIENTO) {
                return Veredicto.Invalida(MotivoInvalida.DEMASIADO_RAPIDO)
            }
            if (limiteMs != null && movimiento.enMs > limiteMs) return Veredicto.Invalida(MotivoInvalida.FUERA_DEL_LIMITE)
            tablero = tablero.mover(movimiento.posicion) ?: return Veredicto.Invalida(MotivoInvalida.MOVIMIENTO_ILEGAL)
            anteriorMs = movimiento.enMs
        }
        val completada = tablero.estaResuelto()
        val tiempoCoherente = when {
            // La partida termina en el instante del último movimiento.
            completada -> tiempoFinalMs == anteriorMs
            limiteMs != null -> tiempoFinalMs in anteriorMs..limiteMs
            else -> tiempoFinalMs >= anteriorMs
        }
        if (!tiempoCoherente) return Veredicto.Invalida(MotivoInvalida.TIEMPO_FINAL_INCOHERENTE)
        return Veredicto.Valida(Reproducida(tablero, completada, movimientos.size, tiempoFinalMs))
    }

    /** Reproduce desde la semilla, como en un duelo: el tablero inicial se arma igual que en T-23. */
    fun reproducir(tamano: Int, semilla: Long, registro: String, tiempoFinalMs: Long, limiteMs: Long? = null): Veredicto {
        val movimientos = RegistroMovimientos.decodificar(registro)
            ?: return Veredicto.Invalida(MotivoInvalida.REGISTRO_ILEGIBLE)
        return reproducir(TableroInicial.generar(tamano, semilla).tablero, movimientos, tiempoFinalMs, limiteMs)
    }
}

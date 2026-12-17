package co.edu.univalle.puzzle.motor

/**
 * Tablero con el que empieza una partida (T-23, RF-09 y RF-25).
 *
 * Un tablero inicial es válido si tiene solución, no empieza resuelto y está bien desordenado:
 * como mucho la mitad de las piezas en su lugar. Si una mezcla no cumple, se vuelve a mezclar con
 * una semilla derivada de la original, así la misma semilla sigue dando siempre el mismo tablero
 * en los dos teléfonos de un duelo.
 */
object TableroInicial {

    private const val INTENTOS_MAXIMOS = 1_000

    /** Piezas en su lugar que se toleran al empezar. */
    fun piezasEnSuLugarPermitidas(tamano: Int): Int = (tamano * tamano - 1) / 2

    fun esValido(tablero: Tablero): Boolean =
        Mezcla.tieneSolucion(tablero) &&
            !tablero.estaResuelto() &&
            tablero.piezasEnSuLugar() <= piezasEnSuLugarPermitidas(tablero.tamano)

    /** Mezcla validada para [tamano] y [semilla], con el camino que la produjo. */
    fun generar(tamano: Int, semilla: Long): Mezclado {
        for (intento in 0 until INTENTOS_MAXIMOS) {
            val mezclado = Mezcla.mezclarConCamino(tamano, semillaDelIntento(semilla, intento))
            if (esValido(mezclado.tablero)) return mezclado
        }
        error("No se pudo generar un tablero válido de $tamano×$tamano")
    }

    fun generar(dificultad: Dificultad, semilla: Long): Mezclado = generar(dificultad.tamano, semilla)

    /**
     * Revisa un tablero que llega de afuera (por ejemplo, el de un duelo). Devuelve el tablero si
     * es válido o null si no lo es: tamaño o casillas incorrectas, sin solución, resuelto o casi resuelto.
     */
    fun validarRecibido(tamano: Int, casillas: List<Int>): Tablero? =
        runCatching { Tablero.desde(tamano, casillas) }.getOrNull()?.takeIf { esValido(it) }

    /** Verdadero si [casillas] es exactamente el tablero que produce [semilla] (RF-25). */
    fun coincide(tamano: Int, semilla: Long, casillas: List<Int>): Boolean =
        generar(tamano, semilla).tablero.comoLista() == casillas

    private fun semillaDelIntento(semilla: Long, intento: Int): Long =
        if (intento == 0) semilla else semilla * 31 + intento
}

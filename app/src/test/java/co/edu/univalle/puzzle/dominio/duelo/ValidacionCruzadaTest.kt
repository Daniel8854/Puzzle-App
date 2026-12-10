package co.edu.univalle.puzzle.dominio.duelo

import co.edu.univalle.puzzle.motor.Dificultad
import co.edu.univalle.puzzle.motor.Movimiento
import co.edu.univalle.puzzle.motor.Puntaje
import co.edu.univalle.puzzle.motor.RegistroMovimientos
import co.edu.univalle.puzzle.motor.TableroInicial
import co.edu.univalle.puzzle.motor.posicionesMovibles
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-41 (RNF-16): cada teléfono reproduce el resultado del rival y el duelo se confirma con los dos. */
class ValidacionCruzadaTest {
    private val duelo = Duelo("d1", "ana", "luis", EstadoDuelo.FINALIZADO, 3, "img", 77, 0, MotivoDuelo.VICTORIA, "ana")

    /** Un movimiento legal del 3×3 de la semilla 77, sin completar. */
    private fun sinCompletar(): ResultadoSubido {
        val pieza = TableroInicial.generar(Dificultad.FACIL, 77L).tablero.posicionesMovibles().first()
        val registro = RegistroMovimientos.codificar(listOf(Movimiento(pieza, 400)))
        return ResultadoSubido(false, 1, 5_000, 0, 0, registro)
    }

    @Test
    fun `un resultado que se reproduce igual es valido`() {
        assertTrue(ValidacionCruzada.valida(duelo, sinCompletar()))
    }

    @Test
    fun `si el rival no subio resultado no hay nada que contradecir`() {
        assertTrue(ValidacionCruzada.valida(duelo, null))
    }

    @Test
    fun `se rechaza si no cuadran movimientos, puntos, pistas, registro o limite`() {
        val r = sinCompletar()
        assertFalse(ValidacionCruzada.valida(duelo, r.copy(movimientos = 2)))
        assertFalse(ValidacionCruzada.valida(duelo, r.copy(puntos = 900)))
        assertFalse(ValidacionCruzada.valida(duelo, r.copy(completada = true, puntos = Puntaje.calcular(3, true, 5_000, 1, 0))))
        assertFalse(ValidacionCruzada.valida(duelo, r.copy(pistas = 9)))
        assertFalse(ValidacionCruzada.valida(duelo, r.copy(registro = "basura")))
        assertFalse(ValidacionCruzada.valida(duelo, r.copy(tiempoMs = 400_000)))
    }

    @Test
    fun `confirmado solo cuando los dos telefonos validaron`() {
        assertEquals(EstadoValidacion.VALIDANDO, ValidacionCruzada.estado(duelo, emptyMap(), false))
        assertEquals(EstadoValidacion.VALIDANDO, ValidacionCruzada.estado(duelo, mapOf("ana" to true), false))
        assertEquals(EstadoValidacion.CONFIRMADO, ValidacionCruzada.estado(duelo, mapOf("ana" to true, "luis" to true), false))
    }

    @Test
    fun `sin confirmar si alguno no cuadra o si la validacion del rival no llega`() {
        assertEquals(EstadoValidacion.SIN_CONFIRMAR, ValidacionCruzada.estado(duelo, mapOf("ana" to false), false))
        assertEquals(EstadoValidacion.SIN_CONFIRMAR, ValidacionCruzada.estado(duelo, mapOf("ana" to true), true))
    }

    @Test
    fun `abandono, falta de senal o cancelado no se validan`() {
        assertEquals(EstadoValidacion.NO_APLICA, ValidacionCruzada.estado(duelo.copy(motivo = MotivoDuelo.ABANDONO), emptyMap(), false))
        assertEquals(EstadoValidacion.NO_APLICA, ValidacionCruzada.estado(duelo.copy(motivo = MotivoDuelo.SIN_SENAL), emptyMap(), false))
        assertEquals(EstadoValidacion.NO_APLICA, ValidacionCruzada.estado(duelo.copy(estado = EstadoDuelo.CANCELADO), emptyMap(), false))
    }
}

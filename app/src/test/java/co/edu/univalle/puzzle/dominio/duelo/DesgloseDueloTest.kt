package co.edu.univalle.puzzle.dominio.duelo

import co.edu.univalle.puzzle.motor.Puntaje
import org.junit.Assert.assertEquals
import org.junit.Test

/** T-42 (RF-30, SRS 3.2.3): la tabla «Así se calcularon los puntos» y la cabecera de la pantalla 09. */
class DesgloseDueloTest {
    // 4×4: 2000 − 0,5·72 s − 1,5·48 mov = 1892; 2000 − 45 − 1,5·41 = 1893 (1893,5 hacia abajo).
    private val mio = ResultadoSubido(true, 48, 72_000, 0, 1892, "")
    private val rival = ResultadoSubido(true, 41, 90_000, 0, 1893, "")
    private val duelo = Duelo("d1", "ana", "luis", EstadoDuelo.FINALIZADO, 4, "img", 7, 0, MotivoDuelo.VICTORIA, "ana")

    @Test
    fun `cada fila muestra el descuento con los coeficientes de la dificultad`() {
        val f = DesgloseDuelo.filas(4, mio, rival)
        assertEquals(listOf("Base", "Tiempo", "Movimientos", "Pistas", "Total"), f.map { it.criterio })
        assertEquals(FilaDesglose("Base", null, CeldaDesglose("2.000"), CeldaDesglose("2.000")), f[0])
        assertEquals(FilaDesglose("Tiempo", "−0,5 por segundo", CeldaDesglose("−36", "1:12"), CeldaDesglose("−45", "1:30")), f[1])
        assertEquals(FilaDesglose("Movimientos", "−1,5 cada uno", CeldaDesglose("−72", "48 mov."), CeldaDesglose("−62", "41 mov.")), f[2])
        assertEquals(FilaDesglose("Pistas", "−100 cada una", CeldaDesglose("0", "Ninguna"), CeldaDesglose("0", "Ninguna")), f[3])
        assertEquals(FilaDesglose("Total", null, CeldaDesglose("1.892"), CeldaDesglose("1.893")), f[4])
    }

    @Test
    fun `las cifras de cada columna suman el total`() {
        fun numero(c: CeldaDesglose) = c.puntos.replace(".", "").replace('−', '-').toInt()
        for (dificultad in 3..5) for (mov in listOf(41, 77, 163)) for (ms in listOf(61_500L, 90_000L, 247_300L)) {
            val r = ResultadoSubido(true, mov, ms, 1, Puntaje.calcular(dificultad, true, ms, mov, 1), "")
            val columna = DesgloseDuelo.filas(dificultad, r, null).map { numero(it.mio) }
            assertEquals(columna.last(), columna.dropLast(1).sum())
        }
    }

    @Test
    fun `quien no termino ve lo que jugo con 0 puntos y quien no subio resultado aparece con raya`() {
        val f = DesgloseDuelo.filas(4, mio.copy(pistas = 2, puntos = 1692), rival.copy(completada = false, puntos = 0, pistas = 1))
        assertEquals(CeldaDesglose("−200", "2 pistas"), f[3].mio)
        assertEquals(
            listOf(
                CeldaDesglose("—"), CeldaDesglose("—", "1:30"), CeldaDesglose("—", "41 mov."), CeldaDesglose("—", "1 pista"),
                CeldaDesglose("0", "Sin terminar")
            ),
            f.map { it.delRival }
        )
        assertEquals(List(5) { CeldaDesglose("—") }, DesgloseDuelo.filas(4, mio, null).map { it.delRival })
        assertEquals("0", DesgloseDuelo.total(rival.copy(completada = false)))
        assertEquals("—", DesgloseDuelo.total(null))
    }

    @Test
    fun `explica por que quedo asi`() {
        val t = { d: Duelo, a: ResultadoSubido?, b: ResultadoSubido? -> TituloResultado.explicacion(d, "ana", a, b, "Laura") }
        val perdi = duelo.copy(ganador = "luis")
        val empate = duelo.copy(ganador = ReglasDuelo.EMPATE, motivo = MotivoDuelo.EMPATE)
        val sinTerminar = mio.copy(completada = false, puntos = 0)
        assertEquals("Te ganó por 1 punto", t(perdi, mio, rival))
        assertEquals("Ganaste por 192 puntos", t(duelo, mio, rival.copy(puntos = 1700)))
        assertEquals("Mismos puntos, pero tardaste menos", t(duelo, mio, rival.copy(puntos = 1892)))
        assertEquals("Terminaste el puzzle y Laura no", t(duelo, mio, null))
        assertEquals("Laura terminó el puzzle y tú no", t(perdi, sinTerminar, rival))
        assertEquals("Ninguno terminó el puzzle", t(empate, sinTerminar, sinTerminar))
        assertEquals(null, t(duelo.copy(motivo = MotivoDuelo.ABANDONO), mio, null))
    }

    @Test
    fun `la cabecera cambia segun el desenlace y la validacion`() {
        val t = { d: Duelo, v: EstadoValidacion -> TituloResultado.para(d, "ana", v, "Laura") }
        assertEquals("Validando resultado…", t(duelo, EstadoValidacion.VALIDANDO))
        assertEquals("Resultado sin confirmar", t(duelo, EstadoValidacion.SIN_CONFIRMAR))
        assertEquals("¡Ganaste el duelo!", t(duelo, EstadoValidacion.CONFIRMADO))
        assertEquals("Ganó Laura", t(duelo.copy(ganador = "luis"), EstadoValidacion.CONFIRMADO))
        assertEquals("¡Empate!", t(duelo.copy(ganador = ReglasDuelo.EMPATE, motivo = MotivoDuelo.EMPATE), EstadoValidacion.CONFIRMADO))
        assertEquals("¡Ganaste por abandono!", t(duelo.copy(motivo = MotivoDuelo.ABANDONO), EstadoValidacion.NO_APLICA))
        assertEquals("Duelo cancelado", t(duelo.copy(estado = EstadoDuelo.CANCELADO, ganador = null), EstadoValidacion.NO_APLICA))
    }

    @Test
    fun `el estado del abandono dice quien se fue (09d)`() {
        assertEquals("Laura abandonó el duelo", TituloResultado.abandono(duelo.copy(motivo = MotivoDuelo.ABANDONO), "ana", "Laura"))
        assertEquals("Abandonaste el duelo", TituloResultado.abandono(duelo.copy(motivo = MotivoDuelo.ABANDONO, ganador = "luis"), "ana", "Laura"))
        assertEquals("Laura perdió la conexión", TituloResultado.abandono(duelo.copy(motivo = MotivoDuelo.SIN_SENAL), "ana", "Laura"))
        assertEquals(null, TituloResultado.abandono(duelo, "ana", "Laura"))
    }
}

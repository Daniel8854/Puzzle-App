package co.edu.univalle.puzzle.dominio.duelo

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
        assertEquals(FilaDesglose("Base", null, "2000", "2000"), f[0])
        assertEquals(FilaDesglose("Tiempo", "0,5 pts/seg", "01:12 −36", "01:30 −45"), f[1])
        assertEquals(FilaDesglose("Movimientos", "1,5 pts/mov", "48 −72", "41 −61"), f[2])
        assertEquals(FilaDesglose("Pistas", "100 pts/pista", "0", "0"), f[3])
        assertEquals(FilaDesglose("Total", null, "1.892", "1.893"), f[4])
    }

    @Test
    fun `las pistas descuentan y quien no completo aparece con raya`() {
        val f = DesgloseDuelo.filas(4, mio.copy(pistas = 2), null)
        assertEquals("2 −200", f[3].mio)
        assertEquals(List(5) { "—" }, f.map { it.delRival })
        assertEquals("—", DesgloseDuelo.total(rival.copy(completada = false)))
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

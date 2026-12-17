package co.edu.univalle.puzzle.dominio.ranking

import org.junit.Assert.assertEquals
import org.junit.Test

/** T-83: los puntos de partidas y los trofeos de duelos se acumulan aparte en la temporada. */
class TotalTemporadaTest {

    @Test
    fun `las partidas suman puntos y los duelos trofeos`() {
        val t = TotalTemporada().conPartida(809).conPartida(1856).conDuelo(30).conDuelo(10)
        assertEquals(TotalTemporada(puntos = 2665, trofeos = 40), t)
    }

    @Test
    fun `el origen dice que se sumo`() {
        assertEquals("partida:ana_1", TotalTemporada.origenPartida("ana_1"))
        assertEquals("duelo:d1", TotalTemporada.origenDuelo("d1"))
    }

    @Test
    fun `la temporada cambia a medianoche de Colombia del ultimo dia`() {
        // 31 de diciembre de 2025, 23:59 en Colombia = 1 de enero de 2026, 04:59 UTC.
        assertEquals("2025-12", Temporada.clave(1_767_243_540_000))
        assertEquals("2026-01", Temporada.clave(1_767_243_600_000))
    }
}

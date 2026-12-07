package co.edu.univalle.puzzle.dominio.ranking

import org.junit.Assert.assertEquals
import org.junit.Test

/** T-56 (RF-44): cierre mensual en hora de Colombia y orden de la tabla archivada. */
class CierreTemporadaTest {

    // 31 de diciembre de 2025, 23:59 en Colombia.
    private val ultimoMinuto = 1_767_243_540_000L

    @Test
    fun `cierra a medianoche de Colombia del ultimo dia`() {
        assertEquals(1_767_243_600_000L, Temporada.cierreMs("2025-12"))
        assertEquals(60_000L, Temporada.restanteMs(ultimoMinuto))
        assertEquals("2026-01", Temporada.clave(Temporada.cierreMs("2025-12")))
    }

    @Test
    fun `la temporada anterior y su nombre`() {
        assertEquals("2025-12", Temporada.anterior("2026-01"))
        assertEquals("2025-11", Temporada.anterior("2025-12"))
        assertEquals("Diciembre 2025", Temporada.nombre("2025-12"))
    }

    @Test
    fun `texto del cierre`() {
        assertEquals("Cierra en menos de 1 h", Temporada.textoCierre(ultimoMinuto))
        assertEquals("Cierra en 5 h", Temporada.textoCierre(Temporada.cierreMs("2025-12") - 5 * 3_600_000))
        assertEquals("Cierra en 3 días", Temporada.textoCierre(Temporada.cierreMs("2025-12") - 3 * 86_400_000))
    }

    @Test
    fun `con el mismo total queda arriba quien llego primero`() {
        val tabla = Clasificacion.ordenar(
            listOf(FilaRanking("b", 900, 20), FilaRanking("a", 900, 10), FilaRanking("c", 1200, 30), FilaRanking("d", 100, 1))
        )
        assertEquals(listOf("c", "a", "b", "d"), tabla.map { it.fila.uid })
        assertEquals(listOf(1, 2, 3, 4), tabla.map { it.puesto })
        assertEquals(listOf("c", "a", "b"), Clasificacion.podio(tabla.map { it.fila }).map { it.fila.uid })
    }
}

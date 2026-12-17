package co.edu.univalle.puzzle.dominio.duelo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** T-36 y T-37: listas de Mis duelos, tiempos y disponibilidad del desafío. */
class DesafiosTest {

    private fun d(
        id: String, retador: String = "ana", retado: String = "luis", estado: EstadoDuelo = EstadoDuelo.ESPERANDO,
        actualizado: Long = 0, motivo: MotivoDuelo? = null
    ) = Duelo(id, retador, retado, estado, 4, "img", 1, actualizado, motivo)

    @Test
    fun `recibidos y enviados vigentes, y rechazados recientes`() {
        val duelos = listOf(
            d("r1", retador = "luis", retado = "ana", actualizado = 30_000),
            d("r2", retador = "sofia", retado = "ana", actualizado = 60_000),
            d("vencido", retador = "luis", retado = "ana", actualizado = -200_000),
            d("e1", actualizado = 50_000),
            d("rechazado", estado = EstadoDuelo.CANCELADO, motivo = MotivoDuelo.RECHAZADO, actualizado = 40_000),
            d("viejo", estado = EstadoDuelo.CANCELADO, motivo = MotivoDuelo.RECHAZADO, actualizado = -700_000),
            d("fin", estado = EstadoDuelo.FINALIZADO, actualizado = 10_000)
        )
        val l = Desafios.lista(duelos, "ana", 90_000)
        assertEquals(listOf("r1", "r2"), l.recibidos.map { it.id })
        assertEquals(listOf("e1", "rechazado"), l.enviados.map { it.id })
        assertEquals(listOf("fin"), l.historial.map { it.id })
    }

    @Test
    fun `con un desafio enviado o un duelo en curso no se puede retar`() {
        assertEquals("e1", Desafios.activo(listOf(d("e1")), "ana", 1_000)?.id)
        assertNull(Desafios.activo(listOf(d("e1")), "ana", 120_000))
        // Un desafío recibido no bloquea: se puede aceptar o retar a otro.
        assertNull(Desafios.activo(listOf(d("r", retador = "luis", retado = "ana")), "ana", 1_000))
        assertEquals("c", Desafios.activo(listOf(d("c", estado = EstadoDuelo.EN_CURSO)), "luis", 999_999)?.id)
    }

    @Test
    fun `el desafio recibido expira a los 2 minutos`() {
        val r = d("r", retador = "luis", retado = "ana")
        assertEquals(15_000, Desafios.restanteMs(r, 105_000))
        assertNull(Desafios.disponibilidad(r, "ana", 119_999))
        assertEquals(NoDisponible.EXPIRO, Desafios.disponibilidad(r, "ana", 120_000))
        assertEquals(NoDisponible.CANCELADO, Desafios.disponibilidad(r.copy(estado = EstadoDuelo.CANCELADO, motivo = MotivoDuelo.CANCELADO_POR_RETADOR), "ana", 0))
        assertEquals(NoDisponible.YA_RESPONDIDO, Desafios.disponibilidad(r.copy(estado = EstadoDuelo.SALA), "ana", 0))
    }

    @Test
    fun `textos de la pantalla`() {
        assertEquals("1:45", Desafios.formatoRestante(105_000))
        assertEquals("0:01", Desafios.formatoRestante(200))
        assertEquals("Expiró hace 10 s", Desafios.haceCuanto(10_400))
        assertEquals("4×4 Medio", Desafios.etiqueta(4))
        assertEquals("15 min", Desafios.limite(5))
        assertEquals(15, Desafios.piezas(4))
    }
}

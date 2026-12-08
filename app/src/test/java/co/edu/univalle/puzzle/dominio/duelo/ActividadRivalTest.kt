package co.edu.univalle.puzzle.dominio.duelo

import org.junit.Assert.assertEquals
import org.junit.Test

/** T-74 (RF-28, RF-29): avisos de la tarjeta «Actividad del rival» en las pantallas 08, 08b y 08c. */
class ActividadRivalTest {
    private val conectado = EstadoSenal(Conexion.CONECTADO)
    private val avance = AvanceDuelo(9, 15, 41, 58_000, 0)

    @Test
    fun `con los dos conectados se ve el avance del rival (08)`() {
        val a = ActividadRival.aviso("Laura", avance, conectado, conectado, 1_000)
        assertEquals(TipoAviso.RIVAL_JUGANDO, a.tipo)
        assertEquals("Laura tiene 9 de 15 piezas en su lugar", a.texto)
        assertEquals("hace 1 s", a.detalle)
    }

    @Test
    fun `rival sin senal muestra Esperando rival con la cuenta de 15 s (08b)`() {
        val rival = SenalDeVida.estado(0, 5_000)
        val a = ActividadRival.aviso("Laura", avance, rival, conectado, 6_000)
        assertEquals(TipoAviso.RIVAL_SIN_SENAL, a.tipo)
        assertEquals("Rival sin conexión · duelo continúa", a.texto)
        assertEquals("Esperando rival · 15 s", a.detalle)
        val luego = ActividadRival.aviso("Laura", avance, SenalDeVida.estado(0, 17_200), conectado, 0)
        assertEquals("Esperando rival · 3 s", luego.detalle)
    }

    @Test
    fun `sin conexion propia se avisa que la jugada se enviara al volver (08c)`() {
        val propia = SenalDeVida.estado(0, 6_000)
        val a = ActividadRival.aviso("Laura", avance, conectado, propia, 0)
        assertEquals(TipoAviso.SIN_CONEXION, a.tipo)
        assertEquals("Sin conexión · tu jugada se enviará al volver", a.texto)
    }

    @Test
    fun `la conexion propia tiene prioridad sobre la del rival`() {
        val sin = SenalDeVida.estado(0, 6_000)
        assertEquals(TipoAviso.SIN_CONEXION, ActividadRival.aviso("Laura", avance, sin, sin, 0).tipo)
    }

    @Test
    fun `antes del primer avance el rival esta empezando`() {
        val a = ActividadRival.aviso("Laura", null, conectado, conectado, 0)
        assertEquals("Laura está empezando", a.texto)
        assertEquals(null, a.detalle)
    }

    @Test
    fun `cuando vence la ventana se esta cerrando el duelo`() {
        val a = ActividadRival.aviso("Laura", avance, SenalDeVida.estado(0, 20_000), conectado, 0)
        assertEquals("Laura no volvió a tiempo", a.texto)
    }
}

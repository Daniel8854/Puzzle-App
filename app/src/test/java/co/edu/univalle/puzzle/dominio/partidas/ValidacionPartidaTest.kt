package co.edu.univalle.puzzle.dominio.partidas

import co.edu.univalle.puzzle.dominio.ranking.Temporada
import co.edu.univalle.puzzle.motor.MotivoInvalida
import co.edu.univalle.puzzle.motor.Movimiento
import co.edu.univalle.puzzle.motor.Pistas
import co.edu.univalle.puzzle.motor.Puntaje
import co.edu.univalle.puzzle.motor.RegistroMovimientos
import co.edu.univalle.puzzle.motor.TableroInicial
import co.edu.univalle.puzzle.motor.mover
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-79 (RNF-16): la app reproduce cada partida antes de subirla y recalcula los puntos. */
class ValidacionPartidaTest {

    /** Partida real resuelta siguiendo las pistas, un movimiento cada segundo. */
    private fun resuelta(tamano: Int, semilla: Long): Pair<String, Long> {
        val mezclado = TableroInicial.generar(tamano, semilla)
        var t = mezclado.tablero
        val jugadas = mutableListOf<Int>()
        while (!t.estaResuelto()) {
            val p = Pistas.siguiente(tamano, mezclado.camino, jugadas)!!
            t = t.mover(p)!!
            jugadas += p
        }
        val registro = jugadas.mapIndexed { i, p -> Movimiento(p, (i + 1) * 1000L) }
        return RegistroMovimientos.codificar(registro) to registro.last().enMs
    }

    private fun validar(
        semilla: Long = 3L, tamano: Int = 3, modo: String = "clasico", imagenId: String = "montanas",
        uid: String? = "ana", pistas: Int = 1, registroYTiempo: Pair<String, Long> = resuelta(tamano, semilla),
        movimientos: Int? = null, tiempoMs: Long? = null
    ): Validacion {
        val (registro, tiempo) = registroYTiempo
        val mov = movimientos ?: registro.split(';').size
        return ValidacionPartida.validar(uid, modo, tamano, imagenId, true, semilla, registro, mov, tiempoMs ?: tiempo, pistas, 1_764_633_600_000)
    }

    @Test
    fun `una partida real se valida y sus puntos se recalculan`() {
        val (registro, tiempo) = resuelta(3, 3L)
        val v = validar(registroYTiempo = registro to tiempo) as Validacion.Lista
        val p = v.partida
        val mov = registro.split(';').size
        assertEquals(Puntaje.calcular(3, true, tiempo, mov, 1), p.puntos)
        assertEquals("ana_1764633600000", p.id)
        assertEquals(p.temporada, p.campos()["temporada"])
        assertEquals(12, p.campos().size)
    }

    @Test
    fun `no suben las del invitado, con foto, sin completar o de otro modo`() {
        assertEquals(Validacion.Rechazada(NoSube.NO_CUENTA), validar(uid = null))
        assertEquals(Validacion.Rechazada(NoSube.NO_CUENTA), validar(imagenId = "foto:7"))
        assertEquals(Validacion.Rechazada(NoSube.NO_CUENTA), validar(modo = "duelo"))
        assertEquals(
            Validacion.Rechazada(NoSube.NO_CUENTA),
            ValidacionPartida.validar("ana", "clasico", 3, "montanas", false, 3L, "", 0, 0, 0, 0)
        )
    }

    @Test
    fun `una partida alterada no sube`() {
        val (registro, tiempo) = resuelta(3, 3L)
        // Otra semilla: los movimientos no resuelven ese tablero.
        assertTrue((validar(semilla = 4L, registroYTiempo = registro to tiempo) as Validacion.Rechazada).motivo == NoSube.INVALIDA)
        // Menos movimientos declarados que los del registro.
        assertEquals(NoSube.INVALIDA, (validar(registroYTiempo = registro to tiempo, movimientos = 2) as Validacion.Rechazada).motivo)
        // Tiempo final distinto al del último movimiento.
        assertEquals(
            Validacion.Rechazada(NoSube.INVALIDA, MotivoInvalida.TIEMPO_FINAL_INCOHERENTE),
            validar(registroYTiempo = registro to tiempo, tiempoMs = tiempo + 5)
        )
        assertEquals(NoSube.INVALIDA, (validar(pistas = 9) as Validacion.Rechazada).motivo)
    }

    @Test
    fun `contrarreloj fuera del limite no sube`() {
        val (registro, _) = resuelta(3, 3L)
        val lento = RegistroMovimientos.codificar(
            RegistroMovimientos.decodificar(registro)!!.mapIndexed { i, m -> m.copy(enMs = (i + 1) * 60_000L) }
        )
        val tiempo = lento.split(';').size * 60_000L
        assertTrue(validar(modo = "clasico", registroYTiempo = lento to tiempo) is Validacion.Lista)
        assertEquals(NoSube.INVALIDA, (validar(modo = "contrarreloj", registroYTiempo = lento to tiempo) as Validacion.Rechazada).motivo)
    }

    @Test
    fun `la temporada se cuenta en hora de Colombia`() {
        // 1 de diciembre de 2025 a las 03:00 UTC = 30 de noviembre a las 22:00 en Colombia.
        assertEquals("2025-11", Temporada.clave(1_764_558_000_000))
        // 1 de diciembre de 2025 a las 05:00 UTC = medianoche en Colombia.
        assertEquals("2025-12", Temporada.clave(1_764_565_200_000))
    }
}

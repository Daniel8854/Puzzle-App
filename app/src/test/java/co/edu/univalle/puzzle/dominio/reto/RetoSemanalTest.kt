package co.edu.univalle.puzzle.dominio.reto

import co.edu.univalle.puzzle.motor.Puntaje
import co.edu.univalle.puzzle.motor.TableroInicial
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneOffset

class RetoSemanalTest {

    private fun colombia(mes: Int, dia: Int, hora: Int, minuto: Int = 0): Long =
        LocalDateTime.of(2026, mes, dia, hora, minuto).toInstant(ZoneOffset.ofHours(-5)).toEpochMilli()

    @Test
    fun `es el mismo de lunes a domingo en hora de Colombia`() {
        val lunes = RetoSemanal.de(colombia(12, 14, 0))
        assertEquals(LocalDate.of(2026, 12, 14), lunes.lunes)
        assertEquals(lunes, RetoSemanal.de(colombia(12, 16, 21)))
        assertEquals(lunes, RetoSemanal.de(colombia(12, 20, 23, 59)))
        assertEquals(LocalDate.of(2026, 12, 21), RetoSemanal.de(colombia(12, 21, 0)).lunes)
    }

    @Test
    fun `todos reciben el mismo tablero y cada semana cambia`() {
        val reto = RetoSemanal.de(colombia(12, 14, 8))
        val otro = RetoSemanal.de(colombia(12, 20, 20))
        assertEquals(
            TableroInicial.generar(reto.tamano, reto.semilla).tablero,
            TableroInicial.generar(otro.tamano, otro.semilla).tablero
        )
        val semillas = (0L until 200L).map { RetoSemanal(reto.lunes.plusWeeks(it)).semilla }
        assertEquals(200, semillas.toSet().size)
        assertTrue(semillas.none { it == 0L })
    }

    @Test
    fun `el tamano sale al azar entre 6x6 y 7x7, y siempre hay puntaje y tablero`() {
        val lunes = LocalDate.of(2026, 12, 14)
        val retos = (0L until 52L).map { RetoSemanal(lunes.plusWeeks(it)) }
        val de6 = retos.count { it.tamano == 6 }
        assertEquals(setOf(6, 7), retos.map { it.tamano }.toSet())
        assertTrue("6×6 salió $de6 de 52", de6 in 15..37)
        for (r in retos) {
            assertEquals(r.tamano, TableroInicial.generar(r.tamano, r.semilla).tablero.tamano)
            assertTrue(Puntaje.calcular(r.tamano, true, 1_200_000, 600, 2) > 0)
        }
    }

    @Test
    fun `el sorteo de la imagen no depende del orden y aguanta cambios en los resultados`() {
        val ids = (1..200).map { "pixabay:${it * 7919}" }
        var iguales = 0
        val ganadoras = mutableSetOf<String>()
        for (s in 0L until 100L) {
            val reto = RetoSemanal(LocalDate.of(2026, 12, 14).plusWeeks(s))
            val ganadora = reto.sortear(ids)!!
            ganadoras += ganadora
            assertEquals(ganadora, reto.sortear(ids.reversed()))
            // La API quitó 10 imágenes y agregó otras 10.
            if (reto.sortear(ids.drop(10) + (1..10).map { "pixabay:9$it" }) == ganadora) iguales++
        }
        assertTrue("Igual en $iguales de 100", iguales >= 80)
        assertTrue("Solo ${ganadoras.size} imágenes distintas", ganadoras.size >= 60)
        assertNull(RetoSemanal(LocalDate.of(2026, 12, 14)).sortear(emptyList()))
    }

    @Test
    fun `la imagen de respaldo no depende del orden del catalogo`() {
        val reto = RetoSemanal(LocalDate.of(2026, 12, 14))
        assertEquals(reto.respaldo(listOf("a", "b", "c")), reto.respaldo(listOf("c", "a", "b")))
        assertNotEquals(reto.respaldo(listOf("a", "b", "c")), RetoSemanal(reto.lunes.plusWeeks(1)).respaldo(listOf("a", "b", "c")))
        assertNull(reto.respaldo(emptyList()))
    }

    @Test
    fun `dice cuanto falta para que termine`() {
        val reto = RetoSemanal.de(colombia(12, 16, 12))
        assertEquals("Quedan 6 días", reto.textoCierre(colombia(12, 14, 8)))
        assertEquals("Quedan 4 días", reto.textoCierre(colombia(12, 16, 21)))
        assertEquals("Queda 1 día", reto.textoCierre(colombia(12, 19, 12)))
        assertEquals("Termina hoy", reto.textoCierre(colombia(12, 20, 23)))
    }
}

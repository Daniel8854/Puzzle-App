package co.edu.univalle.puzzle.dominio.duelo

import org.junit.Assert.assertEquals
import org.junit.Test

class CaraACaraTest {
    private fun duelo(id: String, retador: String, retado: String, estado: EstadoDuelo, ganador: String?) =
        Duelo(id, retador, retado, estado, 4, "img", 1L, 0L, ganador = ganador)

    @Test
    fun cuentaSoloLosDuelosTerminadosConEseAmigo() {
        val lista = listOf(
            duelo("1", "yo", "ana", EstadoDuelo.FINALIZADO, "yo"),
            duelo("2", "ana", "yo", EstadoDuelo.FINALIZADO, "ana"),
            duelo("3", "ana", "yo", EstadoDuelo.FINALIZADO, ReglasDuelo.EMPATE),
            duelo("4", "yo", "ana", EstadoDuelo.EN_CURSO, null),
            duelo("5", "yo", "luis", EstadoDuelo.FINALIZADO, "yo"),
            duelo("6", "yo", "ana", EstadoDuelo.FINALIZADO, "yo")
        )
        val r = CaraACara.entre(lista, "yo", "ana")
        assertEquals(CaraACara(ganados = 2, empates = 1, perdidos = 1), r)
        assertEquals(4, r.total)
    }

    @Test
    fun sinDuelosTodoEnCero() {
        assertEquals(CaraACara(), CaraACara.entre(emptyList(), "yo", "ana"))
    }
}

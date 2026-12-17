package co.edu.univalle.puzzle.ui.tema

import org.junit.Assert.assertEquals
import org.junit.Test

class AvataresTest {

    @Test
    fun `hay ocho personajes y el indice guardado en el perfil sigue siendo valido`() {
        // El perfil guarda el avatar como índice (0..7): cambiar la cantidad rompería perfiles ya guardados.
        assertEquals(8, TotalAvatares)
    }

    @Test
    fun `cada personaje tiene su nombre`() {
        assertEquals(TotalAvatares, NombresAvatares.size)
    }
}

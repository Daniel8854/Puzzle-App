package co.edu.univalle.puzzle.calidad

import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.semantics.SemanticsActions
import androidx.test.ext.junit.runners.AndroidJUnit4
import co.edu.univalle.puzzle.motor.Tablero
import co.edu.univalle.puzzle.ui.juego.TableroPuzzle
import co.edu.univalle.puzzle.ui.tema.PuzzleTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** T-67: el tablero se puede jugar con TalkBack. */
@RunWith(AndroidJUnit4::class)
class TableroAccesibleTest {
    @get:Rule val regla = createComposeRule()

    @Test
    fun cadaPiezaDiceSuLugarYLasMoviblesSeMuevenConLaAccion() {
        // Resuelto: el hueco está abajo a la derecha, así que se mueven la 6 y la 8.
        val movidas = mutableListOf<Int>()
        regla.setContent { PuzzleTheme { TableroPuzzle(Tablero.resuelto(3), alMover = { movidas += it }) } }
        regla.onNodeWithContentDescription("Pieza 8, fila 3, columna 2").assertHasClickAction()
        regla.onNodeWithContentDescription("Pieza 6, fila 2, columna 3").assertHasClickAction()
        regla.onNodeWithContentDescription("Pieza 1, fila 1, columna 1").assertHasNoClickAction()
        regla.onNodeWithContentDescription("Pieza 8, fila 3, columna 2").performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(listOf(7), movidas)
    }
}

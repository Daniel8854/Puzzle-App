package co.edu.univalle.puzzle.calidad

import androidx.compose.foundation.layout.Column
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.semantics.getOrNull
import androidx.test.ext.junit.runners.AndroidJUnit4
import co.edu.univalle.puzzle.dominio.perfil.Logro
import co.edu.univalle.puzzle.ui.acceso.BotonPrincipal
import co.edu.univalle.puzzle.ui.acceso.BotonSecundario
import co.edu.univalle.puzzle.ui.acceso.CasillaAcceso
import co.edu.univalle.puzzle.ui.acceso.EncabezadoAcceso
import co.edu.univalle.puzzle.ui.acceso.SelectorAvatar
import co.edu.univalle.puzzle.ui.pantallas.perfil.FilaLogro
import co.edu.univalle.puzzle.ui.tema.PuzzleTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * T-67 (RNF-20): todo lo que se puede tocar mide al menos 44×44 dp. Se corre en un teléfono o
 * emulador con «./gradlew connectedDebugAndroidTest».
 */
@RunWith(AndroidJUnit4::class)
class TamanoTactilTest {
    @get:Rule val regla = createComposeRule()

    private fun SemanticsNodeInteraction.minimo44() {
        val nodo = fetchSemanticsNode()
        val densidad = nodo.layoutInfo.density.density
        // Área táctil real: Material 3 amplía la de casillas e íconos aunque se dibujen más pequeños.
        val area = nodo.touchBoundsInRoot
        val ancho = area.width / densidad
        val alto = area.height / densidad
        val nombre = nodo.config.getOrNull(SemanticsProperties.Text)?.joinToString() ?: nodo.config.toString()
        assertTrue("«$nombre» mide ${ancho}×${alto} dp", ancho >= 44f && alto >= 44f)
    }

    @Test
    fun componentes_comunes_miden_al_menos_44_dp() {
        regla.setContent {
            PuzzleTheme {
                Column {
                    EncabezadoAcceso("Título", "Subtítulo") {}
                    SelectorAvatar(0, 'A') {}
                    CasillaAcceso("Acepto", marcada = false, alCambiar = {})
                    BotonPrincipal("Principal", habilitado = true) {}
                    BotonSecundario("Secundario") {}
                    FilaLogro(Logro.PRIMER_PASO, obtenido = true)
                }
            }
        }
        val tocables = regla.onAllNodes(hasClickAction(), useUnmergedTree = true)
        val n = tocables.fetchSemanticsNodes().size
        assertTrue("No se encontró nada que tocar", n > 0)
        repeat(n) { tocables[it].minimo44() }
    }
}

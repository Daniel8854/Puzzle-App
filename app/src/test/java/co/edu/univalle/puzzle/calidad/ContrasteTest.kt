package co.edu.univalle.puzzle.calidad

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import co.edu.univalle.puzzle.ui.pantallas.duelo.NaranjaTexto
import co.edu.univalle.puzzle.ui.pantallas.duelo.RojoTexto
import co.edu.univalle.puzzle.ui.pantallas.duelo.VerdeTexto
import co.edu.univalle.puzzle.ui.tema.EsquemaOscuro
import co.edu.univalle.puzzle.ui.tema.Fondo
import co.edu.univalle.puzzle.ui.tema.Morado
import co.edu.univalle.puzzle.ui.tema.RojoError
import co.edu.univalle.puzzle.ui.tema.TextoPrincipal
import co.edu.univalle.puzzle.ui.tema.TextoSecundario
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-67 (RNF-20): los colores de texto cumplen contraste AA (4.5:1) con los fondos donde se usan. */
class ContrasteTest {
    private fun contraste(a: Color, b: Color): Double {
        val x = a.luminance() + 0.05
        val y = b.luminance() + 0.05
        return maxOf(x, y).toDouble() / minOf(x, y)
    }

    private fun aa(nombre: String, texto: Color, fondo: Color) {
        val c = contraste(texto, fondo)
        assertTrue("$nombre tiene contraste ${"%.2f".format(c)}:1 (mínimo 4.5:1)", c >= 4.5)
    }

    private val blanco = Color.White
    private val avisoLogro = Color(0xFFFFF4D6)

    @Test
    fun `texto principal y secundario sobre el fondo y las tarjetas`() {
        aa("Texto principal / fondo", TextoPrincipal, Fondo)
        aa("Texto secundario / fondo", TextoSecundario, Fondo)
        aa("Texto secundario / tarjeta", TextoSecundario, blanco)
        aa("Texto secundario / aviso de logro", TextoSecundario, avisoLogro)
    }

    @Test
    fun `botones principales y enlaces`() {
        aa("Blanco / botón morado", blanco, Morado)
        aa("Enlace morado / fondo", Morado, Fondo)
    }

    @Test
    fun `mensajes de error y estados del duelo`() {
        aa("Error / fondo", RojoError, Fondo)
        aa("Error / tarjeta", RojoError, blanco)
        for ((n, c) in listOf("Ganaste" to VerdeTexto, "Perdiste" to RojoTexto, "Empate" to NaranjaTexto)) {
            aa("$n / tarjeta", c, blanco)
            aa("$n / fondo", c, Fondo)
            // La cabecera del resultado (09) usa el mismo tono de fondo con texto blanco.
            aa("Blanco / cabecera $n", blanco, c)
        }
    }

    @Test
    fun `modo oscuro - textos, enlaces y botones cumplen AA`() {
        val e = EsquemaOscuro
        for ((n, fondo) in listOf("fondo" to e.background, "tarjeta" to e.surface, "tarjeta variante" to e.surfaceVariant)) {
            aa("Texto principal / $n", e.onSurface, fondo)
            aa("Texto secundario / $n", e.onSurfaceVariant, fondo)
        }
        aa("Enlace morado / fondo", e.primary, e.background)
        aa("Enlace morado / tarjeta", e.primary, e.surface)
        aa("Texto del botón / botón morado", e.onPrimary, e.primary)
        aa("Texto / contenedor morado", e.onPrimaryContainer, e.primaryContainer)
        aa("Error / fondo", e.error, e.background)
        aa("Error / tarjeta", e.error, e.surface)
    }
}

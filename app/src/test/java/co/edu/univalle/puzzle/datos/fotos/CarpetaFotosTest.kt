package co.edu.univalle.puzzle.datos.fotos

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/** T-84 (RNF-15): cada cuenta solo puede abrir las fotos de su propia carpeta. */
class CarpetaFotosTest {
    @get:Rule val temporal = TemporaryFolder()

    @Test
    fun `cada cuenta tiene su carpeta dentro de fotos`() {
        val base = temporal.root
        assertEquals(File(base, "fotos/ana"), CarpetaFotos.de(base, "ana"))
    }

    @Test
    fun `solo se abren fotos de la carpeta de la cuenta`() {
        val base = temporal.root
        val deAna = File(CarpetaFotos.de(base, "ana").apply { mkdirs() }, "foto_1.jpg").apply { writeText("x") }
        assertTrue(CarpetaFotos.perteneceA(deAna.path, base, "ana"))
        assertFalse(CarpetaFotos.perteneceA(deAna.path, base, "luis"))
        // Ni saliéndose con «..», ni con una cuenta que empieza igual.
        assertFalse(CarpetaFotos.perteneceA(File(base, "fotos/luis/../ana/foto_1.jpg").path, base, "luis"))
        assertFalse(CarpetaFotos.perteneceA(File(base, "fotos/ana2/foto.jpg").path, base, "ana"))
        assertFalse(CarpetaFotos.perteneceA(File(base, "otra/foto.jpg").path, base, "ana"))
    }

    @Test(expected = IllegalArgumentException::class)
    fun `una cuenta con barras no sirve de carpeta`() {
        CarpetaFotos.de(temporal.root, "../ana")
    }

    @Test
    fun `una cuenta invalida nunca es duena de nada`() {
        assertFalse(CarpetaFotos.perteneceA(File(temporal.root, "fotos/x.jpg").path, temporal.root, ".."))
    }
}

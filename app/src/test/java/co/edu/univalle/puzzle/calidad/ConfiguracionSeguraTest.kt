package co.edu.univalle.puzzle.calidad

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * T-77: la configuración de la app que protege los datos. Lee los archivos del proyecto; las pruebas
 * de la app se ejecutan desde la carpeta del módulo «app».
 */
class ConfiguracionSeguraTest {
    private fun archivo(ruta: String) = File(ruta).readText()
    private val manifiesto by lazy { archivo("src/main/AndroidManifest.xml") }

    @Test
    fun `RNF-18 solo se permite trafico cifrado`() {
        assertTrue(manifiesto.contains("android:networkSecurityConfig=\"@xml/network_security_config\""))
        assertFalse(manifiesto.contains("usesCleartextTraffic=\"true\""))
        val red = archivo("src/main/res/xml/network_security_config.xml")
        assertTrue(red.contains("<base-config cleartextTrafficPermitted=\"false\""))
        assertFalse("Ningún dominio puede permitir HTTP", red.contains("cleartextTrafficPermitted=\"true\""))
    }

    @Test
    fun `RNF-15 las fotos propias no salen en las copias de seguridad`() {
        val respaldo = archivo("src/main/res/xml/backup_rules.xml")
        assertTrue(respaldo.contains("<exclude domain=\"file\" path=\"fotos/\""))
        val extraccion = archivo("src/main/res/xml/data_extraction_rules.xml")
        assertTrue(extraccion.contains("path=\"fotos/\""))
    }

    @Test
    fun `RNF-14 la app no guarda contrasenas propias`() {
        val fuentes = File("src/main/java").walkTopDown().filter { it.extension == "kt" }
        val sospechosos = fuentes.filter { f ->
            val t = f.readText()
            Regex("\"(contrasena|password|clave)\"\\s+to").containsMatchIn(t)
        }.map { it.name }.toList()
        assertTrue("Archivos que guardan una contraseña: $sospechosos", sospechosos.isEmpty())
    }
}

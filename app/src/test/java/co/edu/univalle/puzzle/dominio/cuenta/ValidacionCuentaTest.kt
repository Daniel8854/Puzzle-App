package co.edu.univalle.puzzle.dominio.cuenta

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ValidacionCuentaTest {

    @Test
    fun `nombre de 3 a 20 caracteres es valido`() {
        assertNull(ValidacionCuenta.nombre("Ana"))
        assertNull(ValidacionCuenta.nombre("a".repeat(20)))
        assertNull(ValidacionCuenta.nombre("José_07 Ñ"))
    }

    @Test
    fun `nombre corto, largo o con simbolos es invalido`() {
        assertEquals("De 3 a 20 caracteres", ValidacionCuenta.nombre("Al"))
        assertEquals("De 3 a 20 caracteres", ValidacionCuenta.nombre("a".repeat(21)))
        assertNotNull(ValidacionCuenta.nombre("ana@@"))
    }

    @Test
    fun `nombre se valida sin espacios de los extremos`() {
        assertEquals("De 3 a 20 caracteres", ValidacionCuenta.nombre("  Al  "))
    }

    @Test
    fun `correo valido e invalido`() {
        assertNull(ValidacionCuenta.correo("jugador@correo.com"))
        assertNull(ValidacionCuenta.correo(" jugador.07@univalle.edu.co "))
        assertNotNull(ValidacionCuenta.correo("jugador@"))
        assertNotNull(ValidacionCuenta.correo("jugador.correo.com"))
        assertNotNull(ValidacionCuenta.correo(""))
    }

    @Test
    fun `contrasena necesita al menos 8 caracteres`() {
        assertEquals("Mínimo 8 caracteres", ValidacionCuenta.contrasena("Ab1#xyz"))
        assertNull(ValidacionCuenta.contrasena("Ab1#xyzw"))
    }

    @Test
    fun `contrasena fuerte lleva mayuscula, minuscula, numero y simbolo`() {
        assertNull(ValidacionCuenta.contrasena("Secreto#123"))
        assertNull(ValidacionCuenta.contrasena("Clave Larga 9!"))
        assertEquals("Falta una mayúscula, un número, un símbolo (como ! @ # \$ %)", ValidacionCuenta.contrasena("secretoabc"))
        assertEquals("Falta una minúscula", ValidacionCuenta.contrasena("SECRETO#123"))
        assertEquals("Falta un número", ValidacionCuenta.contrasena("Secreto#abc"))
        assertEquals("Falta un símbolo (como ! @ # \$ %)", ValidacionCuenta.contrasena("Secreto123"))
        assertNotNull(ValidacionCuenta.contrasena("12345678"))
        assertNotNull(ValidacionCuenta.contrasena("aaaaaaaa"))
    }

    @Test
    fun `contrasena de mas de 64 caracteres es invalida`() {
        assertNull(ValidacionCuenta.contrasena("Aa1#" + "x".repeat(60)))
        assertEquals("Máximo 64 caracteres", ValidacionCuenta.contrasena("Aa1#" + "x".repeat(61)))
    }

    @Test
    fun `confirmacion debe coincidir`() {
        assertNull(ValidacionCuenta.confirmacion("secreto123", "secreto123"))
        assertEquals("Las contraseñas no coinciden", ValidacionCuenta.confirmacion("secreto123", "secreto124"))
    }

    @Test
    fun `login completo solo con ambos campos`() {
        assertTrue(ValidacionCuenta.loginCompleto("a@b.co", "x"))
        assertFalse(ValidacionCuenta.loginCompleto(" ", "x"))
        assertFalse(ValidacionCuenta.loginCompleto("a@b.co", ""))
    }
}

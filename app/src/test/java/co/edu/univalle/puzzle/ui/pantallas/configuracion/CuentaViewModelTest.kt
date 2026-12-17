package co.edu.univalle.puzzle.ui.pantallas.configuracion

import co.edu.univalle.puzzle.dominio.cuenta.CuentaParaBorrar
import co.edu.univalle.puzzle.dominio.cuenta.ErrorBorrado
import co.edu.univalle.puzzle.dominio.cuenta.ResultadoBorrado
import co.edu.univalle.puzzle.dominio.cuenta.documentosABorrar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** T-20: cerrar sesión (RF-05) y eliminar cuenta (RF-07). */
@OptIn(ExperimentalCoroutinesApi::class)
class CuentaViewModelTest {

    private val despachador = StandardTestDispatcher()

    @Before fun antes() = Dispatchers.setMain(despachador)
    @After fun despues() = Dispatchers.resetMain()

    private class CuentaFalsa(val google: Boolean = false, val respuesta: ResultadoBorrado = ResultadoBorrado.Exito) : CuentaParaBorrar {
        var cerradas = 0
        val intentos = mutableListOf<String?>()
        var tokenPedido = false
        override fun usaGoogle() = google
        override suspend fun eliminar(contrasena: String?, pedirTokenGoogle: suspend () -> String?): ResultadoBorrado {
            intentos += contrasena
            if (google) tokenPedido = pedirTokenGoogle() != null
            return respuesta
        }
        override fun cerrarSesion() { cerradas++ }
    }

    @Test
    fun `cerrar sesion pide confirmacion y luego sale al acceso`() {
        val cuenta = CuentaFalsa()
        val vm = CuentaViewModel(cuenta, esInvitado = false)
        vm.pedirCierre()
        assertTrue(vm.estado.value.confirmarCierre)
        vm.cancelarCierre()
        assertEquals(0, cuenta.cerradas)
        vm.pedirCierre()
        vm.cerrarSesion()
        assertEquals(1, cuenta.cerradas)
        assertTrue(vm.estado.value.salir)
        vm.salidaHecha()
        assertFalse(vm.estado.value.salir)
    }

    @Test
    fun `sin contrasena no se intenta eliminar`() = runTest(despachador) {
        val cuenta = CuentaFalsa()
        val vm = CuentaViewModel(cuenta, esInvitado = false)
        vm.eliminar()
        advanceUntilIdle()
        assertTrue(cuenta.intentos.isEmpty())
        assertEquals("Escribe tu contraseña para confirmar", vm.estado.value.error)
    }

    @Test
    fun `con la contrasena correcta se elimina y sale`() = runTest(despachador) {
        val cuenta = CuentaFalsa()
        val vm = CuentaViewModel(cuenta, esInvitado = false)
        vm.cambiarContrasena("secreta123")
        vm.eliminar()
        advanceUntilIdle()
        assertEquals(listOf<String?>("secreta123"), cuenta.intentos)
        assertTrue(vm.estado.value.salir)
        assertEquals("", vm.estado.value.contrasena) // no queda en memoria
    }

    @Test
    fun `con un duelo activo o contrasena mala muestra el motivo y no sale`() = runTest(despachador) {
        for (error in listOf(ErrorBorrado.DUELO_ACTIVO, ErrorBorrado.CONTRASENA, ErrorBorrado.SIN_CONEXION)) {
            val vm = CuentaViewModel(CuentaFalsa(respuesta = ResultadoBorrado.Error(error)), esInvitado = false)
            vm.cambiarContrasena("x")
            vm.eliminar()
            advanceUntilIdle()
            assertEquals(error.mensaje, vm.estado.value.error)
            assertFalse(vm.estado.value.salir)
            assertFalse(vm.estado.value.eliminando)
        }
    }

    @Test
    fun `con Google se confirma con Google sin contrasena`() = runTest(despachador) {
        val cuenta = CuentaFalsa(google = true)
        val vm = CuentaViewModel(cuenta, esInvitado = false)
        assertTrue(vm.estado.value.usaGoogle)
        vm.eliminar { "token" }
        advanceUntilIdle()
        assertEquals(listOf<String?>(null), cuenta.intentos)
        assertTrue(cuenta.tokenPedido)
        assertTrue(vm.estado.value.salir)
    }

    @Test
    fun `el invitado no tiene cuenta que eliminar`() = runTest(despachador) {
        val cuenta = CuentaFalsa()
        val vm = CuentaViewModel(cuenta, esInvitado = true)
        vm.cambiarContrasena("x")
        vm.eliminar()
        advanceUntilIdle()
        assertTrue(cuenta.intentos.isEmpty())
        assertNull(vm.estado.value.error)
    }

    @Test
    fun `se borran amistades de los dos lados, solicitudes, codigo, nombre y al final el perfil`() {
        val rutas = documentosABorrar(
            uid = "ana", nombreMinusculas = "ana", codigo = "ABCDEFGH",
            amigos = listOf("bob"), solicitudes = listOf("ana_carlos", "carlos_ana", "ana_carlos"), privados = listOf("datos")
        )
        assertEquals(
            listOf(
                "usuarios/ana/amigos/bob", "usuarios/bob/amigos/ana",
                "solicitudes/ana_carlos", "solicitudes/carlos_ana",
                "codigos/ABCDEFGH", "nombres/ana", "usuarios/ana/privado/datos", "usuarios/ana"
            ),
            rutas
        )
        assertEquals(listOf("usuarios/x"), documentosABorrar("x", null, null, emptyList(), emptyList(), emptyList()))
        // T-83: las marcas de duelos se borran antes que su total de temporada.
        assertEquals(
            listOf("temporadas/2025-12/jugadores/x/contados/d1", "temporadas/2025-12/jugadores/x", "partidas/x_1", "usuarios/x"),
            documentosABorrar(
                "x", null, null, emptyList(), emptyList(), emptyList(),
                listOf("partidas/x_1", "temporadas/2025-12/jugadores/x", "temporadas/2025-12/jugadores/x/contados/d1")
            )
        )
    }
}

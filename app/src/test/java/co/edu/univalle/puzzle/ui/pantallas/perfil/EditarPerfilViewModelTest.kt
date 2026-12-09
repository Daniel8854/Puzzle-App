package co.edu.univalle.puzzle.ui.pantallas.perfil

import co.edu.univalle.puzzle.datos.perfil.GuardadoPerfil
import co.edu.univalle.puzzle.dominio.perfil.CambiosPerfil
import co.edu.univalle.puzzle.dominio.perfil.EdicionPerfil
import co.edu.univalle.puzzle.dominio.perfil.ErrorEdicion
import co.edu.univalle.puzzle.dominio.perfil.PerfilNube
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
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** T-58 (RF-48): editar nombre y avatar. */
@OptIn(ExperimentalCoroutinesApi::class)
class EditarPerfilViewModelTest {
    private val despachador = StandardTestDispatcher()

    @Before fun antes() = Dispatchers.setMain(despachador)
    @After fun despues() = Dispatchers.resetMain()

    private class GuardadoFalso(var error: ErrorEdicion? = null) : GuardadoPerfil {
        val guardados = mutableListOf<CambiosPerfil>()
        override suspend fun guardar(cambios: CambiosPerfil): ErrorEdicion? {
            guardados += cambios
            return error
        }
    }

    private fun fuente() = PerfilViewModelTest.PerfilFalso()

    @Test
    fun `se guarda el nombre nuevo y el color elegido`() = runTest(despachador) {
        val guardado = GuardadoFalso()
        val vm = EditarPerfilViewModel(fuente(), guardado)
        advanceUntilIdle()
        assertFalse(vm.estado.value.hayCambios)
        vm.cambiarNombre("Licha_07")
        vm.elegirAvatar(5)
        vm.guardar()
        advanceUntilIdle()
        assertEquals(listOf(CambiosPerfil("Licha_07", 5, null)), guardado.guardados)
        assertTrue(vm.estado.value.guardado)
    }

    @Test
    fun `el nombre cumple las reglas de RF-01 antes de enviarse`() = runTest(despachador) {
        val guardado = GuardadoFalso()
        val vm = EditarPerfilViewModel(fuente(), guardado)
        advanceUntilIdle()
        vm.cambiarNombre("Al")
        vm.guardar()
        assertNotNull(vm.estado.value.errorNombre)
        vm.cambiarNombre("Ali cia!")
        vm.guardar()
        assertNotNull(vm.estado.value.errorNombre)
        assertTrue(guardado.guardados.isEmpty())
    }

    @Test
    fun `si el nombre ya esta en uso se avisa en el campo`() = runTest(despachador) {
        val vm = EditarPerfilViewModel(fuente(), GuardadoFalso(ErrorEdicion.NOMBRE_EN_USO))
        advanceUntilIdle()
        vm.cambiarNombre("Bob")
        vm.guardar()
        advanceUntilIdle()
        assertEquals("Ese nombre ya está en uso", vm.estado.value.errorNombre)
        assertFalse(vm.estado.value.guardado)
    }

    @Test
    fun `la foto propia reemplaza al color y elegir un color la quita`() = runTest(despachador) {
        val guardado = GuardadoFalso()
        val vm = EditarPerfilViewModel(fuente(), guardado)
        advanceUntilIdle()
        vm.usarFoto("QUJD")
        assertEquals("QUJD", vm.estado.value.foto)
        vm.guardar()
        advanceUntilIdle()
        assertEquals(CambiosPerfil(null, 2, "QUJD"), guardado.guardados.single())
        vm.elegirAvatar(1)
        assertNull(vm.estado.value.foto)
        vm.usarFoto(null)
        assertNotNull(vm.estado.value.error)
    }

    @Test
    fun `solo se envia lo que cambio`() {
        val actual = PerfilNube("Ana", 2, "K7QX2M9B", null)
        assertNull(EdicionPerfil.cambios(actual, " Ana ", 2, null))
        assertEquals(CambiosPerfil("ANA", 2, null), EdicionPerfil.cambios(actual, "ANA", 2, null))
        assertEquals(CambiosPerfil(null, 4, null), EdicionPerfil.cambios(actual, "Ana", 4, null))
    }
}

package co.edu.univalle.puzzle.ui.pantallas.duelo

import co.edu.univalle.puzzle.dominio.duelo.Duelo
import co.edu.univalle.puzzle.dominio.duelo.EstadoDuelo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** T-36 (RF-23): crear el desafío a un amigo aceptado con la dificultad elegida. */
@OptIn(ExperimentalCoroutinesApi::class)
class CrearDesafioViewModelTest {
    private val despachador = StandardTestDispatcher()

    @Before fun antes() = Dispatchers.setMain(despachador)
    @After fun despues() = Dispatchers.resetMain()

    @Test
    fun `se elige el primer amigo y se envia con la dificultad elegida`() = runTest(despachador) {
        val fuente = FuenteDuelosFalsa()
        val vm = CrearDesafioViewModel(fuente, flowOf("K7QX2M9B"), reloj = { 1_000 })
        advanceUntilIdle()
        assertEquals("luis", vm.estado.value.elegido)
        assertEquals("K7QX2M9B", vm.estado.value.miCodigo)
        vm.elegir("sofia")
        vm.cambiarDificultad(5)
        vm.enviar()
        advanceUntilIdle()
        assertEquals(listOf("sofia" to 5), fuente.creados)
        assertEquals("d1", vm.estado.value.creado)
        vm.navegacionHecha()
        // Ya tiene un desafío esperando respuesta: no puede enviar otro (RF-23).
        assertNotNull(vm.estado.value.activo)
        assertFalse(vm.estado.value.puedeEnviar)
    }

    @Test
    fun `sin amigos no se puede enviar y se muestra el estado vacio`() = runTest(despachador) {
        val vm = CrearDesafioViewModel(FuenteDuelosFalsa(amigos = emptyList()), flowOf(null))
        advanceUntilIdle()
        assertEquals(emptyList<Any>(), vm.estado.value.amigos)
        assertFalse(vm.estado.value.puedeEnviar)
    }

    @Test
    fun `con un duelo en curso no se reta`() = runTest(despachador) {
        val enCurso = Duelo("x", "luis", "ana", EstadoDuelo.EN_CURSO, 4, "img", 1, 0)
        val fuente = FuenteDuelosFalsa(duelos = listOf(enCurso))
        val vm = CrearDesafioViewModel(fuente, flowOf(null), reloj = { 1_000 })
        advanceUntilIdle()
        vm.enviar()
        advanceUntilIdle()
        assertTrue(fuente.creados.isEmpty())
    }

    @Test
    fun `si falla la red se avisa y se puede reintentar`() = runTest(despachador) {
        val fuente = FuenteDuelosFalsa(falla = true)
        val vm = CrearDesafioViewModel(fuente, flowOf(null))
        advanceUntilIdle()
        vm.enviar()
        advanceUntilIdle()
        assertNotNull(vm.estado.value.mensaje)
        assertTrue(vm.estado.value.puedeEnviar)
    }

    @Test
    fun `el desafio sale siempre con imagen automatica`() = runTest(despachador) {
        val fuente = FuenteDuelosFalsa()
        val vm = CrearDesafioViewModel(fuente, flowOf(null), reloj = { 1_000 })
        advanceUntilIdle()
        vm.enviar()
        advanceUntilIdle()
        assertEquals(listOf<String?>(null), fuente.imagenesElegidas)
    }
}

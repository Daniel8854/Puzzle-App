package co.edu.univalle.puzzle.ui.pantallas.duelo

import androidx.compose.ui.graphics.ImageBitmap
import co.edu.univalle.puzzle.datos.catalogo.ImagenCatalogo
import co.edu.univalle.puzzle.dominio.duelo.ActividadRival
import co.edu.univalle.puzzle.dominio.duelo.AvanceDuelo
import co.edu.univalle.puzzle.dominio.duelo.Conexion
import co.edu.univalle.puzzle.dominio.duelo.EstadoValidacion
import co.edu.univalle.puzzle.dominio.duelo.ResultadoSubido
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import co.edu.univalle.puzzle.dominio.duelo.Duelo
import co.edu.univalle.puzzle.dominio.duelo.EstadoDuelo
import co.edu.univalle.puzzle.dominio.duelo.MotivoDuelo
import co.edu.univalle.puzzle.motor.FinPartida
import co.edu.univalle.puzzle.motor.ResultadoPartida
import co.edu.univalle.puzzle.motor.TableroInicial
import co.edu.univalle.puzzle.ui.pantallas.modos.CatalogoJuego
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** T-38 (RF-25, RF-26): los dos juegan el mismo tablero y al terminar se sube el resultado. */
@OptIn(ExperimentalCoroutinesApi::class)
class PartidaDueloViewModelTest {
    private val despachador = StandardTestDispatcher()
    private val pulsos = MutableSharedFlow<Unit>()
    private var ahora = 0L

    @Before fun antes() = Dispatchers.setMain(despachador)
    @After fun despues() = Dispatchers.resetMain()

    private val enCurso = Duelo("d1", "ana", "luis", EstadoDuelo.EN_CURSO, 4, "img", 77, 0)

    private val catalogo = object : CatalogoJuego {
        override suspend fun todas() = emptyList<ImagenCatalogo>()
        override suspend fun descargar(imagen: ImagenCatalogo) = imagen
        override suspend fun buscarLocal(id: String): ImagenCatalogo? = null
        override suspend fun cargar(imagen: ImagenCatalogo): ImageBitmap? = null
    }

    private class CierreFalso(var falla: Boolean = false) : CierreDeDuelo {
        val hechos = mutableListOf<String>()
        override suspend fun terminar(duelo: Duelo, uid: String, resultado: ResultadoPartida) {
            if (falla) error("sin red")
            hechos += "terminar:$uid:${resultado.fin}"
        }
        override suspend fun abandonar(duelo: Duelo, uid: String) { hechos += "abandonar:$uid" }
        override suspend fun cerrarPorTiempo(duelo: Duelo) { hechos += "tiempo" }
        override suspend fun cerrarPorSenal(duelo: Duelo) { hechos += "senal" }
    }

    private val completado = ResultadoPartida(FinPartida.COMPLETADA, 40, 60_000, 15, 15)

    @Test
    fun `el tablero sale de la semilla del duelo con el limite de la dificultad`() = runTest(despachador) {
        val vm = PartidaDueloViewModel("d1", FuenteDuelosFalsa(duelos = listOf(enCurso)), catalogo, CierreFalso(), { ahora }, pulsos)
        advanceUntilIdle()
        val e = vm.estado.value
        assertEquals(FaseDuelo.JUGANDO, e.fase)
        assertEquals(TableroInicial.generar(4, 77).tablero, e.mezclado?.tablero)
        assertEquals(600_000, e.limiteMs)
        assertEquals("Luis", e.rival?.nombre)
    }

    // ---------- T-39: avance del rival en vivo (RF-27) ----------

    @Test
    fun `se ve el avance del rival con sus puntos estimados`() = runTest(despachador) {
        val fuente = FuenteDuelosFalsa(duelos = listOf(enCurso))
        val vm = PartidaDueloViewModel("d1", fuente, catalogo, CierreFalso(), { ahora }, pulsos)
        advanceUntilIdle()
        assertNull(vm.estado.value.avanceRival)
        ahora = 58_000
        fuente.avances.value = mapOf("luis" to AvanceDuelo(9, 15, 41, 58_000, 0))
        advanceUntilIdle()
        val rival = vm.estado.value.avanceRival!!
        assertEquals(9, rival.piezas)
        assertEquals(58_000, vm.estado.value.rivalVistoEnMs)
        // 4×4: 2000 − 0,5 × 58 s − 1,5 × 41 mov = 1909,5 → 1909.
        assertEquals(1909, rival.puntosEstimados(4))
        assertEquals("Luis tiene 9 de 15 piezas en su lugar", ActividadRival.texto("Luis", rival))
        ahora = 59_000
        pulsos.emit(Unit)
        advanceUntilIdle()
        assertEquals("hace 1 s", ActividadRival.hace(vm.estado.value.ahoraMs - vm.estado.value.rivalVistoEnMs))
    }

    @Test
    fun `al empezar publica 0 piezas y luego solo el ultimo avance sin pasarse de envios`() = runTest(despachador) {
        val fuente = FuenteDuelosFalsa(duelos = listOf(enCurso))
        val vm = PartidaDueloViewModel("d1", fuente, catalogo, CierreFalso(), { ahora }, pulsos)
        advanceUntilIdle()
        assertEquals(listOf(AvanceDuelo.inicial(4)), fuente.publicados)
        // Tres movimientos seguidos: se envía solo el último.
        ahora = 1_000; vm.avanzar(1, 15, 1, 0)
        ahora = 1_100; vm.avanzar(2, 15, 2, 0)
        ahora = 1_200; vm.avanzar(3, 15, 3, 0)
        advanceUntilIdle()
        assertEquals(2, fuente.publicados.size)
        assertEquals(AvanceDuelo(3, 15, 3, 1_200, 0), fuente.publicados.last())
    }

    @Test
    fun `el tiempo publicado no pasa del limite de la dificultad`() = runTest(despachador) {
        val fuente = FuenteDuelosFalsa(duelos = listOf(enCurso))
        val vm = PartidaDueloViewModel("d1", fuente, catalogo, CierreFalso(), { ahora }, pulsos)
        advanceUntilIdle()
        ahora = 999_000
        vm.avanzar(5, 15, 30, 1)
        advanceUntilIdle()
        assertEquals(600_000, fuente.publicados.last().tiempoMs)
    }

    // ---------- T-40: señal de vida y desconexión (RNF-12) ----------

    /** Avanza el reloj de a 1 s con un pulso cada segundo, como la pantalla. */
    private suspend fun kotlinx.coroutines.test.TestScope.segundos(n: Int) {
        repeat(n) {
            ahora += 1_000
            pulsos.emit(Unit)
            advanceUntilIdle()
        }
    }

    @Test
    fun `envia la senal de vida cada 2 s aunque no se mueva`() = runTest(despachador) {
        val fuente = FuenteDuelosFalsa(duelos = listOf(enCurso))
        val vm = PartidaDueloViewModel("d1", fuente, catalogo, CierreFalso(), { ahora }, pulsos)
        advanceUntilIdle()
        assertEquals(1, fuente.publicados.size)
        segundos(6)
        assertEquals(4, fuente.publicados.size)
        assertEquals(Conexion.CONECTADO, vm.estado.value.senalPropia.conexion)
    }

    @Test
    fun `el rival sin senal 5 s pasa a sin conexion con la cuenta de 15 s y vuelve si regresa`() = runTest(despachador) {
        val fuente = FuenteDuelosFalsa(duelos = listOf(enCurso))
        val vm = PartidaDueloViewModel("d1", fuente, catalogo, CierreFalso(), { ahora }, pulsos)
        advanceUntilIdle()
        fuente.avances.value = mapOf("luis" to AvanceDuelo(2, 15, 5, 0, 0))
        advanceUntilIdle()
        segundos(4)
        assertEquals(Conexion.CONECTADO, vm.estado.value.senalRival.conexion)
        segundos(1)
        assertEquals(Conexion.SIN_SENAL, vm.estado.value.senalRival.conexion)
        assertEquals(15, vm.estado.value.senalRival.restanteS)
        segundos(5)
        assertEquals(10, vm.estado.value.senalRival.restanteS)
        // Vuelve antes de los 15 s: el aviso desaparece.
        fuente.avances.value = mapOf("luis" to AvanceDuelo(3, 15, 6, 10_000, 0))
        advanceUntilIdle()
        segundos(1)
        assertEquals(Conexion.CONECTADO, vm.estado.value.senalRival.conexion)
    }

    @Test
    fun `si el rival no vuelve en 15 s su ventana vence`() = runTest(despachador) {
        val fuente = FuenteDuelosFalsa(duelos = listOf(enCurso))
        val vm = PartidaDueloViewModel("d1", fuente, catalogo, CierreFalso(), { ahora }, pulsos)
        advanceUntilIdle()
        segundos(20)
        assertEquals(Conexion.VENCIDA, vm.estado.value.senalRival.conexion)
    }

    @Test
    fun `sin red mi senal no llega al servidor y se marca sin conexion`() = runTest(despachador) {
        val fuente = FuenteDuelosFalsa(duelos = listOf(enCurso))
        val vm = PartidaDueloViewModel("d1", fuente, catalogo, CierreFalso(), { ahora }, pulsos)
        advanceUntilIdle()
        fuente.sinRed = true
        segundos(5)
        assertEquals(Conexion.SIN_SENAL, vm.estado.value.senalPropia.conexion)
        // Al volver la red, la siguiente señal confirma la conexión.
        fuente.sinRed = false
        segundos(2)
        assertEquals(Conexion.CONECTADO, vm.estado.value.senalPropia.conexion)
    }

    @Test
    fun `en segundo plano no se envia la senal`() = runTest(despachador) {
        val fuente = FuenteDuelosFalsa(duelos = listOf(enCurso))
        val vm = PartidaDueloViewModel("d1", fuente, catalogo, CierreFalso(), { ahora }, pulsos)
        advanceUntilIdle()
        vm.enPrimerPlano(false)
        segundos(6)
        assertEquals(1, fuente.publicados.size)
        vm.enPrimerPlano(true)
        advanceUntilIdle()
        assertEquals(2, fuente.publicados.size)
    }

    // ---------- T-81: cierre por falta de señal ----------

    @Test
    fun `si el rival no vuelve en 15 s se cierra el duelo por falta de senal`() = runTest(despachador) {
        val cierre = CierreFalso()
        val vm = PartidaDueloViewModel("d1", FuenteDuelosFalsa(duelos = listOf(enCurso)), catalogo, cierre, { ahora }, pulsos)
        advanceUntilIdle()
        segundos(19)
        assertTrue("senal" !in cierre.hechos)
        segundos(1)
        assertEquals(listOf("senal"), cierre.hechos)
        // Si las reglas todavía no lo aceptan, se reintenta cada 2 s y no en cada pulso.
        segundos(1)
        assertEquals(1, cierre.hechos.count { it == "senal" })
        segundos(1)
        assertEquals(2, cierre.hechos.count { it == "senal" })
    }

    @Test
    fun `sin conexion propia no se intenta cerrar por el rival`() = runTest(despachador) {
        val cierre = CierreFalso()
        val fuente = FuenteDuelosFalsa(duelos = listOf(enCurso))
        val vm = PartidaDueloViewModel("d1", fuente, catalogo, cierre, { ahora }, pulsos)
        advanceUntilIdle()
        fuente.sinRed = true
        segundos(25)
        assertTrue("senal" !in cierre.hechos)
    }

    // ---------- T-41: envío con reintentos y validación cruzada ----------

    @Test
    fun `si falla el envio se reintenta solo y llega en el tercer intento`() = runTest(despachador) {
        val cierre = CierreFalso(falla = true)
        val vm = PartidaDueloViewModel("d1", FuenteDuelosFalsa(duelos = listOf(enCurso)), catalogo, cierre, { ahora }, pulsos)
        advanceUntilIdle()
        vm.terminar(completado)
        runCurrent()
        assertEquals(2, vm.estado.value.intentoEnvio)
        advanceTimeBy(1_500)
        assertEquals(3, vm.estado.value.intentoEnvio)
        cierre.falla = false
        advanceUntilIdle()
        assertEquals(FaseDuelo.ESPERANDO_RIVAL, vm.estado.value.fase)
        assertNull(vm.estado.value.error)
    }

    @Test
    fun `al terminar valida el resultado del rival y se confirma con las dos validaciones`() = runTest(despachador) {
        val fuente = FuenteDuelosFalsa(duelos = listOf(enCurso))
        val vm = PartidaDueloViewModel("d1", fuente, catalogo, CierreFalso(), { ahora }, pulsos)
        advanceUntilIdle()
        fuente.duelosFlujo.value = listOf(enCurso.copy(estado = EstadoDuelo.FINALIZADO, motivo = MotivoDuelo.VICTORIA, ganador = "ana"))
        advanceUntilIdle()
        assertEquals(EstadoValidacion.VALIDANDO, vm.estado.value.validacion)
        // El rival no subió resultado: no hay nada que contradecir.
        fuente.resultadosFlujo.value = mapOf()
        advanceUntilIdle()
        assertEquals(mapOf("ana" to true), fuente.validacionesFlujo.value)
        assertEquals(EstadoValidacion.VALIDANDO, vm.estado.value.validacion)
        fuente.validacionesFlujo.value = fuente.validacionesFlujo.value + ("luis" to true)
        advanceUntilIdle()
        assertEquals(EstadoValidacion.CONFIRMADO, vm.estado.value.validacion)
    }

    @Test
    fun `si la validacion del rival no llega en 15 s queda sin confirmar`() = runTest(despachador) {
        val fuente = FuenteDuelosFalsa(duelos = listOf(enCurso))
        val vm = PartidaDueloViewModel("d1", fuente, catalogo, CierreFalso(), { ahora }, pulsos)
        advanceUntilIdle()
        fuente.duelosFlujo.value = listOf(enCurso.copy(estado = EstadoDuelo.FINALIZADO, motivo = MotivoDuelo.VICTORIA, ganador = "ana"))
        advanceUntilIdle()
        segundos(14)
        assertEquals(EstadoValidacion.VALIDANDO, vm.estado.value.validacion)
        segundos(1)
        assertEquals(EstadoValidacion.SIN_CONFIRMAR, vm.estado.value.validacion)
    }

    @Test
    fun `un abandono no se valida`() = runTest(despachador) {
        val fuente = FuenteDuelosFalsa(duelos = listOf(enCurso))
        val vm = PartidaDueloViewModel("d1", fuente, catalogo, CierreFalso(), { ahora }, pulsos)
        advanceUntilIdle()
        fuente.duelosFlujo.value = listOf(enCurso.copy(estado = EstadoDuelo.FINALIZADO, motivo = MotivoDuelo.ABANDONO, ganador = "ana"))
        fuente.resultadosFlujo.value = mapOf()
        advanceUntilIdle()
        assertEquals(EstadoValidacion.NO_APLICA, vm.estado.value.validacion)
        assertTrue(fuente.validacionesFlujo.value.isEmpty())
    }

    // ---------- T-42: resultado y revancha ----------

    @Test
    fun `pedir revancha crea un desafio al mismo rival con la misma dificultad`() = runTest(despachador) {
        val fuente = FuenteDuelosFalsa(duelos = listOf(enCurso.copy(estado = EstadoDuelo.FINALIZADO, motivo = MotivoDuelo.VICTORIA, ganador = "ana")))
        val vm = PartidaDueloViewModel("d1", fuente, catalogo, CierreFalso(), { ahora }, pulsos)
        advanceUntilIdle()
        vm.pedirRevancha()
        vm.pedirRevancha()
        advanceUntilIdle()
        assertEquals(listOf("luis" to 4), fuente.creados)
        assertNotNull(vm.estado.value.revanchaId)
    }

    @Test
    fun `si no hay red la revancha avisa y se puede volver a pedir`() = runTest(despachador) {
        val fuente = FuenteDuelosFalsa(duelos = listOf(enCurso.copy(estado = EstadoDuelo.FINALIZADO, motivo = MotivoDuelo.VICTORIA, ganador = "ana")), falla = true)
        val vm = PartidaDueloViewModel("d1", fuente, catalogo, CierreFalso(), { ahora }, pulsos)
        advanceUntilIdle()
        vm.pedirRevancha()
        advanceUntilIdle()
        assertNotNull(vm.estado.value.error)
        fuente.falla = false
        vm.pedirRevancha()
        advanceUntilIdle()
        assertNotNull(vm.estado.value.revanchaId)
    }

    @Test
    fun `el desglose usa mi resultado y el del rival`() = runTest(despachador) {
        val fuente = FuenteDuelosFalsa(duelos = listOf(enCurso))
        val vm = PartidaDueloViewModel("d1", fuente, catalogo, CierreFalso(), { ahora }, pulsos)
        advanceUntilIdle()
        vm.terminar(completado)
        advanceUntilIdle()
        assertEquals(1910, vm.estado.value.mio("ana")?.puntos)
        val delRival = ResultadoSubido(true, 30, 70_000, 0, 1885, "")
        fuente.resultadosFlujo.value = mapOf("luis" to delRival)
        fuente.duelosFlujo.value = listOf(enCurso.copy(estado = EstadoDuelo.FINALIZADO, motivo = MotivoDuelo.VICTORIA, ganador = "luis"))
        advanceUntilIdle()
        assertEquals(delRival, vm.estado.value.delRival("ana"))
    }

    @Test
    fun `al completar sube el resultado y espera al rival`() = runTest(despachador) {
        val cierre = CierreFalso()
        val fuente = FuenteDuelosFalsa(duelos = listOf(enCurso))
        val vm = PartidaDueloViewModel("d1", fuente, catalogo, cierre, { ahora }, pulsos)
        advanceUntilIdle()
        vm.terminar(completado)
        advanceUntilIdle()
        assertEquals(listOf("terminar:ana:COMPLETADA"), cierre.hechos)
        assertEquals(FaseDuelo.ESPERANDO_RIVAL, vm.estado.value.fase)
        assertEquals(2000 - 30 - 60, vm.estado.value.misPuntos)
        // Llega el final con el ganador.
        fuente.duelosFlujo.value = listOf(enCurso.copy(estado = EstadoDuelo.FINALIZADO, motivo = MotivoDuelo.VICTORIA, ganador = "ana"))
        advanceUntilIdle()
        assertEquals(FaseDuelo.TERMINADO, vm.estado.value.fase)
        assertEquals(true, vm.soyGanador())
        assertEquals(30, vm.trofeos())
    }

    @Test
    fun `si no hay red se puede reintentar`() = runTest(despachador) {
        val cierre = CierreFalso(falla = true)
        val vm = PartidaDueloViewModel("d1", FuenteDuelosFalsa(duelos = listOf(enCurso)), catalogo, cierre, { ahora }, pulsos)
        advanceUntilIdle()
        vm.terminar(completado)
        advanceUntilIdle()
        assertNotNull(vm.estado.value.error)
        cierre.falla = false
        vm.reintentar()
        advanceUntilIdle()
        assertNull(vm.estado.value.error)
        assertEquals(FaseDuelo.ESPERANDO_RIVAL, vm.estado.value.fase)
    }

    @Test
    fun `pasado el limite sin el rival se cierra por tiempo y abandonar le da la victoria al otro`() = runTest(despachador) {
        val cierre = CierreFalso()
        val vm = PartidaDueloViewModel("d1", FuenteDuelosFalsa(duelos = listOf(enCurso)), catalogo, cierre, { ahora }, pulsos)
        advanceUntilIdle()
        vm.terminar(completado)
        advanceUntilIdle()
        ahora = 600_000 + 15_001
        pulsos.emit(Unit)
        advanceUntilIdle()
        assertTrue("tiempo" in cierre.hechos)
        vm.abandonar()
        advanceUntilIdle()
        assertTrue("abandonar:ana" in cierre.hechos)
    }

    // ---------- T-59: logros de duelo ----------

    @Test
    fun `al ganar se anuncian los logros nuevos y al perder no se piden`() = runTest(despachador) {
        val fuente = FuenteDuelosFalsa(duelos = listOf(enCurso))
        var pedidos = 0
        val vm = PartidaDueloViewModel("d1", fuente, catalogo, CierreFalso(), { ahora }, pulsos) {
            pedidos++
            listOf(co.edu.univalle.puzzle.dominio.perfil.Logro.PRIMERA_VICTORIA)
        }
        advanceUntilIdle()
        fuente.duelosFlujo.value = listOf(enCurso.copy(estado = EstadoDuelo.FINALIZADO, motivo = MotivoDuelo.VICTORIA, ganador = "ana"))
        advanceUntilIdle()
        assertEquals(1, pedidos)
        assertEquals(listOf(co.edu.univalle.puzzle.dominio.perfil.Logro.PRIMERA_VICTORIA), vm.estado.value.logrosNuevos)

        val otra = FuenteDuelosFalsa(duelos = listOf(enCurso))
        var pedidosPerdiendo = 0
        PartidaDueloViewModel("d1", otra, catalogo, CierreFalso(), { ahora }, pulsos) { pedidosPerdiendo++; emptyList() }
        advanceUntilIdle()
        otra.duelosFlujo.value = listOf(enCurso.copy(estado = EstadoDuelo.FINALIZADO, motivo = MotivoDuelo.VICTORIA, ganador = "luis"))
        advanceUntilIdle()
        assertEquals(0, pedidosPerdiendo)
    }
}

package co.edu.univalle.puzzle.ui.pantallas.ranking

import co.edu.univalle.puzzle.datos.ranking.FuenteRanking
import co.edu.univalle.puzzle.dominio.amigos.JugadorEncontrado
import co.edu.univalle.puzzle.dominio.ranking.Clasificacion
import co.edu.univalle.puzzle.dominio.ranking.FilaRanking
import co.edu.univalle.puzzle.dominio.ranking.PestanaRanking
import co.edu.univalle.puzzle.dominio.ranking.Posicion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneOffset

@OptIn(ExperimentalCoroutinesApi::class)
open class RankingViewModelTest {
    protected val despachador = StandardTestDispatcher()
    protected val ahora = LocalDateTime.of(2026, 12, 15, 12, 0).toInstant(ZoneOffset.ofHours(-5)).toEpochMilli()

    @Before fun antes() = Dispatchers.setMain(despachador)
    @After fun despues() = Dispatchers.resetMain()

    protected class RankingFalso : FuenteRanking {
        val puntos = mutableMapOf<String, MutableMap<String, Int>>()
        val trofeos = mutableMapOf<String, MutableMap<String, Int>>()
        var amigosDeAna = listOf("luis")
        var falla = false
        val pedidas = mutableListOf<String>()
        private fun de(porTrofeos: Boolean) = if (porTrofeos) trofeos else puntos
        override fun miUid() = "ana"
        override suspend fun tabla(temporada: String, porTrofeos: Boolean): List<Posicion> {
            if (falla) error("sin red")
            pedidas += "$temporada:${if (porTrofeos) "trofeos" else "puntos"}"
            return Clasificacion.ordenar(de(porTrofeos)[temporada].orEmpty().map { (uid, t) -> FilaRanking(uid, t, uid.length.toLong()) }).take(limite)
        }
        override suspend fun totales(temporada: String, uids: List<String>, porTrofeos: Boolean) =
            de(porTrofeos)[temporada].orEmpty().filterKeys { it in uids }.map { (uid, t) -> FilaRanking(uid, t, 0) }
        override suspend fun amigos() = amigosDeAna
        override suspend fun perfiles(uids: List<String>) = uids.associateWith { JugadorEncontrado(it, it.replaceFirstChar(Char::uppercase), 1) }
        var limite = 50
        override suspend fun puesto(temporada: String, porTrofeos: Boolean, mia: FilaRanking): Int =
            de(porTrofeos)[temporada].orEmpty().count { (uid, t) -> t > mia.total && uid != mia.uid } + 1
    }

    protected fun nube() = RankingFalso().apply {
        puntos["2026-12"] = mutableMapOf("ana" to 1640, "luis" to 1912, "sofia" to 1880, "mateo" to 1865, "valen" to 1822)
        puntos["2026-11"] = mutableMapOf("ana" to 3000, "luis" to 100)
    }

    @Test
    fun `global muestra el podio y la lista de la temporada actual`() = runTest(despachador) {
        val vm = RankingViewModel(nube()) { ahora }
        advanceUntilIdle()
        val e = vm.estado.value
        assertEquals("2026-12", e.temporada)
        assertEquals(listOf("luis", "sofia", "mateo"), e.podio.map { it.uid })
        assertEquals(listOf(4, 5), e.resto.map { it.puesto })
        assertEquals("Luis", e.podio.first().nombre)
    }

    @Test
    fun `amigos solo incluye al jugador y sus amigos aceptados`() = runTest(despachador) {
        val vm = RankingViewModel(nube()) { ahora }
        advanceUntilIdle()
        vm.elegirPestana(PestanaRanking.AMIGOS)
        advanceUntilIdle()
        assertEquals(listOf("luis", "ana"), vm.estado.value.filas.map { it.uid })
        assertEquals(listOf(1, 2), vm.estado.value.filas.map { it.puesto })
    }

    @Test
    fun `se consulta la temporada anterior archivada y se vuelve a la actual`() = runTest(despachador) {
        val vm = RankingViewModel(nube()) { ahora }
        advanceUntilIdle()
        vm.cambiarTemporada()
        advanceUntilIdle()
        assertEquals("2026-11", vm.estado.value.temporada)
        assertEquals(listOf("ana", "luis"), vm.estado.value.filas.map { it.uid })
        vm.cambiarTemporada()
        advanceUntilIdle()
        assertTrue(vm.estado.value.esActual)
    }

    @Test
    fun `duelos vs ordena por trofeos y con el mismo total queda quien llego primero`() = runTest(despachador) {
        val nube = nube().apply { trofeos["2026-12"] = mutableMapOf("ana" to 60, "luis" to 90, "sofia" to 60) }
        val vm = RankingViewModel(nube) { ahora }
        advanceUntilIdle()
        vm.elegirPestana(PestanaRanking.DUELOS)
        advanceUntilIdle()
        val e = vm.estado.value
        assertEquals(listOf("luis", "ana", "sofia"), e.filas.map { it.uid })
        assertEquals(listOf(90, 60, 60), e.filas.map { it.total })
        assertEquals("2026-12:trofeos", nube.pedidas.last())
        assertEquals("trofeos", e.pestana.unidad)
    }

    private fun conDoce(mios: Int) = RankingFalso().apply {
        puntos["2026-12"] = (1..12).associate { "j$it" to 1100 - it * 100 + 1000 }.toMutableMap().also { it["ana"] = mios }
    }

    @Test
    fun `dentro del top 10 la fila propia dice que estas en el top 10`() = runTest(despachador) {
        val vm = RankingViewModel(nube()) { ahora }
        advanceUntilIdle()
        assertEquals(5, vm.estado.value.propia?.puesto)
        assertEquals("Estás en el top 10", vm.estado.value.textoPropio)
    }

    @Test
    fun `fuera del top 10 dice cuantos puntos faltan para el puesto 10`() = runTest(despachador) {
        val vm = RankingViewModel(conDoce(950)) { ahora }
        advanceUntilIdle()
        assertEquals(12, vm.estado.value.propia?.puesto)
        assertEquals("Te faltan 151 pts para el top 10", vm.estado.value.textoPropio)
    }

    @Test
    fun `si no estoy entre las filas cargadas el puesto se cuenta en el servidor`() = runTest(despachador) {
        val nube = conDoce(950).apply { limite = 10 }
        val vm = RankingViewModel(nube) { ahora }
        advanceUntilIdle()
        assertEquals(12, vm.estado.value.propia?.puesto)
        assertEquals(950, vm.estado.value.propia?.total)
        assertEquals("Te faltan 151 pts para el top 10", vm.estado.value.textoPropio)
    }

    @Test
    fun `sin total en la temporada se invita a jugar`() = runTest(despachador) {
        val nube = nube().apply { puntos["2026-12"]!!.remove("ana") }
        val vm = RankingViewModel(nube) { ahora }
        advanceUntilIdle()
        assertEquals(null, vm.estado.value.propia)
        assertEquals("Completa una partida de Clásico o Contrarreloj para entrar al ranking", vm.estado.value.textoPropio)
        vm.elegirPestana(PestanaRanking.DUELOS)
        advanceUntilIdle()
        assertEquals("Gana o empata un duelo para entrar al ranking", vm.estado.value.textoPropio)
    }

    @Test
    fun `sin red se avisa y se puede reintentar`() = runTest(despachador) {
        val nube = nube().apply { falla = true }
        val vm = RankingViewModel(nube) { ahora }
        advanceUntilIdle()
        assertNotNull(vm.estado.value.error)
        nube.falla = false
        vm.reintentar()
        advanceUntilIdle()
        assertEquals(5, vm.estado.value.filas.size)
    }
}

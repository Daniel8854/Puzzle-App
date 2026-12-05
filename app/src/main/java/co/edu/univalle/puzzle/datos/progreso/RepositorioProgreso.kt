package co.edu.univalle.puzzle.datos.progreso

import android.content.Context
import co.edu.univalle.puzzle.datos.local.BaseDatosPuzzle
import co.edu.univalle.puzzle.datos.local.PartidaGuardada
import co.edu.univalle.puzzle.datos.local.ResultadoLocal
import co.edu.univalle.puzzle.datos.local.SesionLocal
import co.edu.univalle.puzzle.motor.FinPartida
import co.edu.univalle.puzzle.motor.Puntaje
import co.edu.univalle.puzzle.motor.ResultadoPartida
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

const val PREFIJO_FOTO = "foto:"

fun esFotoPropia(imagenId: String): Boolean = imagenId.startsWith(PREFIJO_FOTO)

data class ResumenPartida(
    val resultado: ResultadoPartida,
    val puntos: Int,
    val nuevoRecord: Boolean,
    val mejorMarca: Int? = null
)

class RepositorioProgreso(context: Context) {
    private val bd = BaseDatosPuzzle.obtener(context.applicationContext)

    suspend fun registrar(
        modo: String,
        dificultad: Int,
        resultado: ResultadoPartida,
        imagenId: String = "",
        ahoraMs: Long = System.currentTimeMillis()
    ): ResumenPartida {
        val cuenta = SesionLocal.cuentaId.value
        val conFoto = esFotoPropia(imagenId)
        val anterior = if (conFoto) null else bd.resultados().record(cuenta, modo, dificultad)
        val marca = if (conFoto) null else bd.resultados().mejorMarca(cuenta, modo, dificultad)
        val fila = resultadoLocal(cuenta, modo, dificultad, resultado, ahoraMs, imagenId)
        bd.resultados().insertar(fila)
        bd.partidas().borrar(cuenta)
        return ResumenPartida(
            resultado, fila.puntos,
            nuevoRecord = fila.completada && !conFoto && Puntaje.esNuevoRecord(anterior, fila.puntos),
            mejorMarca = marca
        )
    }

    suspend fun guardarEnCurso(partida: PartidaGuardada) = bd.partidas().guardar(partida)

    suspend fun partidaEnCurso(): PartidaGuardada? = bd.partidas().deCuenta(SesionLocal.cuentaId.value)

    fun partidaEnCursoFlujo(): Flow<PartidaGuardada?> = bd.partidas().deCuentaFlujo(SesionLocal.cuentaId.value)

    suspend fun borrarEnCurso() = bd.partidas().borrar(SesionLocal.cuentaId.value)

    fun historial(): Flow<List<ResultadoLocal>> = bd.resultados().deCuenta(SesionLocal.cuentaId.value)

    suspend fun completadas(): Int = bd.resultados().completadas(SesionLocal.cuentaId.value)

    fun completadasFlujo(): Flow<Int> = bd.resultados().completadasFlujo(SesionLocal.cuentaId.value)

    fun recordsFlujo(): Flow<Map<Int, Int>> =
        bd.resultados().recordsFlujo(SesionLocal.cuentaId.value).map { lista -> lista.associate { it.dificultad to it.puntos } }

    suspend fun imagenesRecientes(limite: Int): List<String> =
        bd.resultados().imagenesRecientes(SesionLocal.cuentaId.value, limite)

    fun puedeSubirALaNube(): Boolean = !SesionLocal.esInvitado
}

fun resultadoLocal(
    cuentaId: String,
    modo: String,
    dificultad: Int,
    r: ResultadoPartida,
    ahoraMs: Long,
    imagenId: String = ""
) = ResultadoLocal(
    cuentaId = cuentaId,
    modo = modo,
    dificultad = dificultad,
    completada = r.fin == FinPartida.COMPLETADA,
    movimientos = r.movimientos,
    tiempoMs = r.tiempoMs,
    fechaMs = ahoraMs,
    imagenId = imagenId,
    puntos = Puntaje.de(dificultad, r),
    pistas = r.pistas,
    fotoPropia = esFotoPropia(imagenId),
    piezasEnSuLugar = r.piezasEnSuLugar
)

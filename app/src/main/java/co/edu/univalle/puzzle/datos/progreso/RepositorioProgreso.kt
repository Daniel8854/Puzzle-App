package co.edu.univalle.puzzle.datos.progreso

import co.edu.univalle.puzzle.dominio.perfil.Logro
import android.content.Context
import co.edu.univalle.puzzle.datos.local.BaseDatosPuzzle
import co.edu.univalle.puzzle.datos.local.PartidaGuardada
import co.edu.univalle.puzzle.datos.local.ResultadoLocal
import co.edu.univalle.puzzle.datos.local.SesionLocal
import co.edu.univalle.puzzle.dominio.progreso.Racha
import co.edu.univalle.puzzle.dominio.reto.RetoSemanal
import co.edu.univalle.puzzle.motor.FinPartida
import co.edu.univalle.puzzle.motor.Puntaje
import co.edu.univalle.puzzle.motor.RegistroMovimientos
import co.edu.univalle.puzzle.motor.ResultadoPartida
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Las partidas con foto propia usan como imagen «foto:{id}» (T-48). */
const val PREFIJO_FOTO = "foto:"

fun esFotoPropia(imagenId: String): Boolean = imagenId.startsWith(PREFIJO_FOTO)

/** Lo que se muestra en la pantalla de resultado (T-32). */
data class ResumenPartida(
    val resultado: ResultadoPartida,
    val puntos: Int,
    val nuevoRecord: Boolean,
    /** Mejor marca anterior en piezas (T-31); null si es la primera partida de ese modo y tamaño. */
    val mejorMarca: Int? = null,
    /** Logros que se desbloquearon con esta partida (T-59, RF-46). */
    val logrosNuevos: List<Logro> = emptyList()
)

// El invitado nunca sube nada a la nube, así que no aparece en ningún ranking.
class RepositorioProgreso(context: Context) {
    private val bd = BaseDatosPuzzle.obtener(context.applicationContext)

    /**
     * Guarda la partida con sus puntos (T-32) y dice si es nuevo récord personal: mismo modo y
     * dificultad, sin fotos propias (SRS 3.2.3).
     */
    suspend fun registrar(
        modo: String,
        dificultad: Int,
        resultado: ResultadoPartida,
        imagenId: String = "",
        ahoraMs: Long = System.currentTimeMillis(),
        semilla: Long = 0,
        /** Recibe la fila guardada; con ella se sube la partida al ranking (T-83). */
        alGuardar: (ResultadoLocal) -> Unit = {}
    ): ResumenPartida {
        val cuenta = SesionLocal.cuentaId.value
        val conFoto = esFotoPropia(imagenId)
        val anterior = if (conFoto) null else bd.resultados().record(cuenta, modo, dificultad)
        val marca = if (conFoto) null else bd.resultados().mejorMarca(cuenta, modo, dificultad)
        val fila = resultadoLocal(cuenta, modo, dificultad, resultado, ahoraMs, imagenId, semilla)
        bd.resultados().insertar(fila)
        alGuardar(fila)
        bd.partidas().borrar(cuenta)
        return ResumenPartida(
            resultado, fila.puntos,
            nuevoRecord = fila.completada && !conFoto && Puntaje.esNuevoRecord(anterior, fila.puntos),
            mejorMarca = marca
        )
    }

    suspend fun guardarEnCurso(partida: PartidaGuardada) = bd.partidas().guardar(partida)

    suspend fun partidaEnCurso(): PartidaGuardada? = bd.partidas().deCuenta(SesionLocal.cuentaId.value)

    /** Partida guardada al salir o pausar, para «Continuar» en Inicio (T-26, RNF-11). */
    fun partidaEnCursoFlujo(): Flow<PartidaGuardada?> = bd.partidas().deCuentaFlujo(SesionLocal.cuentaId.value)


    fun historial(): Flow<List<ResultadoLocal>> = bd.resultados().deCuenta(SesionLocal.cuentaId.value)

    suspend fun completadas(): Int = bd.resultados().completadas(SesionLocal.cuentaId.value)

    fun completadasFlujo(): Flow<Int> = bd.resultados().completadasFlujo(SesionLocal.cuentaId.value)

    /** Días seguidos con partidas completadas, en hora de Colombia (T-33, RF-22). */
    fun rachaFlujo(ahoraMs: () -> Long = System::currentTimeMillis): Flow<Int> =
        bd.resultados().fechasCompletadas(SesionLocal.cuentaId.value).map { Racha.dias(it, ahoraMs()) }

    /** Mejor puntaje por tamaño de tablero (3, 4 o 5), para «Tu progreso» en Inicio. */
    fun recordsFlujo(): Flow<Map<Int, Int>> =
        bd.resultados().recordsFlujo(SesionLocal.cuentaId.value).map { lista -> lista.associate { it.dificultad to it.puntos } }

    /** Mejor puntaje de la cuenta en el reto semanal; null si aún no lo completa. */
    fun mejorDelReto(reto: RetoSemanal): Flow<Int?> =
        bd.resultados().mejorDeSemilla(SesionLocal.cuentaId.value, reto.semilla, reto.tamano)

    /** Últimas imágenes jugadas por la cuenta, de la más reciente a la más antigua. */
    suspend fun imagenesRecientes(limite: Int): List<String> =
        bd.resultados().imagenesRecientes(SesionLocal.cuentaId.value, limite)

}

fun resultadoLocal(
    cuentaId: String,
    modo: String,
    dificultad: Int,
    r: ResultadoPartida,
    ahoraMs: Long,
    imagenId: String = "",
    semilla: Long = 0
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
    piezasEnSuLugar = r.piezasEnSuLugar,
    semilla = semilla,
    registro = RegistroMovimientos.codificar(r.registro)
)

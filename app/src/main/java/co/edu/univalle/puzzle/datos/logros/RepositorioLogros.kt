package co.edu.univalle.puzzle.datos.logros

import android.content.Context
import co.edu.univalle.puzzle.datos.local.BaseDatosPuzzle
import co.edu.univalle.puzzle.datos.local.LogroObtenido
import co.edu.univalle.puzzle.datos.local.SesionLocal
import co.edu.univalle.puzzle.dominio.perfil.Logro
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Logros obtenidos por cada cuenta, guardados en el teléfono (T-59). */
class RepositorioLogros(context: Context) {
    private val dao = BaseDatosPuzzle.obtener(context.applicationContext).logros()

    fun obtenidos(): Flow<Set<String>> = dao.deCuenta(SesionLocal.cuentaId.value).map { l -> l.map { it.logroId }.toSet() }

    /**
     * Guarda los logros y devuelve solo los que se desbloquearon ahora: si ya estaba, la base no lo
     * inserta otra vez, así repetir la condición no lo otorga de nuevo (RF-46).
     */
    suspend fun otorgar(logros: Collection<Logro>, ahoraMs: Long = System.currentTimeMillis()): List<Logro> {
        val cuenta = SesionLocal.cuentaId.value
        return logros.filter { dao.insertar(LogroObtenido(cuenta, it.id, ahoraMs)) != -1L }
    }
}

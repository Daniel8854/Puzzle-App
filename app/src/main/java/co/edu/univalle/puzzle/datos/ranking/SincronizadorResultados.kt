package co.edu.univalle.puzzle.datos.ranking

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import co.edu.univalle.puzzle.datos.local.BaseDatosPuzzle
import co.edu.univalle.puzzle.datos.nube.Nube
import co.edu.univalle.puzzle.dominio.partidas.Decision
import co.edu.univalle.puzzle.dominio.partidas.EstadoNube
import co.edu.univalle.puzzle.dominio.partidas.Sincronizacion
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Sube al ranking las partidas guardadas en el teléfono (T-35, RNF-13). Se pide al terminar cada
 * partida, al iniciar sesión y al volver la conexión. Si falla la red, la partida sigue pendiente;
 * si las reglas la rechazan (por ejemplo, la temporada ya cerró), ya no se intenta más.
 */
object SincronizadorResultados {
    private val escopo = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val unaALaVez = Mutex()
    @Volatile private var escuchando = false

    fun pedir(context: Context) {
        val app = context.applicationContext
        if (!Nube.disponible(app)) return
        escopo.launch { runCatching { sincronizar(app) } }
    }

    /** Vuelve a intentar cada vez que el teléfono recupera la conexión. */
    fun alVolverLaConexion(context: Context) {
        if (escuchando) return
        escuchando = true
        val app = context.applicationContext
        val red = app.getSystemService(ConnectivityManager::class.java) ?: return
        red.registerDefaultNetworkCallback(object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) = pedir(app)
        })
    }

    private suspend fun sincronizar(context: Context) = unaALaVez.withLock {
        val uid = Nube.uid ?: return@withLock
        val dao = BaseDatosPuzzle.obtener(context).resultados()
        val ranking = RankingNube()
        for (fila in dao.pendientes(uid)) {
            val decision = Sincronizacion.decidir(
                uid, fila.cuentaId, fila.modo, fila.dificultad, fila.imagenId, fila.completada, fila.semilla,
                fila.registro, fila.movimientos, fila.tiempoMs, fila.pistas, fila.fechaMs, System.currentTimeMillis()
            )
            when (decision) {
                Decision.Esperar -> Unit
                Decision.Descartar -> dao.marcarNube(fila.id, EstadoNube.NO_CUENTA)
                is Decision.Subir -> try {
                    ranking.subir(decision.partida)
                    dao.marcarNube(fila.id, EstadoNube.SUBIDA)
                } catch (e: FirebaseFirestoreException) {
                    if (e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                        dao.marcarNube(fila.id, EstadoNube.NO_CUENTA)
                    } else {
                        return@withLock // Sin red: se reintenta al volver la conexión.
                    }
                }
            }
        }
    }
}

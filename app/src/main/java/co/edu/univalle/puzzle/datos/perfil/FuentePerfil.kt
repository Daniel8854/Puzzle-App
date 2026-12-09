package co.edu.univalle.puzzle.datos.perfil

import android.content.Context
import co.edu.univalle.puzzle.datos.nube.Nube
import co.edu.univalle.puzzle.datos.nube.Nube.Colecciones
import co.edu.univalle.puzzle.datos.progreso.RepositorioProgreso
import co.edu.univalle.puzzle.dominio.perfil.PerfilNube
import co.edu.univalle.puzzle.dominio.perfil.Trofeos
import com.google.firebase.firestore.AggregateSource
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import co.edu.univalle.puzzle.datos.logros.RepositorioLogros
import kotlinx.coroutines.tasks.await

/** Datos de la pantalla 12 · Perfil (T-57): progreso del teléfono y perfil, duelos y trofeos de la nube. */
interface FuentePerfil {
    fun miUid(): String?
    fun completadas(): Flow<Int>
    fun racha(): Flow<Int>
    /** Mejor puntaje por dificultad (3, 4 y 5). */
    fun records(): Flow<Map<Int, Int>>
    suspend fun perfil(): PerfilNube?
    /** Duelos ganados como retador o como retado. */
    suspend fun victorias(): Int
    suspend fun trofeos(temporada: String): Trofeos
    /** Ids de los logros obtenidos (T-59). */
    fun logros(): Flow<Set<String>> = flowOf(emptySet())
}

fun fuentePerfil(context: Context): FuentePerfil {
    val progreso = RepositorioProgreso(context.applicationContext)
    val repositorioLogros = RepositorioLogros(context.applicationContext)
    return object : FuentePerfil {
        override fun logros() = repositorioLogros.obtenidos()
        private val db get() = Nube.firestore

        override fun miUid() = Nube.uid
        override fun completadas() = progreso.completadasFlujo()
        override fun racha() = progreso.rachaFlujo()
        override fun records() = progreso.recordsFlujo()

        override suspend fun perfil(): PerfilNube? {
            val uid = Nube.uid ?: return null
            val d = db.collection(Colecciones.USUARIOS).document(uid).get().await()
            return PerfilNube(
                d.getString("nombre").orEmpty(),
                (d.getLong("avatar") ?: 0).toInt(),
                d.getString("codigo"),
                d.getTimestamp("creadoEn")?.toDate()?.time,
                d.getString("foto")
            )
        }

        override suspend fun victorias(): Int {
            val uid = Nube.uid ?: return 0
            val duelos = db.collection(Colecciones.DUELOS)
            return listOf("retador", "retado").sumOf { campo ->
                duelos.whereEqualTo(campo, uid).whereEqualTo("ganador", uid).count().get(AggregateSource.SERVER).await().count.toInt()
            }
        }

        /** Los totales de cada temporada son documentos «temporadas/{mes}/jugadores/{uid}». */
        override suspend fun trofeos(temporada: String): Trofeos {
            val uid = Nube.uid ?: return Trofeos(0, 0)
            val filas = db.collectionGroup(Colecciones.JUGADORES).whereEqualTo("uid", uid).get().await().documents
            val total = filas.sumOf { (it.getLong("trofeos") ?: 0).toInt() }
            val actual = filas.firstOrNull { it.reference.parent.parent?.id == temporada }?.getLong("trofeos")?.toInt() ?: 0
            return Trofeos(actual, total)
        }
    }
}

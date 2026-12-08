package co.edu.univalle.puzzle.datos.ranking

import co.edu.univalle.puzzle.datos.nube.Nube
import co.edu.univalle.puzzle.datos.nube.Nube.Colecciones
import co.edu.univalle.puzzle.dominio.amigos.JugadorEncontrado
import co.edu.univalle.puzzle.dominio.ranking.FilaRanking
import co.edu.univalle.puzzle.dominio.ranking.Posicion
import com.google.firebase.Timestamp
import com.google.firebase.firestore.AggregateSource
import com.google.firebase.firestore.DocumentSnapshot
import java.util.Date
import com.google.firebase.firestore.FieldPath
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.tasks.await

interface FuenteRanking {
    fun miUid(): String?
    suspend fun tabla(temporada: String, porTrofeos: Boolean): List<Posicion>
    suspend fun totales(temporada: String, uids: List<String>, porTrofeos: Boolean): List<FilaRanking>
    suspend fun amigos(): List<String>
    suspend fun perfiles(uids: List<String>): Map<String, JugadorEncontrado>
    suspend fun puesto(temporada: String, porTrofeos: Boolean, mia: FilaRanking): Int
}

class RepositorioRanking : FuenteRanking {
    private val db get() = Nube.firestore

    override fun miUid(): String? = Nube.uid

    override suspend fun tabla(temporada: String, porTrofeos: Boolean): List<Posicion> =
        RankingNube().tabla(temporada, porTrofeos, LIMITE)

    override suspend fun totales(temporada: String, uids: List<String>, porTrofeos: Boolean): List<FilaRanking> {
        val campo = if (porTrofeos) "trofeos" else "puntos"
        val jugadores = db.collection(Colecciones.TEMPORADAS).document(temporada).collection(Colecciones.JUGADORES)
        return uids.distinct().chunked(30).flatMap { grupo ->
            jugadores.whereIn(FieldPath.documentId(), grupo).get().await().documents.map { fila(it, campo) }
        }
    }

    override suspend fun amigos(): List<String> {
        val yo = Nube.uid ?: return emptyList()
        return db.collection(Colecciones.USUARIOS).document(yo).collection(Colecciones.AMIGOS).get().await().documents.map { it.id }
    }

    override suspend fun perfiles(uids: List<String>): Map<String, JugadorEncontrado> = coroutineScope {
        uids.distinct().map { uid ->
            async {
                runCatching {
                    val d = db.collection(Colecciones.USUARIOS).document(uid).get().await()
                    JugadorEncontrado(uid, d.getString("nombre").orEmpty(), (d.getLong("avatar") ?: 0).toInt())
                }.getOrNull()
            }
        }.mapNotNull { it.await() }.associateBy { it.uid }
    }

    override suspend fun puesto(temporada: String, porTrofeos: Boolean, mia: FilaRanking): Int {
        val campo = if (porTrofeos) "trofeos" else "puntos"
        val jugadores = db.collection(Colecciones.TEMPORADAS).document(temporada).collection(Colecciones.JUGADORES)
        val mas = jugadores.whereGreaterThan(campo, mia.total).count().get(AggregateSource.SERVER).await().count
        val antes = jugadores.whereEqualTo(campo, mia.total)
            .whereLessThan("alcanzadoEn", Timestamp(Date(mia.alcanzadoEnMs)))
            .count().get(AggregateSource.SERVER).await().count
        return (mas + antes).toInt() + 1
    }

    private fun fila(d: DocumentSnapshot, campo: String) = FilaRanking(
        d.getString("uid") ?: d.id,
        d.getLong(campo)?.toInt() ?: 0,
        d.getTimestamp("alcanzadoEn")?.toDate()?.time ?: 0
    )

    companion object {
        const val LIMITE = 50L
    }
}

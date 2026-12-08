package co.edu.univalle.puzzle.datos.duelo

import co.edu.univalle.puzzle.datos.catalogo.RepositorioCatalogo
import co.edu.univalle.puzzle.datos.nube.Nube
import co.edu.univalle.puzzle.datos.nube.Nube.Colecciones
import co.edu.univalle.puzzle.dominio.duelo.Busqueda
import co.edu.univalle.puzzle.dominio.duelo.EstadoDuelo
import co.edu.univalle.puzzle.dominio.juego.ImagenAutomatica
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlin.random.Random

interface FuenteEmparejamiento {
    fun miUid(): String?
    suspend fun candidatos(dificultad: Int): List<Busqueda>
    suspend fun emparejar(rival: String, dificultad: Int): String?
    suspend fun publicar(dificultad: Int)
    fun miBusqueda(): Flow<Busqueda?>
    suspend fun cancelar()
}

class RepositorioEmparejamiento(
    private val catalogo: RepositorioCatalogo,
    private val aleatorio: Random = Random.Default
) : FuenteEmparejamiento {
    private val db get() = Nube.firestore
    private val busquedas get() = db.collection(Colecciones.BUSQUEDAS)

    override fun miUid(): String? = Nube.uid

    override suspend fun candidatos(dificultad: Int): List<Busqueda> =
        busquedas.whereEqualTo("dificultad", dificultad).whereEqualTo("dueloId", null)
            .orderBy("creadaEn", Query.Direction.ASCENDING).limit(10)
            .get().await().documents.mapNotNull(::busqueda)

    override suspend fun emparejar(rival: String, dificultad: Int): String? {
        val yo = Nube.uid ?: error("Sin sesión")
        val imagen = ImagenAutomatica.elegir(catalogo.todas().map { it.id }, emptyList(), aleatorio) ?: error("Sin imágenes")
        val semilla = aleatorio.nextLong()
        val duelo = db.collection(Colecciones.DUELOS).document()
        val suya = busquedas.document(rival)
        val mia = busquedas.document(yo)
        return db.runTransaction { t ->
            val otra = t.get(suya)
            if (!otra.exists() || otra.getString("dueloId") != null || (otra.getLong("dificultad") ?: 0).toInt() != dificultad) {
                return@runTransaction null
            }
            val propia = t.get(mia)
            if (propia.exists() && propia.getString("dueloId") != null) return@runTransaction null
            t.set(
                duelo,
                mapOf(
                    "retador" to yo,
                    "retado" to rival,
                    "estado" to EstadoDuelo.SALA.clave,
                    "tipo" to TIPO_AZAR,
                    "dificultad" to dificultad,
                    "imagenId" to imagen,
                    "semilla" to semilla,
                    "creadoEn" to FieldValue.serverTimestamp(),
                    "actualizadoEn" to FieldValue.serverTimestamp()
                )
            )
            t.update(suya, "dueloId", duelo.id)
            if (propia.exists()) t.delete(mia)
            duelo.id
        }.await()
    }

    override suspend fun publicar(dificultad: Int) {
        val yo = Nube.uid ?: error("Sin sesión")
        busquedas.document(yo).set(
            mapOf("dificultad" to dificultad, "creadaEn" to FieldValue.serverTimestamp(), "dueloId" to null)
        ).await()
    }

    override fun miBusqueda(): Flow<Busqueda?> = callbackFlow {
        val yo = Nube.uid ?: run { trySend(null); close(); return@callbackFlow }
        val registro = busquedas.document(yo).addSnapshotListener { d, _ -> trySend(d?.let(::busqueda)) }
        awaitClose { registro.remove() }
    }

    override suspend fun cancelar() {
        val yo = Nube.uid ?: return
        busquedas.document(yo).delete().await()
    }

    private fun busqueda(d: DocumentSnapshot): Busqueda? {
        if (!d.exists()) return null
        return Busqueda(
            uid = d.id,
            dificultad = (d.getLong("dificultad") ?: return null).toInt(),
            creadaEnMs = d.getTimestamp("creadaEn")?.toDate()?.time ?: System.currentTimeMillis(),
            dueloId = d.getString("dueloId")
        )
    }

    companion object {
        const val TIPO_AZAR = "azar"
    }
}

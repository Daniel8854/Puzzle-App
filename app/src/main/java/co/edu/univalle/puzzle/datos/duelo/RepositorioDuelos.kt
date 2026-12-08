package co.edu.univalle.puzzle.datos.duelo

import co.edu.univalle.puzzle.datos.catalogo.RepositorioCatalogo
import co.edu.univalle.puzzle.datos.nube.Nube
import co.edu.univalle.puzzle.datos.nube.Nube.Colecciones
import co.edu.univalle.puzzle.dominio.amigos.JugadorEncontrado
import co.edu.univalle.puzzle.dominio.duelo.AvanceDuelo
import co.edu.univalle.puzzle.dominio.duelo.Duelo
import co.edu.univalle.puzzle.dominio.duelo.EstadoDuelo
import co.edu.univalle.puzzle.dominio.duelo.MotivoDuelo
import co.edu.univalle.puzzle.dominio.duelo.ResultadoSubido
import co.edu.univalle.puzzle.dominio.juego.ImagenAutomatica
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.MetadataChanges
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.tasks.await
import kotlin.random.Random

interface FuenteDuelos {
    fun miUid(): String?
    fun duelos(): Flow<List<Duelo>>
    fun duelo(id: String): Flow<Duelo?>
    fun amigos(): Flow<List<JugadorEncontrado>>
    suspend fun jugador(uid: String): JugadorEncontrado?
    suspend fun crear(retado: String, dificultad: Int): String
    suspend fun cambiar(duelo: Duelo, estado: EstadoDuelo, motivo: MotivoDuelo? = null)

    fun avance(dueloId: String, uid: String): Flow<AvanceDuelo?> = emptyFlow()

    suspend fun publicarAvance(dueloId: String, avance: AvanceDuelo) {}

    fun resultados(dueloId: String): Flow<Map<String, ResultadoSubido>> = emptyFlow()

    fun validaciones(dueloId: String): Flow<Map<String, Boolean>> = emptyFlow()

    suspend fun validar(dueloId: String, valido: Boolean) {}
}

class RepositorioDuelos(
    private val catalogo: RepositorioCatalogo,
    private val aleatorio: Random = Random.Default
) : FuenteDuelos {
    private val db get() = Nube.firestore
    private val coleccion get() = db.collection(Colecciones.DUELOS)

    override fun miUid(): String? = Nube.uid

    override fun duelos(): Flow<List<Duelo>> = callbackFlow {
        val yo = Nube.uid ?: run { trySend(emptyList()); close(); return@callbackFlow }
        var comoRetador = emptyList<Duelo>()
        var comoRetado = emptyList<Duelo>()
        fun enviar() { trySend((comoRetador + comoRetado).distinctBy { it.id }) }
        val a = coleccion.whereEqualTo("retador", yo).addSnapshotListener { c, _ ->
            comoRetador = c?.documents.orEmpty().mapNotNull(::duelo); enviar()
        }
        val b = coleccion.whereEqualTo("retado", yo).addSnapshotListener { c, _ ->
            comoRetado = c?.documents.orEmpty().mapNotNull(::duelo); enviar()
        }
        awaitClose { a.remove(); b.remove() }
    }

    override fun duelo(id: String): Flow<Duelo?> = callbackFlow {
        val registro = coleccion.document(id).addSnapshotListener { d, _ -> trySend(d?.let(::duelo)) }
        awaitClose { registro.remove() }
    }

    override fun amigos(): Flow<List<JugadorEncontrado>> = callbackFlow {
        val yo = Nube.uid ?: run { trySend(emptyList()); close(); return@callbackFlow }
        val registro = db.collection(Colecciones.USUARIOS).document(yo).collection(Colecciones.AMIGOS)
            .orderBy("nombre")
            .addSnapshotListener { c, _ ->
                trySend(c?.documents.orEmpty().map { JugadorEncontrado(it.id, it.getString("nombre").orEmpty(), (it.getLong("avatar") ?: 0).toInt()) })
            }
        awaitClose { registro.remove() }
    }

    override suspend fun jugador(uid: String): JugadorEncontrado? = runCatching {
        val d = db.collection(Colecciones.USUARIOS).document(uid).get().await()
        JugadorEncontrado(uid, d.getString("nombre").orEmpty(), (d.getLong("avatar") ?: 0).toInt())
    }.getOrNull()

    override suspend fun crear(retado: String, dificultad: Int): String {
        val yo = Nube.uid ?: error("Sin sesión")
        val imagenes = catalogo.todas().map { it.id }
        val imagen = ImagenAutomatica.elegir(imagenes, emptyList(), aleatorio) ?: error("Sin imágenes")
        val ref = coleccion.document()
        ref.set(
            mapOf(
                "retador" to yo,
                "retado" to retado,
                "estado" to EstadoDuelo.ESPERANDO.clave,
                "dificultad" to dificultad,
                "imagenId" to imagen,
                "semilla" to aleatorio.nextLong(),
                "creadoEn" to FieldValue.serverTimestamp(),
                "actualizadoEn" to FieldValue.serverTimestamp()
            )
        ).await()
        return ref.id
    }

    override suspend fun cambiar(duelo: Duelo, estado: EstadoDuelo, motivo: MotivoDuelo?) {
        val campos = buildMap<String, Any> {
            put("estado", estado.clave)
            put("actualizadoEn", FieldValue.serverTimestamp())
            motivo?.let { put("motivo", it.clave) }
        }
        coleccion.document(duelo.id).update(campos).await()
    }

    override fun avance(dueloId: String, uid: String): Flow<AvanceDuelo?> = callbackFlow {
        val registro = coleccion.document(dueloId).collection(Colecciones.VIVO).document(uid)
            .addSnapshotListener(MetadataChanges.INCLUDE) { d, _ ->
                if (d == null || !d.exists() || d.metadata.hasPendingWrites() || d.metadata.isFromCache) return@addSnapshotListener
                trySend(
                    AvanceDuelo(
                        piezas = (d.getLong("piezas") ?: 0).toInt(),
                        total = (d.getLong("total") ?: 0).toInt(),
                        movimientos = (d.getLong("movimientos") ?: 0).toInt(),
                        tiempoMs = d.getLong("tiempoMs") ?: 0,
                        pistas = (d.getLong("pistas") ?: 0).toInt()
                    )
                )
            }
        awaitClose { registro.remove() }
    }

    override suspend fun publicarAvance(dueloId: String, avance: AvanceDuelo) {
        val yo = Nube.uid ?: return
        coleccion.document(dueloId).collection(Colecciones.VIVO).document(yo).set(
            mapOf(
                "piezas" to avance.piezas,
                "total" to avance.total,
                "movimientos" to avance.movimientos,
                "tiempoMs" to avance.tiempoMs,
                "pistas" to avance.pistas,
                "latido" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    override fun resultados(dueloId: String): Flow<Map<String, ResultadoSubido>> = callbackFlow {
        val registro = coleccion.document(dueloId).collection(Colecciones.RESULTADOS)
            .addSnapshotListener(MetadataChanges.INCLUDE) { c, _ ->
                if (c == null || c.metadata.hasPendingWrites() || c.metadata.isFromCache) return@addSnapshotListener
                trySend(c.documents.associate { d ->
                    d.id to ResultadoSubido(
                        completada = d.getBoolean("completada") == true,
                        movimientos = (d.getLong("movimientos") ?: 0).toInt(),
                        tiempoMs = d.getLong("tiempoMs") ?: 0,
                        pistas = (d.getLong("pistas") ?: 0).toInt(),
                        puntos = (d.getLong("puntos") ?: 0).toInt(),
                        registro = d.getString("registro").orEmpty()
                    )
                })
            }
        awaitClose { registro.remove() }
    }

    override fun validaciones(dueloId: String): Flow<Map<String, Boolean>> = callbackFlow {
        val registro = coleccion.document(dueloId).collection(Colecciones.VALIDACIONES)
            .addSnapshotListener { c, _ ->
                trySend(c?.documents.orEmpty().associate { it.id to (it.getBoolean("valido") == true) })
            }
        awaitClose { registro.remove() }
    }

    override suspend fun validar(dueloId: String, valido: Boolean) {
        val yo = Nube.uid ?: return
        coleccion.document(dueloId).collection(Colecciones.VALIDACIONES).document(yo)
            .set(mapOf("valido" to valido, "validadoEn" to FieldValue.serverTimestamp())).await()
    }

    companion object {
        fun duelo(d: DocumentSnapshot): Duelo? {
            if (!d.exists()) return null
            val estado = EstadoDuelo.desde(d.getString("estado")) ?: return null
            return Duelo(
                id = d.id,
                retador = d.getString("retador") ?: return null,
                retado = d.getString("retado") ?: return null,
                estado = estado,
                dificultad = (d.getLong("dificultad") ?: return null).toInt(),
                imagenId = d.getString("imagenId").orEmpty(),
                semilla = d.getLong("semilla") ?: 0,
                actualizadoEnMs = d.getTimestamp("actualizadoEn")?.toDate()?.time ?: System.currentTimeMillis(),
                alAzar = d.getString("tipo") == RepositorioEmparejamiento.TIPO_AZAR,
                motivo = MotivoDuelo.entries.firstOrNull { it.clave == d.getString("motivo") },
                ganador = d.getString("ganador")
            )
        }
    }
}

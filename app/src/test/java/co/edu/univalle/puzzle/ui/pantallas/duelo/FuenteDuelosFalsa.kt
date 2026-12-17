package co.edu.univalle.puzzle.ui.pantallas.duelo

import co.edu.univalle.puzzle.datos.duelo.FuenteDuelos
import co.edu.univalle.puzzle.dominio.amigos.JugadorEncontrado
import co.edu.univalle.puzzle.dominio.duelo.AvanceDuelo
import co.edu.univalle.puzzle.dominio.duelo.Duelo
import co.edu.univalle.puzzle.dominio.duelo.EstadoDuelo
import co.edu.univalle.puzzle.dominio.duelo.MotivoDuelo
import co.edu.univalle.puzzle.dominio.duelo.ResultadoSubido
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/** Nube de mentira para las pruebas de las pantallas de duelo. «ana» es quien usa la app. */
class FuenteDuelosFalsa(
    amigos: List<JugadorEncontrado> = listOf(JugadorEncontrado("luis", "Luis", 1), JugadorEncontrado("sofia", "Sofía", 2)),
    duelos: List<Duelo> = emptyList(),
    var falla: Boolean = false
) : FuenteDuelos {
    val amigosFlujo = MutableStateFlow(amigos)
    val duelosFlujo = MutableStateFlow(duelos)
    val creados = mutableListOf<Pair<String, Int>>()
    /** Imagen elegida en cada desafío creado (null = automática). */
    val imagenesElegidas = mutableListOf<String?>()
    val cambios = mutableListOf<Triple<String, EstadoDuelo, MotivoDuelo?>>()

    override fun miUid() = "ana"

    /** T-60: puntos subidos por duelo; cuenta las lecturas. */
    val puntosPorDuelo = mutableMapOf<String, Map<String, Int>>()
    var lecturasPuntos = 0
    override suspend fun puntos(dueloId: String): Map<String, Int> {
        lecturasPuntos++
        return puntosPorDuelo[dueloId].orEmpty()
    }
    override fun duelos(): Flow<List<Duelo>> = duelosFlujo
    override fun duelo(id: String): Flow<Duelo?> = duelosFlujo.map { l -> l.firstOrNull { it.id == id } }
    override fun amigos(): Flow<List<JugadorEncontrado>> = amigosFlujo
    override suspend fun jugador(uid: String) = amigosFlujo.value.firstOrNull { it.uid == uid } ?: JugadorEncontrado(uid, "Ana", 0)

    override suspend fun crear(retado: String, dificultad: Int, imagenId: String?): String {
        val id = crear(retado, dificultad)
        imagenesElegidas += imagenId
        return id
    }

    override suspend fun crear(retado: String, dificultad: Int): String {
        if (falla) error("sin red")
        creados += retado to dificultad
        val id = "d${creados.size}"
        duelosFlujo.value = duelosFlujo.value + Duelo(id, "ana", retado, EstadoDuelo.ESPERANDO, dificultad, "img", 7, 0)
        return id
    }

    /** Avance en vivo de cada jugador (T-39) y lo que publicó «ana». */
    val avances = MutableStateFlow<Map<String, AvanceDuelo>>(emptyMap())
    val publicados = mutableListOf<AvanceDuelo>()
    /** Señales propias que confirma el servidor, una por cada envío (T-40). */
    private val propios = MutableSharedFlow<AvanceDuelo>(replay = 1, extraBufferCapacity = 64)
    override fun avance(dueloId: String, uid: String): Flow<AvanceDuelo?> =
        if (uid == miUid()) propios else avances.map { it[uid] }
    /** Sin red, lo publicado no llega al servidor y no vuelve confirmado. */
    var sinRed = false
    override suspend fun publicarAvance(dueloId: String, avance: AvanceDuelo) {
        publicados += avance
        if (!sinRed) propios.tryEmit(avance)
    }

    /** Resultados y validaciones cruzadas (T-41). */
    val resultadosFlujo = MutableStateFlow<Map<String, ResultadoSubido>>(emptyMap())
    val validacionesFlujo = MutableStateFlow<Map<String, Boolean>>(emptyMap())
    var fallaValidar = false
    override fun resultados(dueloId: String): Flow<Map<String, ResultadoSubido>> = resultadosFlujo
    override fun validaciones(dueloId: String): Flow<Map<String, Boolean>> = validacionesFlujo
    override suspend fun validar(dueloId: String, valido: Boolean) {
        if (fallaValidar) error("sin red")
        validacionesFlujo.value = validacionesFlujo.value + ("ana" to valido)
    }

    override suspend fun cambiar(duelo: Duelo, estado: EstadoDuelo, motivo: MotivoDuelo?) {
        if (falla) error("sin red")
        cambios += Triple(duelo.id, estado, motivo)
        duelosFlujo.value = duelosFlujo.value.map { if (it.id == duelo.id) it.copy(estado = estado, motivo = motivo) else it }
    }
}

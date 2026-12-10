package co.edu.univalle.puzzle.datos.perfil

import co.edu.univalle.puzzle.datos.nube.Nube
import co.edu.univalle.puzzle.datos.nube.Nube.Colecciones
import co.edu.univalle.puzzle.dominio.amigos.JugadorEncontrado
import co.edu.univalle.puzzle.dominio.perfil.CambiosPerfil
import co.edu.univalle.puzzle.dominio.perfil.EdicionPerfil
import co.edu.univalle.puzzle.dominio.perfil.ErrorEdicion
import com.google.firebase.firestore.FieldValue
import kotlinx.coroutines.tasks.await

/** Guarda «Editar perfil» (T-58); devuelve null si salió bien. */
interface GuardadoPerfil {
    suspend fun guardar(cambios: CambiosPerfil): ErrorEdicion?
}

/**
 * Todo en una sola escritura: el perfil, la reserva del nombre nuevo (y se libera la anterior) y la
 * copia del nombre y el avatar en la lista de cada amigo, para que lo vean actualizado (RF-48).
 * Las reglas de Firestore revisan cada parte.
 */
class EdicionPerfilNube : GuardadoPerfil {
    private val db get() = Nube.firestore

    override suspend fun guardar(cambios: CambiosPerfil): ErrorEdicion? = try {
        val uid = Nube.uid ?: error("Sin sesión")
        if ((cambios.foto?.length ?: 0) > EdicionPerfil.MAX_FOTO) return ErrorEdicion.FOTO_GRANDE
        val perfil = db.collection(Colecciones.USUARIOS).document(uid)
        val actual = perfil.get().await()
        val claveVieja = actual.getString("nombreMinusculas")
        val nombre = cambios.nombre ?: actual.getString("nombre").orEmpty()
        val claveNueva = EdicionPerfil.clave(nombre)
        if (cambios.nombre != null && claveNueva != claveVieja) {
            val reserva = db.collection(Colecciones.NOMBRES).document(claveNueva).get().await()
            if (reserva.exists() && reserva.getString("uid") != uid) return ErrorEdicion.NOMBRE_EN_USO
        }
        val amigos = perfil.collection(Colecciones.AMIGOS).get().await().documents.map { it.id }
        val campos = mutableMapOf<String, Any>(
            "avatar" to cambios.avatar,
            "foto" to (cambios.foto ?: FieldValue.delete())
        )
        if (cambios.nombre != null) {
            campos["nombre"] = nombre
            campos["nombreMinusculas"] = claveNueva
        }
        db.batch().apply {
            update(perfil, campos)
            if (cambios.nombre != null && claveNueva != claveVieja) {
                set(db.collection(Colecciones.NOMBRES).document(claveNueva), mapOf("uid" to uid))
                claveVieja?.let { delete(db.collection(Colecciones.NOMBRES).document(it)) }
            }
            amigos.forEach { amigo ->
                update(
                    db.collection(Colecciones.USUARIOS).document(amigo).collection(Colecciones.AMIGOS).document(uid),
                    mapOf("nombre" to nombre, "avatar" to cambios.avatar)
                )
            }
        }.commit().await()
        MiJugador.establecer(JugadorEncontrado(uid, nombre, cambios.avatar, cambios.foto))
        null
    } catch (e: Exception) {
        ErrorEdicion.SIN_CONEXION
    }
}

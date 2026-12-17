package co.edu.univalle.puzzle.datos.amigos

import co.edu.univalle.puzzle.datos.nube.Nube
import co.edu.univalle.puzzle.datos.nube.Nube.Colecciones
import co.edu.univalle.puzzle.dominio.amigos.JugadorEncontrado
import com.google.firebase.firestore.DocumentSnapshot
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.tasks.await

/** Un jugador a partir de su documento «usuarios/{uid}», con su foto de perfil si la puso. */
fun jugadorDe(doc: DocumentSnapshot): JugadorEncontrado =
    JugadorEncontrado(doc.id, doc.getString("nombre").orEmpty(), (doc.getLong("avatar") ?: 0).toInt(), doc.getString("foto"))

/**
 * La lista de amigos guarda solo nombre y avatar; la foto vive en el perfil de cada uno («usuarios/{uid}»,
 * que leen todos los jugadores registrados). Aquí se le agrega a cada jugador; si una lectura falla, ese
 * jugador queda sin foto y se ve su personaje.
 */
suspend fun List<JugadorEncontrado>.conFotos(): List<JugadorEncontrado> = coroutineScope {
    val usuarios = Nube.firestore.collection(Colecciones.USUARIOS)
    map { j ->
        async {
            val foto = runCatching { usuarios.document(j.uid).get().await().getString("foto") }.getOrNull()
            if (foto != null) j.copy(foto = foto) else j
        }
    }.map { it.await() }
}

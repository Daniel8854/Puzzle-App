package co.edu.univalle.puzzle.datos.perfil

import co.edu.univalle.puzzle.datos.amigos.jugadorDe
import co.edu.univalle.puzzle.datos.nube.Nube
import co.edu.univalle.puzzle.datos.nube.Nube.Colecciones
import co.edu.univalle.puzzle.dominio.amigos.JugadorEncontrado
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await

/**
 * El jugador de esta sesión (su nombre, avatar y foto), para pintar «Tú» en las pantallas de duelo
 * sin pedirlo de nuevo en cada una. Se carga una vez por cuenta y se actualiza al editar el perfil.
 */
object MiJugador {
    private val _actual = MutableStateFlow<JugadorEncontrado?>(null)
    val actual: StateFlow<JugadorEncontrado?> = _actual.asStateFlow()

    /** Lee el perfil propio si aún no está cargado o si cambió la cuenta; ante un fallo no cambia nada. */
    suspend fun cargar() {
        val uid = Nube.uid
        if (uid == null) {
            _actual.value = null
            return
        }
        if (_actual.value?.uid == uid) return
        runCatching {
            _actual.value = jugadorDe(Nube.firestore.collection(Colecciones.USUARIOS).document(uid).get().await())
        }
    }

    /** Tras guardar «Editar perfil»: se ve el cambio al instante, sin otra lectura. */
    fun establecer(jugador: JugadorEncontrado) {
        _actual.value = jugador
    }
}

package co.edu.univalle.puzzle.datos.cuenta

import android.content.Context
import co.edu.univalle.puzzle.datos.fotos.RepositorioFotos
import co.edu.univalle.puzzle.datos.local.BaseDatosPuzzle
import co.edu.univalle.puzzle.datos.local.ModoInvitado
import co.edu.univalle.puzzle.datos.local.RepositorioPreferencias
import co.edu.univalle.puzzle.datos.local.SesionLocal
import co.edu.univalle.puzzle.datos.nube.Nube
import co.edu.univalle.puzzle.datos.nube.Nube.Colecciones
import co.edu.univalle.puzzle.dominio.cuenta.CuentaParaBorrar
import co.edu.univalle.puzzle.dominio.cuenta.ESTADOS_DUELO_ACTIVO
import co.edu.univalle.puzzle.dominio.cuenta.ErrorBorrado
import co.edu.univalle.puzzle.dominio.cuenta.ResultadoBorrado
import co.edu.univalle.puzzle.dominio.cuenta.documentosABorrar
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.tasks.await

/**
 * Cerrar sesión y eliminar la cuenta (T-20, RF-05, RF-07, RNF-17). Con el plan Spark no hay
 * servidor: la app borra sus propios datos y las reglas de Firestore solo se lo permiten al dueño.
 *
 * Orden: confirmar identidad → revisar duelos activos → borrar en Firestore (una sola operación) →
 * borrar fotos y datos de este teléfono → borrar la cuenta de Authentication.
 */
class BorradoCuentaFirebase(context: Context) : CuentaParaBorrar {
    private val app = context.applicationContext

    override fun usaGoogle(): Boolean =
        Nube.disponible(app) && Nube.auth.currentUser?.providerData?.any { it.providerId == GoogleAuthProvider.PROVIDER_ID } == true

    override fun cerrarSesion() = ServicioCuentaFirebase(app).cerrarSesion()

    override suspend fun eliminar(contrasena: String?, pedirTokenGoogle: suspend () -> String?): ResultadoBorrado {
        if (!Nube.disponible(app)) return ResultadoBorrado.Error(ErrorBorrado.SIN_CONEXION)
        val usuario = Nube.auth.currentUser ?: return ResultadoBorrado.Error(ErrorBorrado.DESCONOCIDO)
        val uid = usuario.uid
        return try {
            // 1. Firebase pide un inicio de sesión reciente para borrar la cuenta.
            val credencial = if (usaGoogle()) {
                val token = pedirTokenGoogle() ?: return ResultadoBorrado.Error(ErrorBorrado.GOOGLE_CANCELADO)
                GoogleAuthProvider.getCredential(token, null)
            } else {
                if (contrasena.isNullOrEmpty()) return ResultadoBorrado.Error(ErrorBorrado.CONTRASENA)
                EmailAuthProvider.getCredential(usuario.email.orEmpty(), contrasena)
            }
            usuario.reauthenticate(credencial).await()

            // 2. No se puede con un duelo activo.
            val db = Nube.firestore
            val duelos = db.collection(Colecciones.DUELOS)
            val activos = listOf("retador", "retado").sumOf { campo ->
                duelos.whereEqualTo(campo, uid).whereIn("estado", ESTADOS_DUELO_ACTIVO).get().await().size()
            }
            if (activos > 0) return ResultadoBorrado.Error(ErrorBorrado.DUELO_ACTIVO)

            // 3. Todo lo suyo en Firestore, en una sola operación.
            val perfil = db.collection(Colecciones.USUARIOS).document(uid)
            val datos = perfil.get().await()
            val amigos = perfil.collection("amigos").get().await().documents.map { it.id }
            val privados = perfil.collection("privado").get().await().documents.map { it.id }
            val solicitudes = db.collection(Colecciones.SOLICITUDES)
            val enviadas = solicitudes.whereEqualTo("de", uid).get().await().documents.map { it.id }
            val recibidas = solicitudes.whereEqualTo("para", uid).get().await().documents.map { it.id }
            val ranking = listOf(
                db.collection(Colecciones.PARTIDAS),
                db.collectionGroup(Colecciones.JUGADORES),
                db.collectionGroup(Colecciones.CONTADOS)
            ).flatMap { q -> q.whereEqualTo("uid", uid).get().await().documents.map { it.reference.path } }
            val rutas = documentosABorrar(
                uid, datos.getString("nombreMinusculas"), datos.getString("codigo"), amigos, enviadas + recibidas, privados,
                ranking
            )
            // Una operación admite 500 escrituras; con más amigos se borra por partes.
            rutas.chunked(450).forEach { parte ->
                db.batch().apply { parte.forEach { delete(db.document(it)) } }.commit().await()
            }

            // 4. Fotos y datos de este teléfono.
            borrarDatosLocales(uid)

            // 5. La cuenta: ya no puede volver a iniciar sesión.
            usuario.delete().await()
            SesionLocal.usarInvitado()
            ModoInvitado.fijar(app, false)
            ResultadoBorrado.Exito
        } catch (e: FirebaseAuthInvalidCredentialsException) {
            ResultadoBorrado.Error(ErrorBorrado.CONTRASENA)
        } catch (e: FirebaseNetworkException) {
            ResultadoBorrado.Error(ErrorBorrado.SIN_CONEXION)
        } catch (e: Exception) {
            ResultadoBorrado.Error(ErrorBorrado.DESCONOCIDO)
        }
    }

    private suspend fun borrarDatosLocales(uid: String) {
        val bd = BaseDatosPuzzle.obtener(app)
        RepositorioFotos(app).borrarTodas(uid)
        bd.resultados().borrarDeCuenta(uid)
        bd.logros().borrarDeCuenta(uid)
        bd.partidas().borrar(uid)
        RepositorioPreferencias(app).borrarCuenta(uid)
    }
}

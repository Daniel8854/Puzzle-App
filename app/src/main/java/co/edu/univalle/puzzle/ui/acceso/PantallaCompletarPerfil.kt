package co.edu.univalle.puzzle.ui.acceso

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import co.edu.univalle.puzzle.ui.tema.Iconos

/**
 * Primera vez con Google (T-16): se pide el nombre de jugador, el avatar y la aceptación del aviso,
 * igual que en el registro con correo (RF-01). La lógica está en [CompletarPerfilViewModel].
 */
@Composable
fun PantallaCompletarPerfil(
    vm: CompletarPerfilViewModel,
    alListo: () -> Unit,
    alVerPrivacidad: () -> Unit
) {
    val estado by vm.estado.collectAsStateWithLifecycle()
    LaunchedEffect(estado.listo) { if (estado.listo) alListo() }

    PlantillaAcceso("Completa tu perfil", "Elige cómo te verán los demás jugadores") {
        SelectorAvatar(estado.avatar, vm::elegirAvatar)
        CampoAcceso("Nombre de jugador", estado.nombre, vm::cambiarNombre,
            ayuda = "De 3 a 20 caracteres", error = estado.error, icono = Iconos.Perfil)
        CasillaAcceso("Soy mayor de 18 años", estado.mayorDeEdad, vm::cambiarMayorDeEdad)
        CasillaAcceso("Acepto el aviso de privacidad", estado.aceptoPrivacidad, vm::cambiarAceptoPrivacidad,
            enlace = "Ver" to alVerPrivacidad)
        BotonPrincipal("Continuar", habilitado = estado.puedeContinuar, cargando = estado.cargando, alPulsar = vm::continuar)
    }
}

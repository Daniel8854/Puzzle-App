package co.edu.univalle.puzzle.ui.acceso

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import co.edu.univalle.puzzle.ui.tema.Iconos
import co.edu.univalle.puzzle.ui.tema.PuzzleTheme
import co.edu.univalle.puzzle.ui.tema.sacudir

@Composable
fun PantallaLogin(
    vm: LoginViewModel,
    alEntrar: () -> Unit,
    alIrARegistro: () -> Unit,
    alIrARecuperar: () -> Unit,
    alJugarComoInvitado: () -> Unit,
    alContinuarConGoogle: (() -> Unit)? = null
) {
    val estado by vm.estado.collectAsStateWithLifecycle()
    LaunchedEffect(estado.entro) { if (estado.entro) alEntrar() }
    ContenidoLogin(
        estado = estado,
        alCambiarCorreo = vm::cambiarCorreo,
        alCambiarContrasena = vm::cambiarContrasena,
        alEntrar = vm::entrar,
        alIrARegistro = alIrARegistro,
        alIrARecuperar = alIrARecuperar,
        alJugarComoInvitado = alJugarComoInvitado,
        alContinuarConGoogle = alContinuarConGoogle
    )
}

@Composable
fun ContenidoLogin(
    estado: EstadoLogin,
    alCambiarCorreo: (String) -> Unit,
    alCambiarContrasena: (String) -> Unit,
    alEntrar: () -> Unit,
    alIrARegistro: () -> Unit,
    alIrARecuperar: () -> Unit,
    alJugarComoInvitado: () -> Unit,
    alContinuarConGoogle: (() -> Unit)?
) {
    PlantillaAcceso("Puzzly", "Arma, compite y supera tus récords", conLogo = true) {
        Text("Inicia sesión", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Color.White)
        CampoAcceso(
            "Correo electrónico", estado.correo, alCambiarCorreo, "tu@correo.com",
            teclado = KeyboardType.Email, icono = Iconos.Correo
        )
        CampoAcceso(
            "Contraseña", estado.contrasena, alCambiarContrasena, "••••••••",
            esContrasena = true, icono = Iconos.Candado
        )
        TextButton(
            onClick = alIrARecuperar, modifier = Modifier.align(Alignment.End),
            colors = ButtonDefaults.textButtonColors(contentColor = Color.White)
        ) {
            Text("¿Olvidaste tu contraseña?", fontWeight = FontWeight.SemiBold)
        }
        // El error y el botón se sacuden juntos cuando el acceso falla.
        Column(Modifier.sacudir(estado.error), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            estado.error?.let { AvisoError(it) }
            BotonPrincipal("Entrar", habilitado = estado.puedeEntrar, cargando = estado.cargando, alPulsar = alEntrar)
        }
        if (alContinuarConGoogle != null) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                HorizontalDivider(Modifier.weight(1f), color = Color.White.copy(alpha = 0.55f))
                Text("o", style = MaterialTheme.typography.labelMedium, color = Color.White)
                HorizontalDivider(Modifier.weight(1f), color = Color.White.copy(alpha = 0.55f))
            }
            BotonSecundario("Continuar con Google", alContinuarConGoogle)
        }
        TextButton(
            onClick = alJugarComoInvitado, modifier = Modifier.align(Alignment.CenterHorizontally),
            colors = ButtonDefaults.textButtonColors(contentColor = Color.White)
        ) {
            Text("Jugar como invitado", fontWeight = FontWeight.Bold)
        }
        EnlaceInferior("¿No tienes cuenta?", "Regístrate", alIrARegistro)
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 800, name = "01 · Login")
@Composable
private fun VistaLogin() = PuzzleTheme {
    ContenidoLogin(EstadoLogin(correo = "tu@correo.com"), {}, {}, {}, {}, {}, {}, null)
}

@Preview(showBackground = true, widthDp = 360, heightDp = 800, name = "01b · Login · Error")
@Composable
private fun VistaLoginError() = PuzzleTheme {
    ContenidoLogin(
        EstadoLogin(correo = "tu@correo.com", contrasena = "12345678", error = "Correo o contraseña incorrectos"),
        {}, {}, {}, {}, {}, {}, {}
    )
}

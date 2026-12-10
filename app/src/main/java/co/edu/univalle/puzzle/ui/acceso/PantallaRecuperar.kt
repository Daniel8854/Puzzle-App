package co.edu.univalle.puzzle.ui.acceso

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import co.edu.univalle.puzzle.ui.tema.Iconos
import co.edu.univalle.puzzle.ui.tema.PuzzleTheme
import co.edu.univalle.puzzle.ui.tema.TextoPrincipal
import co.edu.univalle.puzzle.ui.tema.TextoSecundario

private val VerdeExito = Color(0xFF1FA67A)

@Composable
fun PantallaRecuperar(vm: RecuperarViewModel, alVolver: () -> Unit) {
    val estado by vm.estado.collectAsStateWithLifecycle()
    ContenidoRecuperar(estado, vm::cambiarCorreo, vm::enviar, alVolver)
}

@Composable
fun ContenidoRecuperar(
    estado: EstadoRecuperar,
    alCambiarCorreo: (String) -> Unit,
    alEnviar: () -> Unit,
    alVolver: () -> Unit
) {
    PlantillaAcceso("¿Olvidaste tu contraseña?", "Te enviaremos un enlace para crear una nueva", compacta = true) {
        CampoAcceso("Correo electrónico", estado.correo, alCambiarCorreo, "jugador@correo.com",
            error = estado.error, teclado = KeyboardType.Email, icono = Iconos.Correo)

        BotonPrincipal(
            "Enviar enlace",
            habilitado = estado.correo.isNotBlank() && !estado.enviado,
            cargando = estado.cargando,
            alPulsar = alEnviar
        )

        if (estado.enviado) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.White)
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(28.dp).clip(CircleShape).background(VerdeExito)
                ) { Text("✓", color = Color.White, fontWeight = FontWeight.Bold) }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("¡Revisa tu correo!", fontWeight = FontWeight.SemiBold, color = TextoPrincipal)
                    Text(
                        "Enviamos el enlace a ${estado.correo.trim()}. Puede tardar unos minutos; mira también en spam.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextoSecundario
                    )
                }
            }
            TextButton(onClick = alEnviar, enabled = estado.puedeReenviar, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                val s = estado.segundosParaReenviar
                Text(
                    if (s > 0) "¿No te llegó? Reenviar en 0:${s.toString().padStart(2, '0')}" else "¿No te llegó? Reenviar",
                    color = Color.White
                )
            }
        }

        EnlaceInferior("¿Recordaste tu contraseña?", "Inicia sesión", alVolver)
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 800, name = "21 · Recuperar")
@Composable
private fun VistaRecuperar() = PuzzleTheme {
    ContenidoRecuperar(EstadoRecuperar(correo = "jugador@correo.com", enviado = true, segundosParaReenviar = 45), {}, {}, {})
}

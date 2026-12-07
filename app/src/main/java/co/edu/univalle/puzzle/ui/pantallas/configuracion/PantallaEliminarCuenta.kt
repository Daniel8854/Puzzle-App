package co.edu.univalle.puzzle.ui.pantallas.configuracion

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import co.edu.univalle.puzzle.datos.cuenta.RespuestaGoogle
import co.edu.univalle.puzzle.datos.cuenta.SelectorGoogle
import co.edu.univalle.puzzle.ui.acceso.CampoAcceso

/** Pantalla 30 · Eliminar cuenta (T-20, RF-07). */
@Composable
fun PantallaEliminarCuenta(
    alEliminada: () -> Unit,
    alVolver: () -> Unit,
    vm: CuentaViewModel = viewModel(factory = CuentaViewModel.fabrica(LocalContext.current))
) {
    val e by vm.estado.collectAsStateWithLifecycle()
    val context = LocalContext.current
    LaunchedEffect(e.salir) { if (e.salir) { vm.salidaHecha(); alEliminada() } }

    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .systemBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(Modifier.fillMaxWidth()) {
            Box(
                Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(Color.White)
                    .clickable(role = Role.Button, onClickLabel = "Volver", onClick = alVolver),
                contentAlignment = Alignment.Center
            ) { Text("←", fontWeight = FontWeight.Bold) }
        }
        Box(Modifier.size(72.dp).clip(CircleShape).background(MaterialTheme.colorScheme.errorContainer), contentAlignment = Alignment.Center) {
            Text("🔒", fontSize = 30.sp)
        }
        Text("Eliminar cuenta", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text(
            "Se borrarán tu perfil, código de amigo, amistades, solicitudes, ranking y datos de este teléfono. No disponible con un duelo activo.",
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (!e.usaGoogle) {
            CampoAcceso(
                etiqueta = "Confirma tu contraseña",
                valor = e.contrasena,
                alCambiar = vm::cambiarContrasena,
                placeholder = "••••••••",
                esContrasena = true
            )
        } else {
            Text("Te pediremos confirmar con tu cuenta de Google.", color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        }
        e.error?.let { Text(it, color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center) }
        Button(
            onClick = {
                vm.eliminar {
                    (SelectorGoogle.pedirToken(context) as? RespuestaGoogle.Token)?.idToken
                }
            },
            enabled = !e.eliminando,
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth().height(52.dp)
        ) {
            if (e.eliminando) CircularProgressIndicator(Modifier.size(22.dp), color = Color.White, strokeWidth = 2.dp)
            else Text("Eliminar mi cuenta")
        }
        TextButton(onClick = alVolver) { Text("Cancelar") }
    }
}

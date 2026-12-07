package co.edu.univalle.puzzle.ui.pantallas.configuracion

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import co.edu.univalle.puzzle.datos.local.Opcion

/**
 * Pantalla 22 · Configuración (T-61). [extraCuenta] y [pie] los usa T-20 para «Eliminar cuenta» y
 * «Cerrar sesión».
 */
@Composable
fun PantallaConfiguracion(
    alVolver: () -> Unit,
    alVerPrivacidad: () -> Unit,
    alVerComoSeJuega: () -> Unit,
    extraCuenta: @Composable ColumnScope.() -> Unit = {},
    pie: @Composable ColumnScope.() -> Unit = {},
    vm: ConfiguracionViewModel = viewModel(factory = ConfiguracionViewModel.fabrica(LocalContext.current))
) {
    val e by vm.estado.collectAsStateWithLifecycle()
    val p = e.preferencias
    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .systemBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(
                Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(Color.White)
                    .clickable(role = Role.Button, onClickLabel = "Volver", onClick = alVolver),
                contentAlignment = Alignment.Center
            ) { Text("←", fontWeight = FontWeight.Bold) }
            Text("Configuración", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }

        Seccion("JUEGO") {
            Interruptor("Sonidos", null, p.sonidos) { vm.cambiar(Opcion.SONIDOS, it) }
            Interruptor("Vibración al mover", null, p.vibracion) { vm.cambiar(Opcion.VIBRACION, it) }
            Interruptor("Resaltar piezas movibles", "Ayuda visual", p.flechasAyuda) { vm.cambiar(Opcion.FLECHAS_AYUDA, it) }
            Interruptor("Número en cada pieza", "Ayuda visual", p.numerosEnPiezas) { vm.cambiar(Opcion.NUMEROS_EN_PIEZAS, it) }
        }

        if (!e.esInvitado) {
            Seccion("NOTIFICACIONES") {
                Interruptor("Desafíos de amigos", null, p.notifDesafios) { vm.cambiar(Opcion.NOTIF_DESAFIOS, it) }
                Interruptor("Solicitudes de amistad", null, p.notifSolicitudes) { vm.cambiar(Opcion.NOTIF_SOLICITUDES, it) }
                Interruptor("Resultados de duelos", null, p.notifResultados) { vm.cambiar(Opcion.NOTIF_RESULTADOS, it) }
            }
        }

        Seccion("CUENTA") {
            Enlace("Aviso de privacidad", alVerPrivacidad)
            Enlace("Cómo se juega", alVerComoSeJuega)
            extraCuenta()
        }

        pie()
        Text(
            "Puzzle v1.0 · Hecho en Cali",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun Seccion(titulo: String, contenido: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(titulo, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Bold)
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color.White), content = contenido)
    }
}

@Composable
private fun Interruptor(titulo: String, ayuda: String?, activo: Boolean, alCambiar: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(role = Role.Switch) { alCambiar(!activo) }.padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(titulo)
            ayuda?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        Switch(checked = activo, onCheckedChange = alCambiar)
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.background)
}

/** Fila de la sección CUENTA que abre otra pantalla. */
@Composable
fun Enlace(titulo: String, alTocar: () -> Unit, color: Color = Color.Unspecified) {
    Row(
        Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = alTocar).padding(horizontal = 16.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(titulo, color = color, modifier = Modifier.weight(1f))
        Text("›", color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.background)
}

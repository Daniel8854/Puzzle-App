package co.edu.univalle.puzzle.ui.pantallas.fotos

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import co.edu.univalle.puzzle.motor.Dificultad
import co.edu.univalle.puzzle.ui.acceso.BotonPrincipal
import co.edu.univalle.puzzle.ui.acceso.BotonSecundario
import co.edu.univalle.puzzle.ui.acceso.CampoAcceso
import co.edu.univalle.puzzle.ui.pantallas.modos.Jugada
import co.edu.univalle.puzzle.ui.pantallas.modos.ModoJuego

/** Pantalla 10b · Crear puzzle desde foto (T-48). */
@Composable
fun PantallaNuevoPuzzle(
    fotoId: Long,
    alJugar: (Jugada) -> Unit,
    alGuardado: () -> Unit,
    alRecortar: () -> Unit,
    alVolver: () -> Unit,
    vm: NuevoPuzzleViewModel = viewModel(factory = NuevoPuzzleViewModel.fabrica(fotoId, LocalContext.current))
) {
    val e by vm.estado.collectAsStateWithLifecycle()
    LaunchedEffect(e.jugada, e.guardado) {
        e.jugada?.let { vm.navegacionHecha(); alJugar(it) }
        if (e.guardado) { vm.navegacionHecha(); alGuardado() }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .systemBarsPadding()
    ) {
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) contenido@{
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                co.edu.univalle.puzzle.ui.tema.BotonAtras(alVolver)
                Column {
                    Text("Nuevo puzzle", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text("Desde tu foto", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            if (e.cargando) {
                Box(Modifier.fillMaxWidth().padding(40.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                return@contenido
            }
            e.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            if (e.foto == null) return@contenido

            val n = e.dificultad.tamano
            // Vista previa con los cortes de la dificultad elegida.
            Box(Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(20.dp)).background(MaterialTheme.colorScheme.surfaceVariant)) {
                e.imagen?.let { Image(it, "Tu foto", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()) }
                Canvas(Modifier.fillMaxSize()) {
                    for (i in 1 until n) {
                        val x = size.width * i / n
                        val y = size.height * i / n
                        drawLine(Color.White, Offset(x, 0f), Offset(x, size.height), strokeWidth = 2.dp.toPx())
                        drawLine(Color.White, Offset(0f, y), Offset(size.width, y), strokeWidth = 2.dp.toPx())
                    }
                }
                Text(
                    "⤢ Recortar",
                    color = Color.White,
                    modifier = Modifier.align(Alignment.TopEnd).padding(10.dp).clip(RoundedCornerShape(50))
                        .background(Color.Black.copy(alpha = 0.55f)).clickable(role = Role.Button, onClick = alRecortar)
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                )
                Text(
                    "${n * n - 1} + 1 vacía",
                    color = Color.White,
                    modifier = Modifier.align(Alignment.BottomStart).padding(10.dp).clip(RoundedCornerShape(50))
                        .background(Color.Black.copy(alpha = 0.55f)).padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }

            CampoAcceso(
                etiqueta = "Nombre del puzzle",
                valor = e.nombre,
                alCambiar = vm::cambiarNombre,
                placeholder = "Ej.: Mi perro Max",
                ayuda = "${e.nombre.trim().length}/${NombrePuzzle.MAXIMO}",
                error = e.errorNombre
            )

            Text("Dificultad", fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Dificultad.entries.forEach { d ->
                    FilterChip(selected = d == e.dificultad, onClick = { vm.elegirDificultad(d) }, label = { Text("${d.tamano}×${d.tamano} ${d.nombre}") })
                }
            }
            Text("Modo", fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ModoJuego.entries.forEach { m ->
                    FilterChip(selected = m == e.modo, onClick = { vm.elegirModo(m) }, label = { Text(m.nombre) })
                }
            }
            Text(
                "Los puzzles con tus fotos no suman al ranking ni al récord.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            BotonSecundario("Guardar en Mis fotos", vm::guardar)
            TextButton(onClick = alVolver, modifier = Modifier.align(Alignment.CenterHorizontally)) { Text("Cancelar") }
        }
        // «Jugar ahora» queda fijo abajo: se ve sin desplazar la pantalla.
        if (!e.cargando && e.foto != null) {
            Box(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp)) {
                BotonPrincipal("Jugar ahora", habilitado = true, cargando = e.guardando, alPulsar = vm::jugarAhora)
            }
        }
    }
}

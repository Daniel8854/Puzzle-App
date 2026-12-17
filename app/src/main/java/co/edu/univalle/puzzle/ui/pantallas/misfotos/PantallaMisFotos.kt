package co.edu.univalle.puzzle.ui.pantallas.misfotos

import co.edu.univalle.puzzle.ui.tema.PestanasVivas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.material3.Icon
import co.edu.univalle.puzzle.ui.tema.CabeceraDegradada
import co.edu.univalle.puzzle.ui.tema.EstadoVacio
import co.edu.univalle.puzzle.ui.tema.Iconos
import co.edu.univalle.puzzle.ui.tema.InsigniaIcono
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import co.edu.univalle.puzzle.ui.tema.DialogoPuzzly
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import co.edu.univalle.puzzle.ui.acceso.BotonPrincipal
import co.edu.univalle.puzzle.ui.juego.formatoReloj
import co.edu.univalle.puzzle.ui.navegacion.Rutas
import co.edu.univalle.puzzle.ui.pantallas.BarraInferior
import co.edu.univalle.puzzle.ui.pantallas.modos.Jugada

private val Verde = Color(0xFF3CC29A)
private val Naranja = Color(0xFFF2A93B)

/** Pantalla 10 · Mis fotos (T-49): pestañas, cuadrícula de puzzles y estado vacío (25). */
@Composable
fun PantallaMisFotos(
    alAgregarFoto: () -> Unit,
    alVolver: () -> Unit,
    alJugar: (Jugada) -> Unit = {},
    alNavegar: (String) -> Unit = {},
    vm: MisFotosViewModel = viewModel(factory = MisFotosViewModel.fabrica(LocalContext.current))
) {
    val e by vm.estado.collectAsStateWithLifecycle()
    LaunchedEffect(e.jugada) { e.jugada?.let { vm.navegacionHecha(); alJugar(it) } }

    Scaffold(
        bottomBar = { BarraInferior(Rutas.MIS_FOTOS, alNavegar) },
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0),
        floatingActionButton = {
            if (e.total > 0) {
                FloatingActionButton(onClick = alAgregarFoto, containerColor = MaterialTheme.colorScheme.primary) {
                    Icon(Iconos.Mas, contentDescription = "Agregar foto", tint = MaterialTheme.colorScheme.onPrimary)
                }
            }
        }
    ) { relleno ->
        Column(Modifier.fillMaxSize().padding(relleno)) {
            CabeceraDegradada {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    InsigniaIcono(Iconos.Fotos, Color.White.copy(alpha = 0.2f), tamano = 48.dp)
                    Column {
                        Text("Mis fotos", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = Color.White)
                        Text("Se guardan solo en este teléfono", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.88f))
                    }
                }
            }
          Column(
            Modifier.weight(1f).fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
          ) {
            when {
                e.cargando -> Box(Modifier.fillMaxWidth().padding(40.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                e.total == 0 -> GaleriaVacia(alAgregarFoto)
                else -> {
                    // El botón «+» ya agrega fotos: no hace falta repetirlo en una tarjeta.
                    PestanasVivas(Pestana.entries.map { it.titulo }, e.pestana.ordinal, { vm.elegirPestana(Pestana.entries[it]) })
                    Text("${e.puzzles.size} ${if (e.puzzles.size == 1) "foto" else "fotos"}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (e.puzzles.isEmpty()) {
                        PestanaVacia(e.pestana) { vm.elegirPestana(Pestana.MIS_FOTOS) }
                    } else {
                        LazyVerticalGrid(
                            modifier = Modifier.weight(1f),
                            columns = GridCells.Fixed(3),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(bottom = 80.dp)
                        ) {
                            items(e.puzzles, key = { it.id }) { p ->
                                Tarjeta(p, e.miniaturas[p.id], alTocar = { vm.jugar(p) }, alMantener = { vm.abrirMenu(p) })
                            }
                        }
                    }
                }
            }
          }
        }
    }

    e.elegido?.let { p ->
        DialogoPuzzly(
            titulo = p.foto.nombre,
            mensaje = "${p.foto.cuadricula}×${p.foto.cuadricula} · ${if (p.foto.modo == "contrarreloj") "Contrarreloj" else "Clásico"}",
            icono = Iconos.Estrella,
            textoConfirmar = if (p.foto.favorito) "Quitar de favoritos" else "★ Favorito",
            alConfirmar = vm::cambiarFavorito,
            textoCancelar = "Borrar foto", alCancelar = vm::borrar, peligroCancelar = true,
            alCerrar = vm::cerrarMenu
        )
    }
}

@Composable
private fun ElegirFoto(alTocar: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surface)
            .clickable(role = Role.Button, onClick = alTocar).padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        InsigniaIcono(Iconos.Fotos, MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.primary, tamano = 48.dp)
        Column(Modifier.weight(1f)) {
            Text("Elegir foto", fontWeight = FontWeight.Bold)
            Text("Desde tu teléfono", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(Iconos.Siguiente, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Tarjeta: «✓ 01:42» si se completó, «Nuevo» si nunca se jugó y el tamaño si se jugó sin completar. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Tarjeta(p: PuzzleFoto, miniatura: ImageBitmap?, alTocar: () -> Unit, alMantener: () -> Unit) {
    Box(
        Modifier.aspectRatio(1f).clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.surfaceVariant)
            .combinedClickable(onClickLabel = "Jugar ${p.foto.nombre}", onLongClickLabel = "Opciones", onClick = alTocar, onLongClick = alMantener)
    ) {
        miniatura?.let { Image(it, p.foto.nombre, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()) }
        val (texto, color) = when {
            p.completada -> "✓ ${p.mejorMs?.let { formatoReloj(it / 1000) } ?: ""}".trim() to Verde
            !p.jugada -> "Nuevo" to Naranja
            else -> "${p.foto.cuadricula}×${p.foto.cuadricula}" to Color.Black.copy(alpha = 0.6f)
        }
        Text(
            texto, color = Color.White, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold,
            modifier = Modifier.align(Alignment.BottomStart).padding(6.dp).clip(RoundedCornerShape(50)).background(color).padding(horizontal = 8.dp, vertical = 3.dp)
        )
        if (p.foto.favorito) {
            Icon(Iconos.Estrella, "Favorito", tint = Naranja, modifier = Modifier.align(Alignment.TopEnd).padding(6.dp).size(20.dp))
        }
    }
}

/** 25 · Mis fotos vacía: centrada en el espacio que queda, sin huecos en blanco. */
@Composable
private fun GaleriaVacia(alAgregarFoto: () -> Unit) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        EstadoVacio(
            Iconos.Fotos,
            "Aún no tienes fotos",
            "Elige una foto de tu mascota, tu familia o tu lugar favorito y conviértela en un puzzle."
        ) { BotonPrincipal("Elegir foto", habilitado = true, alPulsar = alAgregarFoto) }
    }
}

/** Pestaña sin elementos: estado vacío con una acción sugerida (RF-37). */
@Composable
private fun PestanaVacia(pestana: Pestana, alVerTodas: () -> Unit) {
    val texto = when (pestana) {
        Pestana.COMPLETADOS -> "Aún no completas ningún puzzle con tus fotos."
        Pestana.FAVORITOS -> "Mantén presionado un puzzle para marcarlo como favorito."
        Pestana.MIS_FOTOS -> "No hay fotos."
    }
    Column(Modifier.fillMaxWidth().padding(top = 30.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(texto, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
        TextButton(onClick = alVerTodas) { Text("Ver Mis fotos") }
    }
}

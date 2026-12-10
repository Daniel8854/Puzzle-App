package co.edu.univalle.puzzle.ui.pantallas.ranking

import co.edu.univalle.puzzle.ui.tema.EmojiSobrio
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.wrapContentHeight
import co.edu.univalle.puzzle.ui.tema.CabeceraDegradada
import co.edu.univalle.puzzle.ui.tema.EstadoVacio
import co.edu.univalle.puzzle.ui.tema.Iconos
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.sp
import co.edu.univalle.puzzle.ui.tema.Aparece
import co.edu.univalle.puzzle.ui.tema.PestanasVivas
import co.edu.univalle.puzzle.ui.tema.Rosa
import co.edu.univalle.puzzle.ui.tema.animacionesActivas
import co.edu.univalle.puzzle.ui.tema.contarHasta
import kotlinx.coroutines.delay
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import co.edu.univalle.puzzle.dominio.amigos.JugadorEncontrado
import co.edu.univalle.puzzle.dominio.ranking.FilaVista
import co.edu.univalle.puzzle.dominio.ranking.PestanaRanking
import co.edu.univalle.puzzle.dominio.ranking.TablaRanking
import co.edu.univalle.puzzle.dominio.ranking.Temporada
import co.edu.univalle.puzzle.ui.navegacion.Rutas
import co.edu.univalle.puzzle.ui.pantallas.BarraInferior
import co.edu.univalle.puzzle.ui.pantallas.duelo.AvatarDuelo

@Composable
fun PantallaRanking(alNavegar: (String) -> Unit) {
    val vm: RankingViewModel = viewModel(key = "ranking", factory = RankingViewModel.fabrica())
    val e by vm.estado.collectAsStateWithLifecycle()
    ContenidoRanking(e, vm::elegirPestana, vm::cambiarTemporada, vm::reintentar, alNavegar)
}

@Composable
fun ContenidoRanking(
    e: EstadoRanking,
    alElegir: (PestanaRanking) -> Unit,
    alCambiarTemporada: () -> Unit,
    alReintentar: () -> Unit,
    alNavegar: (String) -> Unit
) {
    Scaffold(
        bottomBar = { BarraInferior(Rutas.RANKING, alNavegar) },
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0)
    ) { relleno ->
      Column(Modifier.fillMaxSize().padding(relleno)) {
        CabeceraDegradada {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    Modifier.size(48.dp).clip(RoundedCornerShape(16.dp)).background(Color.White.copy(alpha = 0.22f)),
                    contentAlignment = Alignment.Center
                ) { EmojiSobrio("🏆", 26.sp) }
                Column {
                    Text("Ranking", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = Color.White)
                    Text(
                        if (e.esActual) Temporada.textoCierre(System.currentTimeMillis()) else "Posiciones finales archivadas",
                        style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.88f)
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            val nombre = Temporada.nombre(e.temporada)
            Text(
                (if (e.esActual) "Temporada de $nombre" else "Temporada anterior · $nombre") + " ▾",
                Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.2f))
                    .clickable(onClickLabel = "Cambiar de temporada", role = Role.Button, onClick = alCambiarTemporada)
                    .heightIn(min = 44.dp)
                    .wrapContentHeight(Alignment.CenterVertically)
                    .padding(horizontal = 16.dp),
                color = Color.White, fontWeight = FontWeight.SemiBold
            )
        }
        LazyColumn(
            Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                PestanasVivas(PestanaRanking.entries.map { it.titulo }, e.pestana.ordinal, { alElegir(PestanaRanking.entries[it]) })
            }
            when {
                e.cargando -> item {
                    Box(Modifier.fillMaxWidth().padding(40.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                }
                e.error != null -> item {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                        Text(e.error, textAlign = TextAlign.Center)
                        TextButton(onClick = alReintentar) { Text("Reintentar") }
                    }
                }
                e.filas.isEmpty() -> item {
                    EstadoVacio(
                        Iconos.Ranking,
                        "Aún no hay posiciones",
                        when (e.pestana) {
                            PestanaRanking.AMIGOS -> "Tú y tus amigos aún no suman en esta temporada."
                            PestanaRanking.DUELOS -> "Nadie ha ganado trofeos en esta temporada. ¡Gana un duelo y estrena el podio!"
                            else -> "Nadie suma todavía en esta temporada."
                        }
                    )
                }
                else -> {
                    item { Podio(e.podio, e.pestana.unidad) }
                    itemsIndexed(e.resto, key = { _, f -> f.uid }) { i, f -> FilaPosicion(f, e.pestana.unidad, orden = i) }
                }
            }
        }
        if (!e.cargando && e.error == null) {
            Box(Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                val propia = e.propia
                if (propia != null) {
                    FilaPosicion(propia.copy(nombre = "Tú · ${propia.nombre}"), e.pestana.unidad, e.textoPropio, resaltada = true)
                } else {
                    Text(
                        e.textoPropio,
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)).padding(14.dp),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
      }
    }
}

private val Oro = Color(0xFFFFC53D)
private val Plata = Color(0xFFB8C0CC)
private val Bronce = Color(0xFFD9895B)

private fun medalla(puesto: Int): Color = when (puesto) { 1 -> Oro; 2 -> Plata; else -> Bronce }

/** Aro del color de la medalla alrededor del avatar. */
@Composable
private fun AvatarConAro(f: FilaVista, tamano: Dp) {
    val aro = if (f.puesto <= 3) medalla(f.puesto) else MaterialTheme.colorScheme.outline
    Box(Modifier.size(tamano + 8.dp).clip(CircleShape).background(aro), contentAlignment = Alignment.Center) {
        Box(Modifier.size(tamano + 3.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surface), contentAlignment = Alignment.Center) {
            AvatarDuelo(JugadorEncontrado(f.uid, f.nombre, f.avatar, f.foto), tamano)
        }
    }
}

/** Podio: las barras crecen una tras otra (3.º, 2.º y 1.º), el primero lleva corona y los puntos suben contando. */
@Composable
private fun Podio(podio: List<FilaVista>, unidad: String) {
    val orden = listOfNotNull(podio.getOrNull(1), podio.getOrNull(0), podio.getOrNull(2))
    Row(
        Modifier.fillMaxWidth().padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        orden.forEach { f ->
            val altura: Dp = when (f.puesto) { 1 -> 110.dp; 2 -> 82.dp; else -> 62.dp }
            val activa = animacionesActivas()
            val crecer = remember(f.uid) { Animatable(if (activa) 0f else 1f) }
            LaunchedEffect(f.uid) {
                if (activa) {
                    delay(when (f.puesto) { 3 -> 0L; 2 -> 250L; else -> 500L })
                    crecer.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessVeryLow))
                }
            }
            val total = contarHasta(f.total)
            Column(
                Modifier.weight(1f).semantics(mergeDescendants = true) {
                    contentDescription = "Puesto ${f.puesto}, ${f.nombre}, ${TablaRanking.miles(f.total)} $unidad"
                },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (f.puesto == 1) EmojiSobrio("👑", 24.sp) else Spacer(Modifier.height(30.dp))
                Box(Modifier.graphicsLayer { alpha = crecer.value.coerceIn(0f, 1f) }) { AvatarConAro(f, if (f.puesto == 1) 56.dp else 46.dp) }
                Text(f.nombre, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("${TablaRanking.miles(total)} $unidad", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Box(
                    Modifier.fillMaxWidth().height(altura * crecer.value.coerceAtLeast(0.01f))
                        .clip(RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp))
                        .background(Brush.verticalGradient(listOf(medalla(f.puesto), medalla(f.puesto).copy(alpha = 0.55f)))),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Text(
                        "${f.puesto}", Modifier.padding(top = 6.dp), color = Color.White, fontWeight = FontWeight.Black,
                        style = MaterialTheme.typography.headlineMedium
                    )
                }
            }
        }
    }
}

@Composable
fun FilaPosicion(f: FilaVista, unidad: String, detalle: String? = null, resaltada: Boolean = false, orden: Int = 0) {
    val forma = RoundedCornerShape(18.dp)
    val total = contarHasta(f.total)
    val fondo = if (resaltada) {
        Brush.horizontalGradient(listOf(MaterialTheme.colorScheme.primary.copy(alpha = 0.22f), Rosa.copy(alpha = 0.16f)))
    } else {
        Brush.horizontalGradient(listOf(MaterialTheme.colorScheme.surface, MaterialTheme.colorScheme.surface))
    }
    Aparece(minOf(orden, 10) * 50, Modifier.fillMaxWidth(), desplazamiento = 16.dp) {
        Row(
            Modifier.fillMaxWidth().clip(forma)
                .background(fondo)
                .border(if (resaltada) 2.dp else 1.dp, if (resaltada) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline, forma)
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .semantics(mergeDescendants = true) {},
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                "${f.puesto}",
                Modifier.size(32.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant).wrapContentHeight(Alignment.CenterVertically),
                fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center
            )
            AvatarConAro(f, 38.dp)
            Column(Modifier.weight(1f)) {
                Text(f.nombre, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                detalle?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
            Text(TablaRanking.miles(total), fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
        }
    }
}

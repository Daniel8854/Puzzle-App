package co.edu.univalle.puzzle.ui.pantallas.ranking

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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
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
import co.edu.univalle.puzzle.ui.pantallas.duelo.NaranjaDuelo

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
        containerColor = MaterialTheme.colorScheme.background
    ) { relleno ->
      Column(Modifier.fillMaxSize().padding(relleno)) {
        LazyColumn(
            Modifier.weight(1f).fillMaxWidth().statusBarsPadding(),
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Text("Ranking", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                val nombre = Temporada.nombre(e.temporada)
                Text(
                    (if (e.esActual) "Temporada de $nombre" else "Temporada anterior · $nombre") + " ▾",
                    Modifier.clickable(onClickLabel = "Cambiar de temporada", role = Role.Button, onClick = alCambiarTemporada)
                        .padding(vertical = 4.dp),
                    color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold
                )
                Text(
                    if (e.esActual) Temporada.textoCierre(System.currentTimeMillis()) else "Posiciones finales archivadas",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PestanaRanking.entries.forEach { p ->
                        FilterChip(selected = p == e.pestana, onClick = { alElegir(p) }, label = { Text(p.titulo) })
                    }
                }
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
                    Text(
                        when (e.pestana) {
                            PestanaRanking.AMIGOS -> "Tú y tus amigos aún no suman en esta temporada."
                            PestanaRanking.DUELOS -> "Nadie ha ganado trofeos en esta temporada. ¡Gana un duelo y estrena el podio!"
                            else -> "Nadie suma todavía en esta temporada."
                        },
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                else -> {
                    item { Podio(e.podio, e.pestana.unidad) }
                    items(e.resto, key = { it.uid }) { FilaPosicion(it, e.pestana.unidad) }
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

@Composable
private fun Podio(podio: List<FilaVista>, unidad: String) {
    val orden = listOfNotNull(podio.getOrNull(1), podio.getOrNull(0), podio.getOrNull(2))
    Row(
        Modifier.fillMaxWidth().padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        orden.forEach { f ->
            val altura: Dp = when (f.puesto) { 1 -> 96.dp; 2 -> 72.dp; else -> 56.dp }
            Column(
                Modifier.weight(1f).semantics(mergeDescendants = true) {
                    contentDescription = "Puesto ${f.puesto}, ${f.nombre}, ${TablaRanking.miles(f.total)} $unidad"
                },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (f.puesto == 1) Text("👑") else Spacer(Modifier.height(24.dp))
                AvatarDuelo(JugadorEncontrado(f.uid, f.nombre, f.avatar), if (f.puesto == 1) 56.dp else 48.dp)
                Text(f.nombre, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("${TablaRanking.miles(f.total)} $unidad", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Box(
                    Modifier.fillMaxWidth().height(altura).clip(RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp))
                        .background(if (f.puesto == 1) NaranjaDuelo else MaterialTheme.colorScheme.primary.copy(alpha = if (f.puesto == 2) 0.75f else 0.5f)),
                    contentAlignment = Alignment.Center
                ) { Text("${f.puesto}", color = Color.White, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleLarge) }
            }
        }
    }
}

@Composable
fun FilaPosicion(f: FilaVista, unidad: String, detalle: String? = null, resaltada: Boolean = false) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
            .background(if (resaltada) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f) else Color.White)
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("${f.puesto}", Modifier.width(32.dp), fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        AvatarDuelo(JugadorEncontrado(f.uid, f.nombre, f.avatar), 36.dp)
        Column(Modifier.weight(1f)) {
            Text(f.nombre, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            detalle?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        Text(TablaRanking.miles(f.total), fontWeight = FontWeight.Bold)
    }
}

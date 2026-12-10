package co.edu.univalle.puzzle.ui.pantallas.duelo

import androidx.compose.ui.unit.sp
import co.edu.univalle.puzzle.ui.tema.EmojiSobrio
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import co.edu.univalle.puzzle.dominio.duelo.Desafios
import co.edu.univalle.puzzle.ui.acceso.BotonPrincipal
import co.edu.univalle.puzzle.ui.acceso.EncabezadoCompacto

/**
 * Rival al azar (T-44, RF-32). El Figma no tiene una pantalla propia: usa los mismos componentes
 * de Duelo VS (chips de dificultad, tarjetas y botones) que «Crear desafío» (07).
 */
@Composable
fun PantallaBuscarRival(alEmparejado: (dueloId: String) -> Unit, alVolver: () -> Unit) {
    val context = LocalContext.current
    val vm: BuscarRivalViewModel = viewModel(key = "buscar_rival", factory = BuscarRivalViewModel.fabrica(context))
    val e by vm.estado.collectAsStateWithLifecycle()
    LaunchedEffect(e.dueloId) {
        e.dueloId?.let {
            vm.salaAbierta()
            alEmparejado(it)
        }
    }
    Column(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).systemBarsPadding().padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        EncabezadoCompacto("Rival al azar", "Duelo en vivo con otro jugador", "🎲")
        Text("Dificultad", fontWeight = FontWeight.Bold)
        ChipsDificultad(e.dificultad) { if (e.fase != FaseBusqueda.BUSCANDO) vm.elegirDificultad(it) }
        Text(
            "Límite ${Desafios.limite(e.dificultad)} · Los dos juegan la misma imagen y el mismo tablero.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        TarjetaDuelo {
            Column(
                Modifier.fillMaxWidth().semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                when (e.fase) {
                    FaseBusqueda.BUSCANDO -> {
                        Box(Modifier.size(64.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(Modifier.size(64.dp), color = VerdeDuelo)
                            Text("${e.restanteS}", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleLarge)
                        }
                        Text("Buscando rival…", fontWeight = FontWeight.Bold)
                        Text(
                            "Te emparejamos con otro jugador que busque ${Desafios.etiqueta(e.dificultad)}.",
                            textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    FaseBusqueda.SIN_RIVAL -> {
                        Text("No encontramos rival", fontWeight = FontWeight.Bold, color = naranjaTexto())
                        Text(
                            "Nadie buscaba ${Desafios.etiqueta(e.dificultad)} en 30 s. Intenta de nuevo o reta a un amigo.",
                            textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    FaseBusqueda.EMPAREJADO -> Text("¡Rival encontrado!", fontWeight = FontWeight.Bold, color = verdeTexto())
                    FaseBusqueda.ELIGIENDO -> {
                        EmojiSobrio("🎲", 28.sp)
                        Text(
                            "Elige la dificultad y pulsa «Buscar rival». La búsqueda dura hasta 30 s.",
                            textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
        e.error?.let { Text(it, color = rojoTexto()) }
        if (e.fase == FaseBusqueda.BUSCANDO) {
            OutlinedButton(
                onClick = vm::cancelar,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) { Text("Cancelar búsqueda", fontWeight = FontWeight.SemiBold) }
        } else {
            BotonPrincipal(
                if (e.fase == FaseBusqueda.SIN_RIVAL) "Buscar de nuevo" else "Buscar rival",
                habilitado = e.fase != FaseBusqueda.EMPAREJADO,
                alPulsar = vm::buscar
            )
        }
    }
}

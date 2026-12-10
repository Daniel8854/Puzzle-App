package co.edu.univalle.puzzle.ui.pantallas.amigos

import co.edu.univalle.puzzle.ui.tema.EmojiSobrio
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import co.edu.univalle.puzzle.dominio.amigos.CodigoAmigo
import co.edu.univalle.puzzle.ui.acceso.EncabezadoCompacto
import co.edu.univalle.puzzle.ui.acceso.PiezaFlotante
import co.edu.univalle.puzzle.ui.acceso.PiezasFlotantes
import co.edu.univalle.puzzle.ui.tema.AmarilloPista
import co.edu.univalle.puzzle.ui.tema.Aparece
import co.edu.univalle.puzzle.ui.tema.Morado
import co.edu.univalle.puzzle.ui.tema.MoradoOscuro
import co.edu.univalle.puzzle.ui.tema.MoradoVivo
import co.edu.univalle.puzzle.ui.tema.Rosa
import co.edu.univalle.puzzle.ui.tema.TurquesaVivo
import co.edu.univalle.puzzle.ui.tema.latido
import co.edu.univalle.puzzle.ui.tema.rebote
import co.edu.univalle.puzzle.ui.tema.toqueVivo
import kotlinx.coroutines.delay

private val RojoSolicitud = Color(0xFFE0384C)
private val VerdeSolicitud = Color(0xFF1A9E7A)

/**
 * Pantalla 18 · Agregar amigo. T-51: código propio con Copiar (RF-39).
 * T-52: buscar por código exacto y enviar la solicitud (RF-40).
 * T-53: solicitudes recibidas con Aceptar y Rechazar (RF-41).
 * La pantalla solo dibuja; los datos y las acciones están en los ViewModels.
 */
@Composable
fun PantallaAgregarAmigo(
    alVerAmigos: () -> Unit,
    vm: AgregarAmigoViewModel = viewModel(factory = AgregarAmigoViewModel.fabrica()),
    solicitudesVm: MisAmigosViewModel = viewModel(factory = MisAmigosViewModel.fabrica()),
) {
    val context = LocalContext.current
    val estado by vm.estado.collectAsStateWithLifecycle()
    val codigo = estado.codigo

    LaunchedEffect(estado.mensaje) {
        estado.mensaje?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            vm.mensajeMostrado()
        }
    }
    val solicitudes by solicitudesVm.estado.collectAsStateWithLifecycle()
    LaunchedEffect(solicitudes.mensaje) {
        solicitudes.mensaje?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            solicitudesVm.mensajeMostrado()
        }
    }

    Column(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).systemBarsPadding()
            .verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        EncabezadoCompacto("Agregar amigo", "Comparte tu código y reta a tus amigos", "🤝")

        TarjetaCodigo(
            codigo,
            alCopiar = {
                context.getSystemService(ClipboardManager::class.java)
                    .setPrimaryClip(ClipData.newPlainText("Código de amigo", codigo))
            },
            alCompartir = {
                val envio = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, "Juega conmigo en Puzzly 🧩 Mi código de amigo es $codigo")
                }
                context.startActivity(Intent.createChooser(envio, "Compartir mi código"))
            },
            alVerAmigos = alVerAmigos
        )

        // Buscar por código exacto (T-52)
        Aparece(200, Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                TituloSeccion("Busca a un amigo")
                OutlinedTextField(
                    value = estado.texto,
                    onValueChange = vm::cambiarTexto,
                    placeholder = { Text("Su código, ej. LM4K7XQ2") },
                    leadingIcon = { EmojiSobrio("🔍", 18.sp) },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters, imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { vm.buscar() }),
                    trailingIcon = {
                        if (estado.buscando) CircularProgressIndicator(Modifier.padding(12.dp).size(24.dp), strokeWidth = 2.dp)
                        else TextButton(onClick = vm::buscar) { Text("Buscar", fontWeight = FontWeight.Bold) }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
        estado.resultados?.let { resultados ->
            TituloSeccion("Resultado")
            if (resultados.isEmpty()) {
                Text("No hay ningún jugador con ese código", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            val buscado = CodigoAmigo.normalizar(estado.texto)
            resultados.forEachIndexed { i, jugador ->
                FilaJugador(jugador, if (CodigoAmigo.esValido(buscado)) "Código $buscado" else "Jugador", orden = i) {
                    BotonFila("+ Agregar", Morado) { vm.enviarSolicitud(jugador) }
                }
            }
        }

        // Solicitudes recibidas (T-53)
        if (solicitudes.solicitudes.isNotEmpty()) {
            TituloSeccion("Solicitudes recibidas", solicitudes.solicitudes.size)
            solicitudes.solicitudes.forEachIndexed { i, s ->
                FilaJugador(s.de, "Quiere ser tu amigo", orden = i) {
                    BotonFila("✕", RojoSolicitud, contorno = true) { solicitudesVm.rechazar(s) }
                    BotonFila("Aceptar", VerdeSolicitud) { solicitudesVm.aceptar(s) }
                }
            }
        }
    }
}

/**
 * «TU CÓDIGO»: cada letra en su ficha, que entra con rebote una tras otra. Mientras se genera, las
 * fichas vacías laten. Copiar confirma con «¡Copiado!»; Compartir abre el selector del teléfono.
 */
@Composable
private fun TarjetaCodigo(codigo: String?, alCopiar: () -> Unit, alCompartir: () -> Unit, alVerAmigos: () -> Unit) {
    val context = LocalContext.current
    var copiado by remember { mutableStateOf(false) }
    LaunchedEffect(copiado) {
        if (copiado) {
            delay(1600)
            copiado = false
        }
    }
    Box(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp))
            .background(Brush.linearGradient(listOf(MoradoOscuro, Morado, Rosa)))
    ) {
        PiezasFlotantes(Modifier.matchParentSize(), piezas = PiezasCodigo, opacidad = 0.12f)
        Column(Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text("TU CÓDIGO", color = Color(0xFFFFD27A), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.ExtraBold, letterSpacing = 3.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                val letras = codigo?.toList() ?: List(8) { ' ' }
                letras.forEachIndexed { i, c ->
                    Box(
                        Modifier.width(34.dp).height(46.dp)
                            .then(if (codigo == null) Modifier.latido(1.08f) else Modifier.rebote(i * 70, clave = codigo))
                            .clip(RoundedCornerShape(10.dp)).background(Color.White),
                        contentAlignment = Alignment.Center
                    ) { Text(if (c == ' ') "·" else "$c", color = Morado, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold) }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                BotonBlanco(if (copiado) "¡Copiado! ✓" else "Copiar", Modifier.weight(1f), codigo != null) {
                    alCopiar()
                    copiado = true
                    Toast.makeText(context, "Código copiado", Toast.LENGTH_SHORT).show()
                }
                BotonBlanco("Compartir", Modifier.weight(1f), codigo != null, alPulsar = alCompartir)
            }
            Text(
                "Ver mis amigos",
                Modifier.toqueVivo(alVerAmigos).padding(8.dp),
                color = Color.White, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center
            )
        }
    }
}

private val PiezasCodigo = listOf(
    PiezaFlotante(0.06f, 0.15f, 22.dp, AmarilloPista, 15f, 0.0f),
    PiezaFlotante(0.94f, 0.12f, 28.dp, TurquesaVivo, -12f, 0.3f),
    PiezaFlotante(0.95f, 0.85f, 24.dp, AmarilloPista, 20f, 0.6f),
    PiezaFlotante(0.05f, 0.88f, 30.dp, MoradoVivo, -18f, 0.8f)
)

@Composable
private fun BotonBlanco(texto: String, modifier: Modifier, habilitado: Boolean, alPulsar: () -> Unit) {
    Text(
        texto,
        color = Morado,
        fontWeight = FontWeight.ExtraBold,
        textAlign = TextAlign.Center,
        modifier = modifier
            .toqueVivo(alPulsar, habilitado = habilitado)
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = if (habilitado) 1f else 0.6f))
            .border(1.dp, Color.White, RoundedCornerShape(14.dp))
            .padding(vertical = 12.dp)
    )
}

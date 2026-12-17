package co.edu.univalle.puzzle.ui.pantallas

import co.edu.univalle.puzzle.ui.tema.EmojiSobrio
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import co.edu.univalle.puzzle.ui.tema.*
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.ui.graphics.luminance
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.activity.compose.ReportDrawn
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import co.edu.univalle.puzzle.ui.pantallas.perfil.AvatarPerfil
import androidx.lifecycle.viewmodel.compose.viewModel
import co.edu.univalle.puzzle.dominio.progreso.Racha
import co.edu.univalle.puzzle.motor.Dificultad
import co.edu.univalle.puzzle.ui.juego.formatoPuntos
import co.edu.univalle.puzzle.ui.juego.formatoReloj
import co.edu.univalle.puzzle.ui.pantallas.modos.Jugada
import co.edu.univalle.puzzle.ui.navegacion.Rutas
import co.edu.univalle.puzzle.ui.pantallas.modos.ModoJuego
import co.edu.univalle.puzzle.ui.tema.PuzzleTheme


/**
 * Pantalla 03 · Inicio (T-30). Clásico y Contrarreloj empiezan de una vez con la dificultad elegida
 * y una imagen automática (el ícono de foto de cada tarjeta deja elegir la imagen a mano). Arriba están el reto semanal y «Retar a un amigo», que abre Mis amigos para elegir a quién.
 * Todo lo que se ve se puede tocar: el saludo abre el Perfil, la racha y el progreso también,
 * y «Ranking» lleva a la tabla. Mis fotos y Configuración ya están en la barra inferior y en el Perfil.
 */
@Composable
fun PantallaInicio(
    alNavegar: (String) -> Unit,
    alJugar: (Jugada) -> Unit,
    vm: InicioViewModel = viewModel(factory = InicioViewModel.fabrica(LocalContext.current))
) {
    val estado by vm.estado.collectAsStateWithLifecycle()
    // T-66 (RNF-04): marca el fin del arranque (splash → Inicio). Se lee en Logcat como «Fully drawn».
    ReportDrawn()
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { vm.actualizarAvatar(); vm.actualizarReto() }
    LaunchedEffect(estado.jugada) {
        estado.jugada?.let {
            vm.navegacionHecha()
            alJugar(it)
        }
    }
    ContenidoInicio(estado, alNavegar, vm::jugar, vm::elegirDificultad, vm::continuar, vm::jugarReto)
}

@Composable
private fun ContenidoInicio(
    estado: EstadoInicio,
    alNavegar: (String) -> Unit,
    alJugar: (ModoJuego) -> Unit,
    alElegirDificultad: (Dificultad) -> Unit,
    alContinuar: () -> Unit = {},
    alJugarReto: () -> Unit = {}
) {
    var verReto by remember { mutableStateOf(false) }
    if (verReto) DialogoReto(estado, alJugar = { verReto = false; alJugarReto() }, alCerrar = { verReto = false })
    Scaffold(
        bottomBar = { BarraInferior(Rutas.INICIO, alNavegar) },
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0)
    ) { relleno ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(relleno)
                .verticalScroll(rememberScrollState())
        ) {
            CabeceraDegradada {
                Saludo(estado.nombre, estado.avatar, estado.foto, alPerfil = { alNavegar(Rutas.PERFIL) }, alAmigos = { alNavegar(Rutas.MIS_AMIGOS) })
                Spacer(Modifier.height(14.dp))
                ChipRacha(estado.racha) { alNavegar(Rutas.PERFIL) }
                Spacer(Modifier.height(14.dp))
                val enCurso = estado.enCurso
                if (enCurso != null) TarjetaContinuar(enCurso, estado.retoEnCurso, alContinuar) { alNavegar(Rutas.elegirImagen(enCurso.modo, enCurso.tamano)) }
                else Text(
                    "¿Listo para armar algo hoy?",
                    color = Color.White,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            Column(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Competir va de primero: en la encuesta fue lo que más haría volver a jugar.
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    AccesoCompetir(
                        Iconos.Estrella, "Reto semanal",
                        when {
                            estado.preparando -> "Preparando…"
                            estado.mejorReto != null -> "Tu mejor: ${formatoPuntos(estado.mejorReto)}"
                            else -> estado.cierreReto
                        },
                        Brush.linearGradient(listOf(MoradoOscuro, MoradoVivo))
                    ) { verReto = true }
                    // «Retar a un amigo» lleva a Mis amigos para elegir a quién; de ahí se abre su perfil o se reta directo.
                    AccesoCompetir(
                        Iconos.Rayo, "Retar a un amigo", "Gana trofeos",
                        Brush.linearGradient(listOf(RojoError, Color(0xFFE0506A)))
                    ) { alNavegar(Rutas.misAmigosParaRetar()) }
                }
                // Primero la dificultad y después el modo: «Jugar» empieza de una vez y «Elegir imagen» abre la galería.
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Titulo("Dificultad", Modifier.weight(1f))
                    TextButton(onClick = { alNavegar(Rutas.COMO_SE_JUEGA) }) { Text("¿Cómo se juega?") }
                }
                SelectorDificultad(estado.dificultad, alElegirDificultad)

                Titulo("Modos de juego")
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ModoGrande(
                        Iconos.Pieza, "Clásico", "Sin límite de tiempo",
                        Brush.linearGradient(listOf(Turquesa, TurquesaVivo)), Color.White,
                        alElegirImagen = { alNavegar(Rutas.elegirImagen(ModoJuego.CLASICO.clave, estado.dificultad.tamano)) }
                    ) { alJugar(ModoJuego.CLASICO) }
                    ModoGrande(
                        Iconos.Reloj, "Contrarreloj", "Gana antes que el reloj",
                        Brush.linearGradient(listOf(NaranjaModo, Color(0xFFFFC65C))), TextoPrincipal,
                        alElegirImagen = { alNavegar(Rutas.elegirImagen(ModoJuego.CONTRARRELOJ.clave, estado.dificultad.tamano)) }
                    ) { alJugar(ModoJuego.CONTRARRELOJ) }
                }
                Titulo("Más duelos")
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    AccesoDuelo("🎲", "Rival al azar", "Contra cualquiera", listOf(TurquesaVivo, Color(0xFF3B82F6))) { alNavegar(Rutas.BUSCAR_RIVAL) }
                    AccesoDuelo("⚔️", "Mis duelos", "Desafíos e historial", listOf(MoradoVivo, Rosa)) { alNavegar(Rutas.DUELO) }
                }
                if (estado.preparando) {
                    Text("Preparando el puzzle…", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                estado.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }

                Titulo("Tu progreso")
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    val n = estado.dificultad.tamano
                    Dato(Iconos.Check, Turquesa, "${estado.completadas}", "Completados") { alNavegar(Rutas.PERFIL) }
                    Dato(Iconos.Estrella, NaranjaOscuro, estado.records[n]?.let(::formatoPuntos) ?: "—", "Récord ${n}×${n}") { alNavegar(Rutas.PERFIL) }
                    Dato(Iconos.Ranking, MaterialTheme.colorScheme.primary, "Ver", "Ranking") { alNavegar(Rutas.RANKING) }
                }
            }
        }
    }
}

/** «Continuar partida» (T-26): la partida que quedó guardada al salir, o empezar un juego nuevo. */
@Composable
private fun TarjetaContinuar(p: PartidaEnCurso, esReto: Boolean, alContinuar: () -> Unit, alJuegoNuevo: () -> Unit) {
    val modo = if (esReto) "Reto semanal" else ModoJuego.desde(p.modo).nombre
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surface)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            InsigniaIcono(Iconos.Play, MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.onPrimary, tamano = 52.dp)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Partida en curso", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                Text(
                    "$modo · ${p.tamano}×${p.tamano} · ${formatoReloj(p.tiempoMs / 1000)} · ${p.movimientos} mov.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    "${p.piezasEnSuLugar}/${p.totalPiezas} piezas en su lugar",
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(onClick = alContinuar, shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f).height(48.dp)) {
                Text("Continuar", fontWeight = FontWeight.SemiBold)
            }
            OutlinedButton(onClick = alJuegoNuevo, shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f).height(48.dp)) {
                Text("Juego nuevo", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun Saludo(nombre: String, avatar: Int?, foto: String?, alPerfil: () -> Unit, alAmigos: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        // Tocar la foto o el nombre abre el Perfil.
        Row(
            Modifier
                .weight(1f)
                .heightIn(min = 56.dp)
                .clip(RoundedCornerShape(16.dp))
                .clickable(role = Role.Button, onClickLabel = "Abrir mi perfil", onClick = alPerfil),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (avatar != null) AvatarPerfil(avatar, foto, 52.dp)
            else Box(
                Modifier.size(52.dp).clip(CircleShape).background(Color.White),
                contentAlignment = Alignment.Center
            ) { Text(nombre.take(1).uppercase(), color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, fontSize = 22.sp) }
            Column {
                Text("Hola,", style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.85f))
                Text(nombre, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1)
            }
        }
        Box(
            Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.2f))
                .clickable(role = Role.Button, onClickLabel = "Amigos", onClick = alAmigos),
            contentAlignment = Alignment.Center
        ) { Icon(Iconos.Amigos, contentDescription = "Amigos", tint = Color.White) }
    }
}

/** Racha de días seguidos (T-33, RF-22): se ve debajo del saludo y abre el Perfil. */
@Composable
private fun ChipRacha(dias: Int, alTocar: () -> Unit) {
    Row(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(Color.White.copy(alpha = if (dias > 0) 0.28f else 0.16f))
            .clickable(role = Role.Button, onClickLabel = "Ver mi perfil", onClick = alTocar)
            .heightIn(min = 44.dp)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(Iconos.Llama, null, tint = if (dias > 0) Color(0xFFFFD36B) else Color.White.copy(alpha = 0.8f), modifier = Modifier.size(20.dp))
        Text(
            Racha.texto(dias),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (dias > 0) FontWeight.Bold else FontWeight.Normal,
            color = Color.White
        )
    }
}

@Composable
private fun Titulo(texto: String, modifier: Modifier = Modifier) {
    Text(texto, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = modifier)
}

/** Tres botones iguales, de lado a lado: 3×3, 4×4 y 5×5. */
@Composable
fun SelectorDificultad(actual: Dificultad, alElegir: (Dificultad) -> Unit) {
    val primario = MaterialTheme.colorScheme.primary
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Dificultad.entries.forEach { d ->
            val elegida = d == actual
            val forma = RoundedCornerShape(16.dp)
            Column(
                Modifier
                    .weight(1f)
                    .heightIn(min = 68.dp)
                    .clip(forma)
                    .background(if (elegida) primario else MaterialTheme.colorScheme.surface)
                    .border(1.5.dp, if (elegida) primario else MaterialTheme.colorScheme.outline, forma)
                    .selectable(selected = elegida, role = Role.RadioButton, onClick = { alElegir(d) })
                    .padding(vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    "${d.tamano}×${d.tamano}",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (elegida) MaterialTheme.colorScheme.onPrimary else primario
                )
                Text(
                    d.nombre,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (elegida) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/**
 * Tarjeta grande de modo (Clásico, Contrarreloj). La tarjeta en sí no hace nada al tocarla: tiene dos
 * botones claros, «Jugar» (imagen al azar, empieza ya) y «Elegir imagen» (abre la galería para escoger).
 */
@Composable
private fun RowScope.ModoGrande(
    icono: ImageVector,
    titulo: String,
    descripcion: String,
    fondo: Brush,
    texto: Color,
    alElegirImagen: () -> Unit,
    alTocar: () -> Unit
) {
    val sobreBoton = if (texto.luminance() > 0.5f) Turquesa else Color.White
    Column(
        Modifier
            .weight(1f)
            .clip(RoundedCornerShape(22.dp))
            .background(fondo)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            Modifier.size(48.dp).clip(RoundedCornerShape(14.dp)).background(texto.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center
        ) { Icon(icono, null, tint = texto, modifier = Modifier.size(28.dp)) }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(titulo, color = texto, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(descripcion, color = texto.copy(alpha = 0.9f), style = MaterialTheme.typography.bodySmall)
        }
        BotonModo("Jugar", Iconos.Play, texto, sobreBoton, "Jugar $titulo", alTocar)
        BotonModo("Elegir imagen", Iconos.Fotos, texto.copy(alpha = 0.2f), texto, "Elegir imagen para $titulo", alElegirImagen)
    }
}

/** Botón en píldora de las tarjetas de modo: ícono y texto, con el rebote al tocar. */
@Composable
private fun BotonModo(texto: String, icono: ImageVector, relleno: Color, contenido: Color, etiqueta: String, alTocar: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 44.dp)
            .toqueVivo(alTocar, etiqueta = etiqueta)
            .clip(RoundedCornerShape(50))
            .background(relleno)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(icono, null, tint = contenido, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(texto, color = contenido, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge, maxLines = 1)
    }
}

/** Acceso cuadrado de duelo (rival al azar, mis duelos): degradado suave con ícono y respuesta al tocar. */
@Composable
private fun RowScope.AccesoDuelo(emoji: String, titulo: String, detalle: String, colores: List<Color>, alPulsar: () -> Unit) {
    Column(
        Modifier
            .weight(1f)
            .toqueVivo(alPulsar, etiqueta = "Abrir $titulo")
            .clip(RoundedCornerShape(22.dp))
            .background(Brush.linearGradient(colores))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Box(
            Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(Color.White.copy(alpha = 0.2f)),
            contentAlignment = Alignment.Center
        ) { EmojiSobrio(emoji, 22.sp) }
        Spacer(Modifier.height(6.dp))
        Text(titulo, color = Color.White, fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.titleMedium)
        Text(detalle, color = Color.White.copy(alpha = 0.92f), style = MaterialTheme.typography.bodySmall)
    }
}

/** Tarjeta baja con ícono y dos líneas, para competir sin ocupar el espacio de los modos de juego. */
@Composable
private fun RowScope.AccesoCompetir(icono: ImageVector, titulo: String, detalle: String, fondo: Brush, alTocar: () -> Unit) {
    Row(
        Modifier
            .weight(1f)
            .heightIn(min = 72.dp)
            .toqueVivo(alTocar, etiqueta = "Abrir $titulo")
            .clip(RoundedCornerShape(20.dp))
            .background(fondo)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(Color.White.copy(alpha = 0.2f)),
            contentAlignment = Alignment.Center
        ) { Icon(icono, null, tint = Color.White, modifier = Modifier.size(22.dp)) }
        Column(Modifier.weight(1f)) {
            Text(titulo, color = Color.White, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text(detalle, color = Color.White.copy(alpha = 0.92f), style = MaterialTheme.typography.bodySmall)
        }
    }
}

/** Explica el reto de la semana antes de empezar; avisa si se va a perder la partida en curso. */
@Composable
private fun DialogoReto(estado: EstadoInicio, alJugar: () -> Unit, alCerrar: () -> Unit) {
    val reto = estado.reto ?: return
    val n = reto.tamano
    val mejor = estado.mejorReto?.let { "Tu mejor puntaje: ${formatoPuntos(it)}." } ?: "Aún no lo has completado."
    val aviso = if (estado.enCurso != null && !estado.retoEnCurso) " Si juegas ahora, reemplaza tu partida en curso." else ""
    DialogoPuzzly(
        titulo = "Reto semanal · $n×$n",
        mensaje = "El mismo puzzle para todos, de lunes a domingo. Repítelo las veces que quieras para mejorar; no suma al ranking del mes. $mejor$aviso",
        icono = Iconos.Estrella,
        textoConfirmar = if (estado.retoEnCurso) "Continuar" else "Jugar", alConfirmar = alJugar,
        textoCancelar = "Ahora no", alCancelar = alCerrar
    )
}

/** Barra inferior del Figma: Inicio, Ranking, Mis fotos y Perfil. */
@Composable
fun BarraInferior(actual: String, alNavegar: (String) -> Unit) {
    val pestanas = listOf(
        Triple(Rutas.INICIO, Iconos.Inicio, "Inicio"),
        Triple(Rutas.RANKING, Iconos.Ranking, "Ranking"),
        Triple(Rutas.MIS_FOTOS, Iconos.Fotos, "Mis fotos"),
        Triple(Rutas.PERFIL, Iconos.Perfil, "Perfil")
    )
    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
        pestanas.forEach { (ruta, icono, texto) ->
            NavigationBarItem(
                selected = ruta == actual,
                onClick = { if (ruta != actual) alNavegar(ruta) },
                icon = { Icon(icono, contentDescription = null) },
                label = { Text(texto) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.primary,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    indicatorColor = MaterialTheme.colorScheme.primaryContainer
                )
            )
        }
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 800, name = "03 · Inicio")
@Composable
private fun VistaPreviaInicio() {
    PuzzleTheme { ContenidoInicio(EstadoInicio(nombre = "Jugador", completadas = 24, racha = 3), {}, {}, {}) }
}

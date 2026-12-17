package co.edu.univalle.puzzle.ui.pantallas.modos

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import co.edu.univalle.puzzle.datos.catalogo.ImagenCatalogo
import co.edu.univalle.puzzle.motor.Dificultad
import co.edu.univalle.puzzle.ui.acceso.EncabezadoCompacto
import co.edu.univalle.puzzle.ui.tema.BotonAtras
import co.edu.univalle.puzzle.ui.tema.Iconos
import co.edu.univalle.puzzle.ui.tema.PestanasVivas
import co.edu.univalle.puzzle.ui.tema.rebote
import co.edu.univalle.puzzle.ui.tema.toqueVivo
import coil3.compose.AsyncImage

/**
 * Pantalla «Elegir imagen». Los modos se escogen en Inicio; aquí se confirma modo y tamaño, se TOCA una
 * imagen para elegirla (solo la marca) y la partida empieza únicamente con el botón «Jugar».
 * La pantalla solo dibuja; elegir, cargar y descargar lo hace [ModosViewModel].
 */
@Composable
fun PantallaModos(
    alVolver: () -> Unit,
    alJugar: (modo: String, dificultad: Int, imagenId: String) -> Unit,
    alUsarMiFoto: () -> Unit,
    /** Modo y dificultad ya decididos (desde Pausa o Inicio): abre directo en «Elegir imagen». */
    inicial: Eleccion? = null,
    vm: ModosViewModel = viewModel(
        key = inicial?.let { "modos-${it.modo.clave}-${it.dificultad.tamano}" },
        factory = ModosViewModel.fabrica(LocalContext.current, inicial)
    )
) {
    val estado by vm.estado.collectAsStateWithLifecycle()
    LaunchedEffect(estado.jugada) {
        estado.jugada?.let {
            vm.navegacionHecha()
            alJugar(it.modo, it.dificultad, it.imagenId)
        }
    }
    ElegirImagen(
        estado, vm::elegirModo, vm::elegirImagen, vm::elegirDificultad, vm::jugar, alVolver,
        alElegirFuente = vm::elegirFuente, alBuscar = vm::buscar, alVerMas = vm::verMas, alUsarMiFoto = alUsarMiFoto
    )
}

/**
 * Elegir imagen: las incluidas, las de Pixabay (en línea) o una foto propia. Tocar una imagen solo la marca.
 * Título, modo, tamaño y pestañas se desplazan junto con las imágenes: solo la barra de «Jugar» queda fija,
 * así la galería aprovecha casi toda la pantalla.
 */
@Composable
private fun ElegirImagen(
    estado: EstadoModos,
    alElegirModo: (ModoJuego) -> Unit,
    alElegirImagen: (String) -> Unit,
    alElegirDificultad: (Dificultad) -> Unit,
    alJugar: () -> Unit,
    alVolver: () -> Unit,
    alElegirFuente: (FuenteImagenes) -> Unit,
    alBuscar: (String) -> Unit,
    alVerMas: () -> Unit,
    alUsarMiFoto: () -> Unit
) {
    val eleccion = estado.eleccion
    Column(Modifier.fillMaxSize().systemBarsPadding().padding(horizontal = 20.dp).padding(top = 12.dp, bottom = 12.dp)) {
        SelectorImagenes(
            estado, alElegirImagen, alElegirFuente, alBuscar, alVerMas, columnas = 2,
            encabezado = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    BotonAtras(alVolver)
                    EncabezadoCompacto("Elige tu imagen", "Toca una para escogerla, luego pulsa Jugar", modifier = Modifier.weight(1f))
                }
                Spacer(Modifier.height(14.dp))
                PestanasVivas(
                    ModoJuego.entries.map { it.nombre }, eleccion.modo.ordinal,
                    { alElegirModo(ModoJuego.entries[it]) }
                )
                Spacer(Modifier.height(10.dp))
                SelectorTamano(eleccion.dificultad, alElegirDificultad)
                Spacer(Modifier.height(6.dp))
            }
        )
        estado.error?.let {
            Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(vertical = 6.dp))
        }
        BarraJugar(estado, alJugar, alUsarMiFoto)
    }
}

/** Tamaño del tablero: tres tarjetas suaves con un dibujito de la cuadrícula, la elegida cambia de color. */
@Composable
private fun SelectorTamano(actual: Dificultad, alElegir: (Dificultad) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Dificultad.entries.forEach { d ->
            val elegida = d == actual
            val fondo by animateColorAsState(
                if (elegida) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                tween(250), label = "fondoTamano"
            )
            val tinta by animateColorAsState(
                if (elegida) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                tween(250), label = "tintaTamano"
            )
            Row(
                Modifier
                    .weight(1f)
                    .heightIn(min = 56.dp)
                    .toqueVivo({ alElegir(d) }, rol = Role.RadioButton, etiqueta = "Tablero ${d.tamano} por ${d.tamano}")
                    .clip(RoundedCornerShape(20.dp))
                    .background(fondo)
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
            ) {
                CuadriculaMini(d.tamano, tinta)
                Column {
                    Text("${d.tamano}×${d.tamano}", color = tinta, fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                    Text(d.nombre, color = tinta, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

/** Dibujo pequeño de un tablero de [n]×[n] piezas. */
@Composable
private fun CuadriculaMini(n: Int, color: Color) {
    Canvas(Modifier.size(22.dp)) {
        val hueco = 2.dp.toPx()
        val lado = (size.width - hueco * (n - 1)) / n
        for (f in 0 until n) for (c in 0 until n) {
            drawRoundRect(
                color, Offset(c * (lado + hueco), f * (lado + hueco)), Size(lado, lado),
                CornerRadius(1.5.dp.toPx())
            )
        }
    }
}

/** Barra de abajo: la imagen elegida, «Mi foto» y el botón «Jugar», que es lo único que empieza la partida. */
@Composable
private fun BarraJugar(estado: EstadoModos, alJugar: () -> Unit, alUsarMiFoto: () -> Unit) {
    val eleccion = estado.eleccion
    val imagen = estado.imagenElegida
    Row(
        Modifier
            .fillMaxWidth()
            .padding(top = 10.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            Modifier.size(56.dp).clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surface),
            contentAlignment = Alignment.Center
        ) {
            if (imagen != null) ContenidoImagen(imagen, estado.miniaturas[imagen.id], Modifier.fillMaxSize())
            else Icon(Iconos.Fotos, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Column(Modifier.weight(1f)) {
            Text(
                imagen?.titulo?.takeIf { it.isNotBlank() } ?: if (imagen != null) "Imagen elegida" else "Elige una imagen",
                fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis
            )
            Text(
                "${eleccion.modo.nombre} · ${eleccion.dificultad.tamano}×${eleccion.dificultad.tamano}",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1
            )
        }
        Box(
            Modifier
                .size(48.dp)
                .toqueVivo(alUsarMiFoto, etiqueta = "Usar mi foto")
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surface),
            contentAlignment = Alignment.Center
        ) { Icon(Iconos.Fotos, contentDescription = "Mi foto", tint = MaterialTheme.colorScheme.primary) }
        Button(
            onClick = alJugar, enabled = eleccion.lista && !estado.descargando,
            shape = RoundedCornerShape(50), modifier = Modifier.height(52.dp)
        ) {
            if (estado.descargando) CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
            else {
                Icon(Iconos.Play, null, Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Jugar", fontWeight = FontWeight.Bold)
            }
        }
    }
}

/** Dibuja la imagen: la miniatura ya cargada, la de internet o, si no hay nada, su nombre. */
@Composable
private fun ContenidoImagen(img: ImagenCatalogo, mini: ImageBitmap?, modifier: Modifier) {
    when {
        mini != null -> Image(mini, img.titulo, contentScale = ContentScale.Crop, modifier = modifier)
        img.vista.isNotBlank() -> AsyncImage(
            model = img.vista, contentDescription = img.titulo,
            contentScale = ContentScale.Crop, modifier = modifier
        )
        else -> Box(modifier, contentAlignment = Alignment.Center) {
            Text(img.titulo, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(4.dp))
        }
    }
}

/** Botón en píldora que cambia de color con una animación suave (categorías de la búsqueda). */
@Composable
private fun Pildora(texto: String, elegida: Boolean, alTocar: () -> Unit) {
    val fondo by animateColorAsState(
        if (elegida) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
        tween(250), label = "pildora"
    )
    Text(
        texto,
        Modifier
            .heightIn(min = 44.dp)
            .toqueVivo(alTocar, rol = Role.Button, etiqueta = "Buscar $texto")
            .clip(RoundedCornerShape(50))
            .background(fondo)
            .padding(horizontal = 18.dp)
            .wrapContentHeight(Alignment.CenterVertically),
        fontWeight = FontWeight.SemiBold, maxLines = 1,
        color = if (elegida) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
    )
}

/**
 * Pestañas «Incluidas» / «En línea», búsqueda, categorías, cuadrícula y atribución. La usan «Elegir imagen»
 * (2 columnas) y el selector de imagen del duelo (3); la cuadrícula ocupa el espacio que sobre en la columna.
 * Tocar una imagen solo la marca: nunca empieza una partida.
 */
@Composable
fun ColumnScope.SelectorImagenes(
    estado: EstadoModos,
    alElegirImagen: (String) -> Unit,
    alElegirFuente: (FuenteImagenes) -> Unit,
    alBuscar: (String) -> Unit,
    alVerMas: () -> Unit,
    columnas: Int = 3,
    /** Contenido que va arriba de la galería y se desplaza con ella (título, modo, tamaño). */
    encabezado: (@Composable ColumnScope.() -> Unit)? = null
) {
    val eleccion = estado.eleccion
    var texto by remember { mutableStateOf("") }
    val enLinea = estado.fuente == FuenteImagenes.EN_LINEA
    LazyVerticalGrid(
        columns = GridCells.Fixed(columnas),
        modifier = Modifier.weight(1f),
        contentPadding = PaddingValues(top = 4.dp, bottom = 8.dp, start = 4.dp, end = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (encabezado != null) item(span = { GridItemSpan(maxLineSpan) }) { Column(content = encabezado) }
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column {
            PestanasVivas(
                listOf("Incluidas", "En línea"), if (enLinea) 1 else 0,
                { alElegirFuente(if (it == 1) FuenteImagenes.EN_LINEA else FuenteImagenes.INCLUIDAS) },
                Modifier.padding(vertical = 4.dp)
            )
            if (enLinea) {
                if (!estado.enLineaDisponible) {
                    Text(
                        "Falta la clave de Pixabay. Agrégala en local.properties (PIXABAY_API_KEY) para ver más imágenes.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                } else {
                    OutlinedTextField(
                        value = texto, onValueChange = { texto = it }, singleLine = true,
                        label = { Text("Buscar imágenes") },
                        shape = RoundedCornerShape(50),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { alBuscar(texto) }),
                        trailingIcon = { TextButton(onClick = { alBuscar(texto) }) { Text("Buscar") } },
                        modifier = Modifier.fillMaxWidth()
                    )
                    LazyRow(Modifier.padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(CategoriasEnLinea) { (nombre, consulta) ->
                            Pildora(nombre, estado.consulta == consulta) { texto = ""; alBuscar(consulta) }
                        }
                    }
                }
            }
            }
        }
        items(estado.visibles, key = { it.id }) { img ->
            TarjetaImagen(img, estado.miniaturas[img.id], eleccion.imagenId == img.id) { alElegirImagen(img.id) }
        }
        if (enLinea && estado.buscando) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            }
        }
        if (enLinea && estado.hayMas && !estado.buscando) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                TextButton(onClick = alVerMas, modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp)) { Text("Ver más") }
            }
        }
    }
    if (enLinea) {
        estado.errorEnLinea?.let {
            Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(vertical = 4.dp))
        }
        if (estado.enLineaDisponible) {
            Text(
                "Imágenes de Pixabay", style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * Tarjeta de imagen: esquinas muy redondeadas y sombra, sin líneas. La elegida crece un poco, se tiñe
 * del color de la app y muestra una palomita que rebota. Tocarla solo la elige.
 */
@Composable
private fun TarjetaImagen(img: ImagenCatalogo, mini: ImageBitmap?, elegida: Boolean, alElegir: () -> Unit) {
    val forma = RoundedCornerShape(22.dp)
    val escala by animateFloatAsState(
        if (elegida) 1f else 0.95f,
        spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium), label = "escalaImagen"
    )
    val sombra by animateFloatAsState(if (elegida) 12f else 2f, tween(250), label = "sombraImagen")
    Box(
        Modifier
            .aspectRatio(1f)
            .graphicsLayer { scaleX = escala; scaleY = escala }
            .shadow(sombra.dp, forma)
            .clip(forma)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .toqueVivo(alElegir, rol = Role.Button, etiqueta = "Elegir ${img.titulo}")
    ) {
        ContenidoImagen(img, mini, Modifier.fillMaxSize())
        if (img.titulo.isNotBlank() && (mini != null || img.vista.isNotBlank())) {
            Text(
                img.titulo,
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.55f))))
                    .padding(start = 10.dp, end = 10.dp, top = 18.dp, bottom = 8.dp),
                color = Color.White, style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis
            )
        }
        if (elegida) {
            Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)))
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
                    .size(30.dp)
                    .rebote(clave = img.id)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center
            ) { Icon(Iconos.Check, contentDescription = "Elegida", tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(18.dp)) }
        }
    }
}

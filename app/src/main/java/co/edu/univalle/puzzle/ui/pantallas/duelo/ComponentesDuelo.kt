package co.edu.univalle.puzzle.ui.pantallas.duelo

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import co.edu.univalle.puzzle.datos.duelo.FuenteDuelos
import co.edu.univalle.puzzle.datos.duelo.RepositorioDuelos
import co.edu.univalle.puzzle.dominio.amigos.JugadorEncontrado
import co.edu.univalle.puzzle.dominio.duelo.Desafios
import co.edu.univalle.puzzle.datos.nube.Nube
import co.edu.univalle.puzzle.datos.perfil.MiJugador
import co.edu.univalle.puzzle.ui.pantallas.perfil.AvatarPerfil

val NaranjaDuelo = Color(0xFFF2A93B)
val VerdeDuelo = Color(0xFF3CC29A)
val RojoDuelo = Color(0xFFE8637A)

// T-67 (RNF-20): tonos para texto o para fondo con texto blanco; cumplen contraste AA (4.5:1) sobre
// blanco y sobre el fondo de la app. Los de arriba quedan para puntos, barras y bordes.
val VerdeTexto = Color(0xFF1A7A5E)
val RojoTexto = Color(0xFFC42B3F)
val NaranjaTexto = Color(0xFF9A5B00)

// Modo oscuro: los mismos estados en tonos claros para leerse sobre fondos oscuros.
private val VerdeTextoClaro = Color(0xFF5FD8B0)
private val RojoTextoClaro = Color(0xFFFF8A9A)
private val NaranjaTextoClaro = Color(0xFFFFC14D)
/** Para paneles que son oscuros en cualquier tema (sala de espera del duelo). */
val VerdeSobreOscuro = VerdeTextoClaro
val NaranjaSobreOscuro = NaranjaTextoClaro
val RojoSobreOscuro = RojoTextoClaro

@Composable
@ReadOnlyComposable
private fun esOscuro(): Boolean = MaterialTheme.colorScheme.background.luminance() < 0.5f

/** Texto de estado que se lee bien sobre las tarjetas del tema actual (claro u oscuro). */
@Composable
@ReadOnlyComposable
fun verdeTexto(): Color = if (esOscuro()) VerdeTextoClaro else VerdeTexto
@Composable
@ReadOnlyComposable
fun rojoTexto(): Color = if (esOscuro()) RojoTextoClaro else RojoTexto
@Composable
@ReadOnlyComposable
fun naranjaTexto(): Color = if (esOscuro()) NaranjaTextoClaro else NaranjaTexto

/** Fuente real de las pantallas de duelo: Firestore y el catálogo incluido en la app. */
fun fuenteDuelos(context: Context): FuenteDuelos = RepositorioDuelos(co.edu.univalle.puzzle.ui.pantallas.modos.repositorioCatalogo(context))

/**
 * El jugador de esta sesión, para pintar «Tú» con su avatar y su foto reales. Mientras carga (o si no se
 * pudo leer el perfil) devuelve un jugador de respaldo sin foto.
 */
@Composable
fun miJugador(): JugadorEncontrado {
    LaunchedEffect(Unit) { MiJugador.cargar() }
    val yo by MiJugador.actual.collectAsState()
    return yo?.takeIf { it.uid == Nube.uid } ?: JugadorEncontrado("", "Tú", 0)
}

/** Avatar del jugador (su foto si la puso, o su personaje); sin jugador muestra un círculo vacío con «?» (25b). */
@Composable
fun AvatarDuelo(jugador: JugadorEncontrado?, tamano: Dp = 44.dp) {
    if (jugador != null) AvatarPerfil(jugador.avatar, jugador.foto, tamano)
    else Box(Modifier.size(tamano).clip(CircleShape).background(MaterialTheme.colorScheme.outline), contentAlignment = Alignment.Center) {
        Text("?", color = Color.White, fontWeight = FontWeight.Bold)
    }
}

/** Chips 3×3 Fácil · 4×4 Medio · 5×5 Difícil. */
@Composable
fun ChipsDificultad(elegida: Int, alElegir: (Int) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        for (n in 3..5) FilterChip(selected = n == elegida, onClick = { alElegir(n) }, label = { Text(Desafios.etiqueta(n)) })
    }
}

/** Tarjeta blanca de las pantallas VS. */
@Composable
fun TarjetaDuelo(contenido: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(MaterialTheme.colorScheme.surface).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) { contenido() }
}

/** Fila «etiqueta ····· valor» de los detalles del duelo (15, 15c). */
@Composable
fun DetalleDuelo(etiqueta: String, valor: String) {
    Row(Modifier.fillMaxWidth()) {
        Text(etiqueta, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
        Text(valor, fontWeight = FontWeight.SemiBold)
    }
}

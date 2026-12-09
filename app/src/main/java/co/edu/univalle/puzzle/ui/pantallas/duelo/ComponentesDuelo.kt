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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import co.edu.univalle.puzzle.datos.catalogo.RepositorioCatalogo
import co.edu.univalle.puzzle.datos.duelo.FuenteDuelos
import co.edu.univalle.puzzle.datos.duelo.RepositorioDuelos
import co.edu.univalle.puzzle.dominio.amigos.JugadorEncontrado
import co.edu.univalle.puzzle.dominio.duelo.Desafios
import co.edu.univalle.puzzle.ui.acceso.ColoresAvatar

val NaranjaDuelo = Color(0xFFF2A93B)
val VerdeDuelo = Color(0xFF3CC29A)
val RojoDuelo = Color(0xFFE8637A)

// T-67 (RNF-20): tonos para texto o para fondo con texto blanco; cumplen contraste AA (4.5:1) sobre
// blanco y sobre el fondo de la app. Los de arriba quedan para puntos, barras y bordes.
val VerdeTexto = Color(0xFF1A7A5E)
val RojoTexto = Color(0xFFC42B3F)
val NaranjaTexto = Color(0xFF9A5B00)

/** Fuente real de las pantallas de duelo: Firestore y el catálogo incluido en la app. */
fun fuenteDuelos(context: Context): FuenteDuelos = RepositorioDuelos(RepositorioCatalogo(context.applicationContext))

/** Avatar de color con la inicial; sin jugador muestra «?» (25b). */
@Composable
fun AvatarDuelo(jugador: JugadorEncontrado?, tamano: Dp = 44.dp) {
    val color = jugador?.let { ColoresAvatar[it.avatar.mod(ColoresAvatar.size)] } ?: MaterialTheme.colorScheme.outline
    Box(Modifier.size(tamano).clip(CircleShape).background(color), contentAlignment = Alignment.Center) {
        Text(jugador?.nombre?.firstOrNull()?.uppercase() ?: "?", color = Color.White, fontWeight = FontWeight.Bold)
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
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Color.White).padding(16.dp),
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

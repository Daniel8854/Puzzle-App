package co.edu.univalle.puzzle.ui.privacidad

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import co.edu.univalle.puzzle.dominio.privacidad.AvisoPrivacidad
import co.edu.univalle.puzzle.ui.acceso.BotonPrincipal
import co.edu.univalle.puzzle.ui.acceso.PlantillaAcceso
import co.edu.univalle.puzzle.ui.tema.AmarilloPista
import co.edu.univalle.puzzle.ui.tema.Morado
import co.edu.univalle.puzzle.ui.tema.PuzzleTheme
import co.edu.univalle.puzzle.ui.tema.TextoPrincipal
import co.edu.univalle.puzzle.ui.tema.TextoSecundario

private val Tarjeta = RoundedCornerShape(20.dp)

/** 31 · Aviso de privacidad: mismo fondo morado que el acceso, con una tarjeta blanca por cada sección. */
@Composable
fun PantallaAvisoPrivacidad(alEntendido: () -> Unit, alVolver: () -> Unit) {
    PlantillaAcceso(titulo = "Aviso de privacidad", subtitulo = AvisoPrivacidad.LEY, compacta = true) {
        AvisoPrivacidad.secciones.forEachIndexed { i, seccion ->
            TarjetaSeccion(numero = i + 1, seccion = seccion)
        }

        Column(
            Modifier
                .fillMaxWidth()
                .clip(Tarjeta)
                .background(AmarilloPista)
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text("Autorización", fontWeight = FontWeight.Bold, color = TextoPrincipal)
            Text(AvisoPrivacidad.AUTORIZACION, style = MaterialTheme.typography.bodyMedium, color = TextoPrincipal)
        }

        Spacer(Modifier.height(4.dp))
        BotonPrincipal("Entendido", habilitado = true, alPulsar = alEntendido)
        TextButton(onClick = alVolver, modifier = Modifier.align(Alignment.CenterHorizontally)) {
            Text("Volver al registro", color = Color.White, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun TarjetaSeccion(numero: Int, seccion: AvisoPrivacidad.Seccion) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(Tarjeta)
            .background(Color.White)
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(28.dp).clip(CircleShape).background(Morado)
            ) { Text("$numero", color = Color.White, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold) }
            Spacer(Modifier.width(12.dp))
            Text(seccion.titulo, fontWeight = FontWeight.Bold, color = TextoPrincipal, style = MaterialTheme.typography.titleMedium)
        }
        Text(seccion.texto, style = MaterialTheme.typography.bodyMedium, color = TextoSecundario, modifier = Modifier.padding(start = 40.dp))
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 800, name = "31 · Aviso de privacidad")
@Composable
private fun VistaAviso() = PuzzleTheme { PantallaAvisoPrivacidad({}, {}) }

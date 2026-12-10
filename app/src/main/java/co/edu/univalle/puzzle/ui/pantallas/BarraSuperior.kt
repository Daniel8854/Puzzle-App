package co.edu.univalle.puzzle.ui.pantallas

import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BarraSuperior(titulo: String, alVolver: () -> Unit) {
    CenterAlignedTopAppBar(
        title = { Text(titulo) }
    )
}

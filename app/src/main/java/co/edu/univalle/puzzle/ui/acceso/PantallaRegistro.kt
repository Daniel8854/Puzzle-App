package co.edu.univalle.puzzle.ui.acceso

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.input.KeyboardType
import co.edu.univalle.puzzle.dominio.cuenta.ValidacionCuenta
import co.edu.univalle.puzzle.ui.tema.AmarilloPista
import co.edu.univalle.puzzle.ui.tema.AvatarIlustrado
import co.edu.univalle.puzzle.ui.tema.NombresAvatares
import co.edu.univalle.puzzle.ui.tema.animacionesActivas
import co.edu.univalle.puzzle.ui.tema.rebote
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import co.edu.univalle.puzzle.ui.tema.Iconos
import co.edu.univalle.puzzle.ui.tema.PuzzleTheme

@Composable
fun PantallaRegistro(
    vm: RegistroViewModel,
    alRegistrado: () -> Unit,
    alVolver: () -> Unit,
    alVerPrivacidad: () -> Unit,
    alContinuarConGoogle: (() -> Unit)? = null,
    alIrALogin: () -> Unit = alVolver
) {
    val estado by vm.estado.collectAsStateWithLifecycle()
    LaunchedEffect(estado.registrado) { if (estado.registrado) alRegistrado() }
    ContenidoRegistro(
        estado = estado,
        acciones = AccionesRegistro(
            elegirAvatar = vm::elegirAvatar,
            cambiarNombre = vm::cambiarNombre,
            cambiarCorreo = vm::cambiarCorreo,
            cambiarContrasena = vm::cambiarContrasena,
            cambiarConfirmacion = vm::cambiarConfirmacion,
            cambiarMayorDeEdad = vm::cambiarMayorDeEdad,
            cambiarAceptoPrivacidad = vm::cambiarAceptoPrivacidad,
            crearCuenta = vm::crearCuenta,
            volver = alVolver,
            irALogin = alIrALogin,
            verPrivacidad = alVerPrivacidad,
            continuarConGoogle = alContinuarConGoogle
        )
    )
}

class AccionesRegistro(
    val elegirAvatar: (Int) -> Unit = {},
    val cambiarNombre: (String) -> Unit = {},
    val cambiarCorreo: (String) -> Unit = {},
    val cambiarContrasena: (String) -> Unit = {},
    val cambiarConfirmacion: (String) -> Unit = {},
    val cambiarMayorDeEdad: (Boolean) -> Unit = {},
    val cambiarAceptoPrivacidad: (Boolean) -> Unit = {},
    val crearCuenta: () -> Unit = {},
    val volver: () -> Unit = {},
    val irALogin: () -> Unit = volver,
    val verPrivacidad: () -> Unit = {},
    val continuarConGoogle: (() -> Unit)? = null
)

/**
 * Registro en dos pasos para que no parezca un formulario interminable: primero se crea al jugador
 * (personaje y nombre) y después se ponen los datos de la cuenta. El botón de atrás del teléfono vuelve
 * al primer paso; si el nombre llega rechazado (ya existe), se regresa solo al primer paso.
 */
@Composable
fun ContenidoRegistro(estado: EstadoRegistro, acciones: AccionesRegistro) {
    var paso by rememberSaveable { mutableIntStateOf(0) }
    LaunchedEffect(estado.errorNombre) { if (estado.errorNombre != null) paso = 0 }
    BackHandler(enabled = paso == 1) { paso = 0 }
    val activa = animacionesActivas()
    val titulo = if (paso == 0) "Crea tu jugador" else "¡Casi listo, ${estado.nombre.trim().substringBefore(' ')}!"
    val subtitulo = if (paso == 0) "Elige tu personaje y cómo te llamarán" else "Ahora los datos de tu cuenta"

    PlantillaAcceso(titulo, subtitulo, compacta = true) {
        IndicadorPasos(paso)
        AnimatedContent(
            targetState = paso,
            transitionSpec = {
                if (!activa) EnterTransition.None togetherWith ExitTransition.None
                else {
                    val sentido = if (targetState > initialState) 1 else -1
                    (slideInHorizontally(tween(320)) { it * sentido } + fadeIn(tween(320))) togetherWith
                        (slideOutHorizontally(tween(320)) { -it * sentido } + fadeOut(tween(200)))
                }
            },
            label = "pasoRegistro"
        ) { p ->
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                if (p == 0) PasoPersonaje(estado, acciones, alSiguiente = { paso = 1 })
                else PasoDatos(estado, acciones, alCambiarJugador = { paso = 0 })
            }
        }
    }
}

/** Dos barras que se llenan según el paso: «Paso 1 de 2». */
@Composable
private fun IndicadorPasos(paso: Int) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (i in 0..1) {
                val lleno by animateFloatAsState(if (i <= paso) 1f else 0f, tween(400), label = "barra$i")
                Box(Modifier.weight(1f).height(6.dp).clip(RoundedCornerShape(3.dp)).background(Color.White.copy(alpha = 0.25f))) {
                    Box(Modifier.fillMaxWidth(lleno).height(6.dp).clip(RoundedCornerShape(3.dp)).background(AmarilloPista))
                }
            }
        }
        Text("Paso ${paso + 1} de 2", style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.92f))
    }
}

@Composable
private fun PasoPersonaje(estado: EstadoRegistro, acciones: AccionesRegistro, alSiguiente: () -> Unit) {
    val nombreValido = ValidacionCuenta.nombre(estado.nombre) == null
    SelectorAvatar(estado.avatar, acciones.elegirAvatar)
    CampoAcceso(
        "Nombre de jugador", estado.nombre, acciones.cambiarNombre, "De 3 a 20 caracteres",
        error = estado.errorNombre, icono = Iconos.Perfil
    )
    BotonPrincipal("Siguiente  →", habilitado = nombreValido, alPulsar = alSiguiente)
    acciones.continuarConGoogle?.let {
        Text("o", color = Color.White, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        BotonSecundario("Registrarse con Google", it)
    }
    EnlaceInferior("¿Ya tienes cuenta?", "Inicia sesión", acciones.irALogin)
}

@Composable
private fun PasoDatos(estado: EstadoRegistro, acciones: AccionesRegistro, alCambiarJugador: () -> Unit) {
    // El jugador que se está creando, siempre a la vista; tocarlo vuelve al primer paso.
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Color.White.copy(alpha = 0.16f)).padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(Modifier.rebote(80)) { AvatarIlustrado(estado.avatar, 48.dp) }
        Column(Modifier.weight(1f)) {
            Text(estado.nombre.trim(), color = Color.White, fontWeight = FontWeight.Bold, maxLines = 1)
            Text(NombresAvatares.getOrElse(estado.avatar) { "" }, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.9f))
        }
        TextButton(onClick = alCambiarJugador, colors = ButtonDefaults.textButtonColors(contentColor = Color.White)) {
            Text("Cambiar", fontWeight = FontWeight.Bold)
        }
    }
    CampoAcceso("Correo electrónico", estado.correo, acciones.cambiarCorreo, "tu@correo.com",
        error = estado.errorCorreo, teclado = KeyboardType.Email, icono = Iconos.Correo)
    CampoAcceso("Contraseña", estado.contrasena, acciones.cambiarContrasena, "8+ con mayúscula, número y símbolo",
        error = estado.errorContrasena, esContrasena = true, icono = Iconos.Candado)
    CampoAcceso("Confirmar contraseña", estado.confirmacion, acciones.cambiarConfirmacion,
        "Repite tu contraseña", error = estado.errorConfirmacion, esContrasena = true, icono = Iconos.Candado)

    CasillaAcceso("Soy mayor de 18 años", estado.mayorDeEdad, acciones.cambiarMayorDeEdad)
    CasillaAcceso(
        "Acepto el aviso de privacidad", estado.aceptoPrivacidad, acciones.cambiarAceptoPrivacidad,
        enlace = "Ver" to acciones.verPrivacidad
    )

    estado.errorGeneral?.let { AvisoError(it) }

    BotonPrincipal("Crear cuenta", habilitado = estado.puedeCrear, cargando = estado.cargando, alPulsar = acciones.crearCuenta)
    EnlaceInferior("¿Ya tienes cuenta?", "Inicia sesión", acciones.irALogin)
}

@Preview(showBackground = true, widthDp = 360, heightDp = 900, name = "02 · Registro")
@Composable
private fun VistaRegistro() = PuzzleTheme {
    ContenidoRegistro(EstadoRegistro(nombre = "Jugador", mayorDeEdad = true, aceptoPrivacidad = true), AccionesRegistro())
}

@Preview(showBackground = true, widthDp = 360, heightDp = 900, name = "02b · Registro · Error")
@Composable
private fun VistaRegistroError() = PuzzleTheme {
    ContenidoRegistro(
        EstadoRegistro(nombre = "Jugador", correo = "tu@correo.com", errorCorreo = "Este correo ya está registrado",
            mayorDeEdad = true, aceptoPrivacidad = true),
        AccionesRegistro()
    )
}

package co.edu.univalle.puzzle.ui.bienvenida

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import co.edu.univalle.puzzle.datos.cuenta.ServicioCuentaFirebase
import co.edu.univalle.puzzle.datos.local.ModoInvitado
import co.edu.univalle.puzzle.datos.local.RepositorioPrimerUso
import co.edu.univalle.puzzle.datos.local.SesionLocal
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Dónde guardar que ya se vio la bienvenida. Interfaz para probar sin teléfono. */
interface AlmacenBienvenida {
    suspend fun vista(): Boolean
    suspend fun marcarVista()
}

/** A dónde va la app después del splash. */
/** INICIO: hay una cuenta con sesión abierta o se eligió seguir como invitado, así que no se pasa por el login. */
enum class DestinoInicial { BIENVENIDA, ACCESO, INICIO }

/**
 * 19 · Splash (T-21, RF-06): se ve un momento mientras arranca la app y decide si mostrar la
 * bienvenida (solo la primera vez) o ir directo al acceso. Dura poco para cumplir RNF-04
 * (de splash a Inicio en menos de 3 s).
 */
class SplashViewModel(
    private val almacen: AlmacenBienvenida,
    esperaMs: Long = ESPERA_MS,
    /** true si Firebase ya tiene una sesión abierta (y deja la cuenta activa en el teléfono). */
    private val haySesion: () -> Boolean = { false },
    /** true si la persona eligió «Jugar como invitado» y no ha cerrado esa elección. */
    private val eraInvitado: () -> Boolean = { false }
) : ViewModel() {
    private val _destino = MutableStateFlow<DestinoInicial?>(null)
    val destino: StateFlow<DestinoInicial?> = _destino.asStateFlow()

    init {
        viewModelScope.launch {
            val vista = runCatching { almacen.vista() }.getOrDefault(true)
            delay(esperaMs)
            _destino.value = when {
                runCatching { haySesion() }.getOrDefault(false) -> DestinoInicial.INICIO
                runCatching { eraInvitado() }.getOrDefault(false) -> {
                    SesionLocal.usarInvitado()
                    DestinoInicial.INICIO
                }
                vista -> DestinoInicial.ACCESO
                else -> DestinoInicial.BIENVENIDA
            }
        }
    }

    companion object {
        const val ESPERA_MS = 800L

        fun fabrica(context: Context): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = context.applicationContext
                SplashViewModel(
                    RepositorioPrimerUso(app),
                    haySesion = { ServicioCuentaFirebase(app).haySesion() },
                    eraInvitado = { ModoInvitado.activo(app) }
                )
            }
        }
    }
}

/** Una pantalla de la bienvenida, con los textos del Figma. */
data class PaginaBienvenida(val titulo: String, val texto: String, val boton: String)

data class EstadoBienvenida(val pagina: Int = 0, val terminada: Boolean = false) {
    val actual: PaginaBienvenida get() = BienvenidaViewModel.PAGINAS[pagina]
    val ultima: Boolean get() = pagina == BienvenidaViewModel.PAGINAS.lastIndex
}

/**
 * 20 y 20b · Onboarding (T-21, RF-06): dos pantallas con «Saltar». Al terminar o saltar queda
 * guardado y en las siguientes aperturas ya no se muestra.
 */
class BienvenidaViewModel(private val almacen: AlmacenBienvenida) : ViewModel() {
    private val _estado = MutableStateFlow(EstadoBienvenida())
    val estado: StateFlow<EstadoBienvenida> = _estado.asStateFlow()

    /** «Siguiente» en la primera pantalla; «Empezar» en la última. */
    fun siguiente() {
        if (_estado.value.ultima) terminar() else _estado.update { it.copy(pagina = it.pagina + 1) }
    }

    /** El usuario deslizó a otra pantalla. */
    fun irA(pagina: Int) = _estado.update { it.copy(pagina = pagina.coerceIn(0, PAGINAS.lastIndex)) }

    /** «Saltar»: lleva al acceso y no se vuelve a mostrar. */
    fun saltar() = terminar()

    private var terminando = false

    private fun terminar() {
        if (terminando) return
        terminando = true
        viewModelScope.launch {
            runCatching { almacen.marcarVista() }
            _estado.update { it.copy(terminada = true) }
        }
    }

    companion object {
        val PAGINAS = listOf(
            PaginaBienvenida(
                "Convierte cualquier imagen en un reto",
                "Elige una imagen del catálogo o usa tus propias fotos. Las cortamos en piezas y dejamos un espacio vacío.",
                "Siguiente"
            ),
            PaginaBienvenida(
                "Reta a tus amigos en duelos VS",
                "Misma imagen, mismo tablero. Gana quien lo complete con más puntos.",
                "Empezar"
            )
        )

        fun fabrica(context: Context): ViewModelProvider.Factory = viewModelFactory {
            initializer { BienvenidaViewModel(RepositorioPrimerUso(context.applicationContext)) }
        }
    }
}

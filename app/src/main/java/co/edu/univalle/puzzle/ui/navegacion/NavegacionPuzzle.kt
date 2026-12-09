package co.edu.univalle.puzzle.ui.navegacion

import android.net.Uri
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import co.edu.univalle.puzzle.datos.nube.Nube
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import co.edu.univalle.puzzle.notificaciones.PedirPermisoNotificaciones
import co.edu.univalle.puzzle.datos.cuenta.SelectorGoogle
import co.edu.univalle.puzzle.ui.acceso.CompletarPerfilViewModel
import co.edu.univalle.puzzle.ui.acceso.PantallaCompletarPerfil
import kotlinx.coroutines.launch
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import co.edu.univalle.puzzle.datos.cuenta.ServicioCuentaFirebase
import co.edu.univalle.puzzle.datos.local.SesionLocal
import co.edu.univalle.puzzle.ui.acceso.LoginViewModel
import co.edu.univalle.puzzle.ui.acceso.PantallaLogin
import co.edu.univalle.puzzle.ui.acceso.PantallaRecuperar
import co.edu.univalle.puzzle.ui.acceso.RecuperarViewModel
import co.edu.univalle.puzzle.ui.acceso.PantallaRegistro
import co.edu.univalle.puzzle.ui.acceso.RegistroViewModel
import co.edu.univalle.puzzle.ui.privacidad.PantallaAvisoPrivacidad
import co.edu.univalle.puzzle.ui.bienvenida.DestinoInicial
import co.edu.univalle.puzzle.ui.bienvenida.PantallaBienvenida
import co.edu.univalle.puzzle.ui.bienvenida.PantallaSplash
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import co.edu.univalle.puzzle.ui.pantallas.PantallaEnConstruccion
import co.edu.univalle.puzzle.ui.pantallas.PantallaInicio
import co.edu.univalle.puzzle.ui.pantallas.amigos.PantallaAgregarAmigo
import co.edu.univalle.puzzle.ui.pantallas.duelo.AvisoDesafio
import co.edu.univalle.puzzle.ui.pantallas.duelo.PantallaCrearDesafio
import co.edu.univalle.puzzle.ui.pantallas.duelo.PantallaBuscarRival
import co.edu.univalle.puzzle.ui.pantallas.ranking.PantallaRanking
import co.edu.univalle.puzzle.ui.pantallas.perfil.PantallaPerfil
import co.edu.univalle.puzzle.ui.pantallas.perfil.PantallaEditarPerfil
import co.edu.univalle.puzzle.ui.pantallas.duelo.PantallaHistorialDuelos
import co.edu.univalle.puzzle.ui.pantallas.duelo.PantallaDesafioRecibido
import co.edu.univalle.puzzle.ui.pantallas.duelo.PantallaMisDuelos
import co.edu.univalle.puzzle.ui.pantallas.duelo.PantallaPartidaDuelo
import co.edu.univalle.puzzle.ui.pantallas.duelo.PantallaSalaDuelo
import co.edu.univalle.puzzle.ui.pantallas.amigos.PantallaMisAmigos
import co.edu.univalle.puzzle.ui.pantallas.fotos.PantallaNuevaFoto
import co.edu.univalle.puzzle.ui.pantallas.fotos.PantallaPermisoFotos
import co.edu.univalle.puzzle.ui.pantallas.fotos.PantallaNuevoPuzzle
import co.edu.univalle.puzzle.ui.pantallas.fotos.PantallaRecortar
import co.edu.univalle.puzzle.ui.pantallas.misfotos.PantallaMisFotos
import co.edu.univalle.puzzle.ui.pantallas.modos.PantallaModos
import co.edu.univalle.puzzle.ui.pantallas.configuracion.PantallaConfiguracion
import co.edu.univalle.puzzle.ui.pantallas.configuracion.PantallaEliminarCuenta
import co.edu.univalle.puzzle.ui.pantallas.partida.PantallaComoSeJuega
import co.edu.univalle.puzzle.ui.pantallas.partida.PantallaPartida

/** Lleva a Inicio y borra las pantallas de acceso del historial. */
fun NavHostController.irAInicio() = navigate(Rutas.INICIO) {
    popUpTo(Rutas.LOGIN) { inclusive = true }
}

@Composable
/**
 * [rutaPendiente] es la pantalla que pidió abrir una notificación (T-62): se abre al llegar a Inicio
 * con la sesión iniciada, y luego se avisa con [alAbrirRuta].
 */
fun NavegacionPuzzle(rutaPendiente: String? = null, alAbrirRuta: () -> Unit = {}) {
    val nav = rememberNavController()
    val context = LocalContext.current
    val cuenta = remember { ServicioCuentaFirebase(context.applicationContext) }
    val volver: () -> Unit = { nav.popBackStack() }
    val crearCuenta: () -> Unit = { nav.navigate(Rutas.REGISTRO) }
    // Quien entra con Google por primera vez completa su perfil antes de ir a Inicio (T-16).
    val entrarOCompletar: () -> Unit = {
        if (cuenta.perfilPendiente) {
            nav.navigate(Rutas.COMPLETAR_PERFIL) { popUpTo(Rutas.LOGIN) { inclusive = true } }
        } else {
            nav.irAInicio()
        }
    }

    NavHost(navController = nav, startDestination = Rutas.SPLASH) {

        // ---------- Primer uso (T-21, RF-06): splash y, solo la primera vez, la bienvenida ----------
        composable(Rutas.SPLASH) {
            PantallaSplash { destino ->
                val ruta = if (destino == DestinoInicial.BIENVENIDA) Rutas.BIENVENIDA else Rutas.LOGIN
                nav.navigate(ruta) { popUpTo(Rutas.SPLASH) { inclusive = true } }
            }
        }
        composable(Rutas.BIENVENIDA) {
            PantallaBienvenida(alTerminar = {
                nav.navigate(Rutas.LOGIN) { popUpTo(Rutas.BIENVENIDA) { inclusive = true } }
            })
        }

        // ---------- Acceso: pantallas de T-19 y T-65 con Firebase (T-15) ----------
        composable(Rutas.LOGIN) {
            val vm: LoginViewModel = viewModel(factory = LoginViewModel.fabrica(cuenta))
            PantallaLogin(
                vm = vm,
                alEntrar = { entrarOCompletar() },
                // T-16: el selector de Google entrega el token y Firebase registra o inicia sesión.
                alContinuarConGoogle = {
                    vm.continuarConGoogle { SelectorGoogle.pedirToken(context) }
                },
                alIrARegistro = { nav.navigate(Rutas.REGISTRO) },
                alIrARecuperar = { nav.navigate(Rutas.RECUPERAR) },
                alJugarComoInvitado = {
                    SesionLocal.usarInvitado()
                    nav.irAInicio()
                }
            )
        }
        composable(Rutas.REGISTRO) {
            val vm: RegistroViewModel = viewModel(factory = RegistroViewModel.fabrica(cuenta))
            PantallaRegistro(
                vm = vm,
                // Con correo el perfil queda completo y va a Inicio; con Google puede faltar completarlo.
                alRegistrado = { entrarOCompletar() },
                alVolver = volver,
                alVerPrivacidad = { nav.navigate(Rutas.PRIVACIDAD) },
                alContinuarConGoogle = {
                    vm.continuarConGoogle { SelectorGoogle.pedirToken(context) }
                }
            )
        }
        composable(Rutas.COMPLETAR_PERFIL) {
            PantallaCompletarPerfil(
                vm = viewModel(factory = CompletarPerfilViewModel.fabrica(cuenta::completarPerfil)),
                alListo = {
                    nav.navigate(Rutas.INICIO) { popUpTo(Rutas.COMPLETAR_PERFIL) { inclusive = true } }
                },
                alVerPrivacidad = { nav.navigate(Rutas.PRIVACIDAD) }
            )
        }
        composable(Rutas.RECUPERAR) {
            PantallaRecuperar(vm = viewModel(factory = RecuperarViewModel.fabrica(cuenta)), alVolver = volver)
        }
        composable(Rutas.PRIVACIDAD) { PantallaAvisoPrivacidad(alEntendido = volver, alVolver = volver) }

        // ---------- Juego ----------
        composable(Rutas.INICIO) {
            val cuentaActual by SesionLocal.cuentaId.collectAsStateWithLifecycle()
            if (cuentaActual != SesionLocal.INVITADO) {
                PedirPermisoNotificaciones()
                LaunchedEffect(rutaPendiente) {
                    rutaPendiente?.let { ruta ->
                        if (ruta != Rutas.INICIO) nav.navigate(ruta)
                        alAbrirRuta()
                    }
                }
            }
            Box(Modifier.fillMaxSize()) {
                PantallaInicio(
                    alNavegar = { ruta -> nav.navigate(ruta) },
                    alJugar = { j -> nav.navigate(Rutas.partida(j.modo, j.dificultad, j.imagenId, j.continuar)) }
                )
                // 15b (T-37): aviso del desafío recibido con la app abierta, sobre la barra inferior.
                if (cuentaActual != SesionLocal.INVITADO && Nube.disponible(LocalContext.current)) {
                    AvisoDesafio(
                        alVer = { id -> nav.navigate(Rutas.desafio(id)) },
                        modifier = Modifier.align(Alignment.BottomCenter).padding(start = 16.dp, end = 16.dp, bottom = 96.dp)
                    )
                }
            }
        }
        composable(Rutas.COMO_SE_JUEGA) {
            PantallaComoSeJuega(alEntendido = { volver() })
        }
        composable(Rutas.MODOS) {
            PantallaModos(
                alVolver = volver,
                alJugar = { modo, dificultad, imagenId ->
                    nav.navigate(Rutas.partida(modo, dificultad, imagenId))
                },
                alDesafiar = { nav.navigate(Rutas.DUELO) },
                alMisFotos = { nav.navigate(Rutas.MIS_FOTOS) }
            )
        }
        composable(
            Rutas.PARTIDA,
            arguments = listOf(
                navArgument("modo") { type = NavType.StringType },
                navArgument("dificultad") { type = NavType.IntType },
                navArgument("imagenId") { type = NavType.StringType },
                navArgument("continuar") { type = NavType.BoolType; defaultValue = false }
            )
        ) { entrada ->
            val args = entrada.arguments
            PantallaPartida(
                modo = args?.getString("modo").orEmpty(),
                dificultad = args?.getInt("dificultad") ?: 3,
                imagenId = Uri.decode(args?.getString("imagenId").orEmpty()),
                alVolver = volver,
                continuar = args?.getBoolean("continuar") ?: false,
                // «Siguiente puzzle» reemplaza esta partida por la nueva (T-32).
                alSiguiente = { modo, dificultad, imagenId ->
                    nav.navigate(Rutas.partida(modo, dificultad, imagenId)) { popUpTo(Rutas.PARTIDA) { inclusive = true } }
                },
                alRetar = { nav.navigate(Rutas.DUELO) { popUpTo(Rutas.INICIO) } },
                alInicio = { nav.popBackStack(Rutas.INICIO, inclusive = false) },
                alCambiarDificultad = { nav.navigate(Rutas.MODOS) { popUpTo(Rutas.INICIO) } }
            )
        }

        // ---------- Fotos ----------
        composable(Rutas.MIS_FOTOS) {
            PantallaMisFotos(
                alAgregarFoto = { nav.navigate(Rutas.PERMISO_FOTOS) },
                alVolver = volver,
                alJugar = { j -> nav.navigate(Rutas.partida(j.modo, j.dificultad, j.imagenId)) },
                alNavegar = { ruta -> nav.navigate(ruta) { launchSingleTop = true } }
            )
        }
        composable(Rutas.PERMISO_FOTOS) {
            PantallaPermisoFotos(
                alConcedido = {
                    nav.navigate(Rutas.NUEVA_FOTO) {
                        popUpTo(Rutas.PERMISO_FOTOS) { inclusive = true }
                    }
                },
                alVolver = volver
            )
        }
        composable(Rutas.NUEVA_FOTO) {
            PantallaNuevaFoto(
                alFotoGuardada = { fotoId ->
                    nav.navigate(Rutas.recortar(fotoId)) {
                        popUpTo(Rutas.NUEVA_FOTO) { inclusive = true }
                    }
                },
                alVolver = volver
            )
        }
        composable(
            Rutas.RECORTAR,
            arguments = listOf(navArgument("fotoId") { type = NavType.LongType })
        ) { entrada ->
            val fotoId = entrada.arguments?.getLong("fotoId") ?: 0L
            PantallaRecortar(
                fotoId = fotoId,
                // Después de recortar se crea el puzzle (T-48).
                alListo = { nav.navigate(Rutas.nuevoPuzzle(fotoId)) { popUpTo(Rutas.RECORTAR) { inclusive = true } } },
                alVolver = volver
            )
        }
        composable(
            Rutas.NUEVO_PUZZLE,
            arguments = listOf(navArgument("fotoId") { type = NavType.LongType })
        ) { entrada ->
            val fotoId = entrada.arguments?.getLong("fotoId") ?: 0L
            PantallaNuevoPuzzle(
                fotoId = fotoId,
                alJugar = { j ->
                    nav.navigate(Rutas.partida(j.modo, j.dificultad, j.imagenId)) { popUpTo(Rutas.NUEVO_PUZZLE) { inclusive = true } }
                },
                alGuardado = { nav.navigate(Rutas.MIS_FOTOS) { popUpTo(Rutas.MIS_FOTOS) { inclusive = true } } },
                alRecortar = { nav.navigate(Rutas.recortar(fotoId)) { popUpTo(Rutas.NUEVO_PUZZLE) { inclusive = true } } },
                alVolver = volver
            )
        }

        // ---------- Secciones que requieren cuenta ----------
        composable(Rutas.AMIGOS) {
            SeccionProtegida("Amigos", crearCuenta, volver) {
                PantallaAgregarAmigo(
                    alVerAmigos = { nav.navigate(Rutas.MIS_AMIGOS) },
                    alVolver = volver
                )
            }
        }
        composable(Rutas.MIS_AMIGOS) {
            SeccionProtegida("Amigos", crearCuenta, volver) {
                PantallaMisAmigos(alAgregar = { nav.navigate(Rutas.AMIGOS) }, alVolver = volver)
            }
        }
        // T-37: Mis duelos (17) con los desafíos recibidos y enviados, y el detalle (15, 15c).
        composable(Rutas.DUELO) {
            SeccionProtegida("Duelo VS", crearCuenta, volver) {
                PantallaMisDuelos(
                    alNuevoDuelo = { nav.navigate(Rutas.CREAR_DESAFIO) },
                    alRivalAlAzar = { nav.navigate(Rutas.BUSCAR_RIVAL) },
                    alVerDesafio = { id -> nav.navigate(Rutas.desafio(id)) },
                    alAbrirSala = { id -> nav.navigate(Rutas.salaDuelo(id)) },
                    alVolver = volver
                )
            }
        }
        // T-44: rival al azar; al emparejar, los dos pasan a la sala (16).
        composable(Rutas.BUSCAR_RIVAL) {
            SeccionProtegida("Duelo VS", crearCuenta, volver) {
                PantallaBuscarRival(
                    alEmparejado = { id -> nav.navigate(Rutas.salaDuelo(id)) { popUpTo(Rutas.DUELO) } },
                    alVolver = volver
                )
            }
        }
        composable(Rutas.DESAFIO, arguments = listOf(navArgument("dueloId") { type = NavType.StringType })) { entrada ->
            val dueloId = entrada.arguments?.getString("dueloId").orEmpty()
            SeccionProtegida("Duelo VS", crearCuenta, volver) {
                PantallaDesafioRecibido(
                    dueloId,
                    alAbrirSala = { id -> nav.navigate(Rutas.salaDuelo(id)) { popUpTo(Rutas.DUELO) } },
                    alVolver = volver
                )
            }
        }
        // T-36: crear el desafío (07, o 25b sin amigos) y esperar la respuesta en la sala (16).
        composable(Rutas.CREAR_DESAFIO) {
            SeccionProtegida("Duelo VS", crearCuenta, volver) {
                PantallaCrearDesafio(
                    alEnviado = { id -> nav.navigate(Rutas.salaDuelo(id)) { popUpTo(Rutas.DUELO) } },
                    alAgregarAmigos = { nav.navigate(Rutas.AMIGOS) },
                    alVolver = volver
                )
            }
        }
        composable(Rutas.SALA_DUELO, arguments = listOf(navArgument("dueloId") { type = NavType.StringType })) { entrada ->
            val dueloId = entrada.arguments?.getString("dueloId").orEmpty()
            SeccionProtegida("Duelo VS", crearCuenta, volver) {
                PantallaSalaDuelo(
                    dueloId,
                    alSalir = volver,
                    alEmpezar = { id -> nav.navigate(Rutas.partidaDuelo(id)) { popUpTo(Rutas.DUELO) } }
                )
            }
        }
        // T-38: el tablero del duelo después de la cuenta regresiva.
        composable(Rutas.PARTIDA_DUELO, arguments = listOf(navArgument("dueloId") { type = NavType.StringType })) { entrada ->
            val dueloId = entrada.arguments?.getString("dueloId").orEmpty()
            SeccionProtegida("Duelo VS", crearCuenta, volver) {
                PantallaPartidaDuelo(
                    dueloId,
                    alSalir = volver,
                    alInicio = { nav.irAInicio() },
                    // T-42: la revancha abre la sala del nuevo desafío.
                    alRevancha = { id -> nav.navigate(Rutas.salaDuelo(id)) { popUpTo(Rutas.DUELO) } }
                )
            }
        }
        composable(Rutas.RANKING) {
            SeccionProtegida("Ranking", crearCuenta, volver) {
                // T-54: Global y Amigos por temporada.
                PantallaRanking(alNavegar = { ruta -> if (ruta == Rutas.INICIO) nav.irAInicio() else nav.navigate(ruta) })
            }
        }
        // T-57: perfil con estadísticas.
        composable(Rutas.PERFIL) {
            SeccionProtegida("Perfil", crearCuenta, volver) {
                PantallaPerfil(
                    alNavegar = { ruta -> if (ruta == Rutas.INICIO) nav.irAInicio() else nav.navigate(ruta) },
                    alEditar = { nav.navigate(Rutas.EDITAR_PERFIL) }
                )
            }
        }
        // T-60: los últimos 20 duelos.
        composable(Rutas.HISTORIAL_DUELOS) {
            SeccionProtegida("Duelos", crearCuenta, volver) {
                PantallaHistorialDuelos(alVolver = volver)
            }
        }
        // T-58: editar nombre y avatar.
        composable(Rutas.EDITAR_PERFIL) {
            SeccionProtegida("Perfil", crearCuenta, volver) {
                PantallaEditarPerfil(alGuardar = volver, alVolver = volver)
            }
        }
        composable(Rutas.CONFIGURACION) {
            PantallaConfiguracion(
                alVolver = volver,
                alVerPrivacidad = { nav.navigate(Rutas.PRIVACIDAD) },
                alVerComoSeJuega = { nav.navigate(Rutas.COMO_SE_JUEGA) },
                alEliminarCuenta = { nav.navigate(Rutas.ELIMINAR_CUENTA) },
                alSalir = { nav.navigate(Rutas.LOGIN) { popUpTo(0) { inclusive = true } } }
            )
        }
        composable(Rutas.ELIMINAR_CUENTA) {
            PantallaEliminarCuenta(
                alEliminada = { nav.navigate(Rutas.LOGIN) { popUpTo(0) { inclusive = true } } },
                alVolver = volver
            )
        }
    }
}

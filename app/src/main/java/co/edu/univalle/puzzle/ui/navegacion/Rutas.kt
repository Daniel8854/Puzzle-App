package co.edu.univalle.puzzle.ui.navegacion

import android.net.Uri

/** Rutas de navegación de la app: una por cada pantalla del Sprint 1. */
object Rutas {
    // Primer uso (T-21): splash y bienvenida
    const val SPLASH = "splash"
    const val BIENVENIDA = "bienvenida"

    // Acceso
    const val LOGIN = "login"
    const val REGISTRO = "registro"
    const val RECUPERAR = "recuperar"
    const val PRIVACIDAD = "privacidad"
    const val COMPLETAR_PERFIL = "completar_perfil"

    // Juego
    const val INICIO = "inicio"
    const val MODOS = "modos"
    const val COMO_SE_JUEGA = "como_se_juega"
    const val PARTIDA = "partida/{modo}/{dificultad}/{imagenId}?continuar={continuar}"

    // Fotos
    const val MIS_FOTOS = "mis_fotos"
    const val PERMISO_FOTOS = "permiso_fotos"
    const val NUEVA_FOTO = "nueva_foto"
    const val RECORTAR = "recortar/{fotoId}"
    const val NUEVO_PUZZLE = "nuevo_puzzle/{fotoId}"

    // Amigos y secciones en línea
    const val AMIGOS = "amigos"
    const val MIS_AMIGOS = "mis_amigos"
    /** Mis duelos (17): también la abre la notificación de un desafío. */
    const val DUELO = "duelo"
    const val CREAR_DESAFIO = "crear_desafio"
    /** Rival al azar (T-44, RF-32). */
    const val BUSCAR_RIVAL = "buscar_rival"
    const val DESAFIO = "desafio/{dueloId}"
    const val SALA_DUELO = "sala_duelo/{dueloId}"
    const val PARTIDA_DUELO = "partida_duelo/{dueloId}"
    const val RANKING = "ranking"
    const val PERFIL = "perfil"
    const val EDITAR_PERFIL = "editar_perfil"
    const val HISTORIAL_DUELOS = "historial_duelos"
    const val CONFIGURACION = "configuracion"
    const val ELIMINAR_CUENTA = "eliminar_cuenta"

    fun partida(modo: String, dificultad: Int, imagenId: String, continuar: Boolean = false) =
        "partida/$modo/$dificultad/${Uri.encode(imagenId)}?continuar=$continuar"

    fun recortar(fotoId: Long) = "recortar/$fotoId"

    fun nuevoPuzzle(fotoId: Long) = "nuevo_puzzle/$fotoId"

    fun salaDuelo(dueloId: String) = "sala_duelo/${Uri.encode(dueloId)}"

    fun desafio(dueloId: String) = "desafio/${Uri.encode(dueloId)}"

    fun partidaDuelo(dueloId: String) = "partida_duelo/${Uri.encode(dueloId)}"
}

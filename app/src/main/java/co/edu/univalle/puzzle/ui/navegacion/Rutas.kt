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
    /** Elegir imagen (incluida o en línea) para un modo y dificultad ya decididos. */
    const val ELEGIR_IMAGEN = "elegir_imagen/{modo}/{dificultad}"
    const val COMO_SE_JUEGA = "como_se_juega"
    const val PARTIDA = "partida/{modo}/{dificultad}/{imagenId}?continuar={continuar}&reto={reto}"

    // Fotos
    const val MIS_FOTOS = "mis_fotos"
    const val NUEVA_FOTO = "nueva_foto"
    const val RECORTAR = "recortar/{fotoId}"
    const val NUEVO_PUZZLE = "nuevo_puzzle/{fotoId}"

    // Amigos y secciones en línea
    const val AMIGOS = "amigos"
    const val MIS_AMIGOS = "mis_amigos"
    /** Mis amigos; con retar=true el encabezado pregunta a quién retar. */
    const val MIS_AMIGOS_RUTA = "mis_amigos?retar={retar}"
    /** Perfil de un amigo: su ficha, el cara a cara y el botón Retar. */
    const val PERFIL_AMIGO = "perfil_amigo/{uid}"
    /** Mis duelos (17): también la abre la notificación de un desafío. */
    const val DUELO = "duelo"
    const val CREAR_DESAFIO = "crear_desafio"
    /** Crear desafío con un amigo ya elegido (opcional). */
    const val CREAR_DESAFIO_RUTA = "crear_desafio?amigo={amigo}"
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

    /** [semillaReto]: la del reto semanal; sin ella (0 en la ruta) la mezcla es al azar. */
    fun partida(modo: String, dificultad: Int, imagenId: String, continuar: Boolean = false, semillaReto: Long? = null) =
        "partida/$modo/$dificultad/${Uri.encode(imagenId)}?continuar=$continuar&reto=${semillaReto ?: 0L}"

    fun misAmigosParaRetar() = "mis_amigos?retar=true"

    fun perfilAmigo(uid: String) = "perfil_amigo/${Uri.encode(uid)}"

    fun crearDesafio(uid: String) = "crear_desafio?amigo=${Uri.encode(uid)}"

    fun elegirImagen(modo: String, dificultad: Int) = "elegir_imagen/$modo/$dificultad"

    fun recortar(fotoId: Long) = "recortar/$fotoId"

    fun nuevoPuzzle(fotoId: Long) = "nuevo_puzzle/$fotoId"

    fun salaDuelo(dueloId: String) = "sala_duelo/${Uri.encode(dueloId)}"

    fun desafio(dueloId: String) = "desafio/${Uri.encode(dueloId)}"

    fun partidaDuelo(dueloId: String) = "partida_duelo/${Uri.encode(dueloId)}"
}

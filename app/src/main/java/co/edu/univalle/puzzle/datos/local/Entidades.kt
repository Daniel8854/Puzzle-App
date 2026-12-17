package co.edu.univalle.puzzle.datos.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import co.edu.univalle.puzzle.motor.Partida
import co.edu.univalle.puzzle.motor.RegistroMovimientos
import co.edu.univalle.puzzle.motor.Tablero

@Entity(tableName = "resultados", indices = [Index("cuentaId")])
data class ResultadoLocal(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val cuentaId: String,
    val modo: String,
    val dificultad: Int,
    val completada: Boolean,
    val movimientos: Int,
    val tiempoMs: Long,
    val fechaMs: Long,
    /** Imagen jugada, para no repetirla en las siguientes partidas (T-30). */
    @ColumnInfo(defaultValue = "") val imagenId: String = "",
    /** Puntos según la fórmula de SRS 3.2.3 (T-32). */
    @ColumnInfo(defaultValue = "0") val puntos: Int = 0,
    @ColumnInfo(defaultValue = "0") val pistas: Int = 0,
    /** Las partidas con fotos propias no tienen récord ni suman al ranking. */
    @ColumnInfo(defaultValue = "0") val fotoPropia: Boolean = false,
    /** Piezas en su lugar al terminar: la «mejor marca» de Contrarreloj (T-31). */
    @ColumnInfo(defaultValue = "0") val piezasEnSuLugar: Int = 0,
    /** Semilla de la mezcla y movimientos hechos: con ellos se reproduce la partida (T-79). */
    @ColumnInfo(defaultValue = "0") val semilla: Long = 0,
    @ColumnInfo(defaultValue = "") val registro: String = "",
    /** Si ya se subió al ranking (T-35): ver [co.edu.univalle.puzzle.dominio.partidas.EstadoNube]. */
    @ColumnInfo(defaultValue = "0") val nube: Int = 0
)

/** Cómo le ha ido a una foto propia: si se completó y el mejor tiempo (T-49). */
data class JugadaFoto(val imagenId: String, val completada: Boolean, val mejorMs: Long?)

/** Mejor puntaje de una dificultad (T-32). */
data class RecordDificultad(val dificultad: Int, val puntos: Int)

@Entity(tableName = "partida_en_curso")
data class PartidaGuardada(
    @PrimaryKey val cuentaId: String,
    val modo: String,
    val imagenId: String,
    val tamano: Int,
    // Casillas separadas por comas.
    val casillas: String,
    val movimientos: Int,
    val tiempoMs: Long,
    val limiteMs: Long?,
    /** Semilla de la mezcla: con ella se rehace el camino que usan las pistas (T-26, T-27). */
    @ColumnInfo(defaultValue = "0") val semilla: Long = 0,
    @ColumnInfo(defaultValue = "0") val pistas: Int = 0,
    /** Movimientos hechos, con el formato de RegistroMovimientos (T-72). */
    @ColumnInfo(defaultValue = "") val registro: String = "",
    /** Si ya se subió al ranking (T-35): ver [co.edu.univalle.puzzle.dominio.partidas.EstadoNube]. */
    @ColumnInfo(defaultValue = "0") val nube: Int = 0
) {
    /** La partida queda en pausa: el reloj vuelve a correr al reanudarla. */
    fun aPartida(): Partida = Partida(
        tablero = Tablero.desde(tamano, casillas.split(",").map { it.trim().toInt() }),
        movimientos = movimientos,
        limiteMs = limiteMs,
        acumuladoMs = tiempoMs,
        registro = RegistroMovimientos.decodificar(registro).orEmpty(),
        pistas = pistas
    )

    companion object {
        fun desde(cuentaId: String, modo: String, imagenId: String, partida: Partida, ahoraMs: Long, semilla: Long = 0) =
            PartidaGuardada(
                cuentaId = cuentaId,
                modo = modo,
                imagenId = imagenId,
                tamano = partida.tablero.tamano,
                casillas = partida.tablero.comoLista().joinToString(","),
                movimientos = partida.movimientos,
                tiempoMs = partida.tiempoMs(ahoraMs),
                limiteMs = partida.limiteMs,
                semilla = semilla,
                pistas = partida.pistas,
                registro = RegistroMovimientos.codificar(partida.registro)
            )
    }
}

@Entity(tableName = "imagenes_descargadas")
data class ImagenDescargada(
    @PrimaryKey val id: String,
    val rutaLocal: String,
    val autor: String,
    val origen: String,
    val fechaMs: Long
)

/** Logro desbloqueado por una cuenta (T-59, RF-46): uno por logro, así no se otorga dos veces. */
@Entity(tableName = "logros", primaryKeys = ["cuentaId", "logroId"])
data class LogroObtenido(
    val cuentaId: String,
    val logroId: String,
    val obtenidoEnMs: Long
)

@Entity(tableName = "fotos_propias", indices = [Index("cuentaId")])
data class FotoPropia(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val cuentaId: String,
    val rutaLocal: String,
    // null mientras la foto no se recorta.
    val rutaRecorte: String? = null,
    /** Tamaño del tablero: 3, 4 o 5 (la dificultad del puzzle, T-48). */
    val cuadricula: Int = 3,
    val fechaMs: Long,
    /** Nombre del puzzle (1 a 30 caracteres, RF-36). */
    @ColumnInfo(defaultValue = "") val nombre: String = "",
    @ColumnInfo(defaultValue = "clasico") val modo: String = "clasico",
    /** Ya se creó el puzzle con nombre y aparece en Mis fotos (T-48). */
    @ColumnInfo(defaultValue = "0") val guardado: Boolean = false,
    /** Marcado como favorito: sale en la pestaña Favoritos (T-49). */
    @ColumnInfo(defaultValue = "0") val favorito: Boolean = false
)

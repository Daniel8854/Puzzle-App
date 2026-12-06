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
    @ColumnInfo(defaultValue = "") val imagenId: String = "",
    @ColumnInfo(defaultValue = "0") val puntos: Int = 0,
    @ColumnInfo(defaultValue = "0") val pistas: Int = 0,
    @ColumnInfo(defaultValue = "0") val fotoPropia: Boolean = false,
    @ColumnInfo(defaultValue = "0") val piezasEnSuLugar: Int = 0
)

data class RecordDificultad(val dificultad: Int, val puntos: Int)

@Entity(tableName = "partida_en_curso")
data class PartidaGuardada(
    @PrimaryKey val cuentaId: String,
    val modo: String,
    val imagenId: String,
    val tamano: Int,
    val casillas: String,
    val movimientos: Int,
    val tiempoMs: Long,
    val limiteMs: Long?,
    @ColumnInfo(defaultValue = "0") val semilla: Long = 0,
    @ColumnInfo(defaultValue = "0") val pistas: Int = 0,
    @ColumnInfo(defaultValue = "") val registro: String = ""
) {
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

@Entity(tableName = "fotos_propias", indices = [Index("cuentaId")])
data class FotoPropia(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val cuentaId: String,
    val rutaLocal: String,
    val rutaRecorte: String? = null,
    val cuadricula: Int = 3,
    val fechaMs: Long
)

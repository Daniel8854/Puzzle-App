package co.edu.univalle.puzzle.datos.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

// Todas las consultas filtran por cuenta.
@Dao
interface ResultadoDao {
    @Insert
    suspend fun insertar(resultado: ResultadoLocal): Long

    @Query("SELECT * FROM resultados WHERE cuentaId = :cuentaId ORDER BY fechaMs DESC")
    fun deCuenta(cuentaId: String): Flow<List<ResultadoLocal>>

    /** Partidas sin subir de la cuenta, de la más antigua a la más reciente (T-35). */
    @Query("SELECT * FROM resultados WHERE cuentaId = :cuentaId AND nube = 0 ORDER BY fechaMs")
    suspend fun pendientes(cuentaId: String): List<ResultadoLocal>

    @Query("UPDATE resultados SET nube = :estado WHERE id = :id")
    suspend fun marcarNube(id: Long, estado: Int)

    @Query("SELECT COUNT(*) FROM resultados WHERE cuentaId = :cuentaId AND completada = 1")
    suspend fun completadas(cuentaId: String): Int

    @Query("SELECT COUNT(*) FROM resultados WHERE cuentaId = :cuentaId AND completada = 1")
    fun completadasFlujo(cuentaId: String): Flow<Int>

    /** Fecha de cada partida completada, para la racha de días (T-33). */
    @Query("SELECT fechaMs FROM resultados WHERE cuentaId = :cuentaId AND completada = 1 ORDER BY fechaMs DESC")
    fun fechasCompletadas(cuentaId: String): Flow<List<Long>>

    /** Imágenes jugadas, de la más reciente a la más antigua (T-30). */
    @Query("SELECT imagenId FROM resultados WHERE cuentaId = :cuentaId AND imagenId != '' ORDER BY fechaMs DESC LIMIT :limite")
    suspend fun imagenesRecientes(cuentaId: String, limite: Int): List<String>

    /** Récord personal: mejor puntaje en el mismo modo y dificultad, sin fotos propias (SRS 3.2.3). */
    @Query("SELECT MAX(puntos) FROM resultados WHERE cuentaId = :cuentaId AND modo = :modo AND dificultad = :dificultad AND completada = 1 AND fotoPropia = 0")
    suspend fun record(cuentaId: String, modo: String, dificultad: Int): Int?

    /** Más piezas en su lugar que logró en ese modo y dificultad (pantalla Tiempo agotado, T-31). */
    @Query("SELECT MAX(piezasEnSuLugar) FROM resultados WHERE cuentaId = :cuentaId AND modo = :modo AND dificultad = :dificultad AND fotoPropia = 0")
    suspend fun mejorMarca(cuentaId: String, modo: String, dificultad: Int): Int?

    /** Partidas con fotos propias: si cada una se completó y su mejor tiempo (Mis fotos, T-49). */
    @Query("SELECT imagenId, MAX(completada) AS completada, MIN(CASE WHEN completada = 1 THEN tiempoMs END) AS mejorMs FROM resultados WHERE cuentaId = :cuentaId AND fotoPropia = 1 GROUP BY imagenId")
    fun jugadasConFotos(cuentaId: String): Flow<List<JugadaFoto>>

    /** Mejor puntaje de cada dificultad entre Clásico y Contrarreloj, para Inicio. */
    @Query("SELECT dificultad, MAX(puntos) AS puntos FROM resultados WHERE cuentaId = :cuentaId AND completada = 1 AND fotoPropia = 0 GROUP BY dificultad")
    fun recordsFlujo(cuentaId: String): Flow<List<RecordDificultad>>

    /** Mejor puntaje en el puzzle de una [semilla]: el del reto semanal. null si no lo ha completado. */
    @Query("SELECT MAX(puntos) FROM resultados WHERE cuentaId = :cuentaId AND semilla = :semilla AND dificultad = :dificultad AND completada = 1")
    fun mejorDeSemilla(cuentaId: String, semilla: Long, dificultad: Int): Flow<Int?>

    @Query("DELETE FROM resultados WHERE cuentaId = :cuentaId")
    suspend fun borrarDeCuenta(cuentaId: String)
}

@Dao
interface PartidaGuardadaDao {
    @Upsert
    suspend fun guardar(partida: PartidaGuardada)

    @Query("SELECT * FROM partida_en_curso WHERE cuentaId = :cuentaId")
    suspend fun deCuenta(cuentaId: String): PartidaGuardada?

    @Query("SELECT * FROM partida_en_curso WHERE cuentaId = :cuentaId")
    fun deCuentaFlujo(cuentaId: String): Flow<PartidaGuardada?>

    @Query("DELETE FROM partida_en_curso WHERE cuentaId = :cuentaId")
    suspend fun borrar(cuentaId: String)
}

@Dao
interface ImagenDescargadaDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun guardar(imagen: ImagenDescargada)

    @Query("SELECT * FROM imagenes_descargadas ORDER BY fechaMs DESC")
    fun todas(): Flow<List<ImagenDescargada>>

    @Query("SELECT * FROM imagenes_descargadas WHERE id = :id")
    suspend fun porId(id: String): ImagenDescargada?
}

@Dao
interface LogroDao {
    /** -1 si ya lo tenía. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertar(logro: LogroObtenido): Long

    @Query("SELECT * FROM logros WHERE cuentaId = :cuentaId ORDER BY obtenidoEnMs")
    fun deCuenta(cuentaId: String): Flow<List<LogroObtenido>>

    @Query("DELETE FROM logros WHERE cuentaId = :cuentaId")
    suspend fun borrarDeCuenta(cuentaId: String)
}

@Dao
interface FotoPropiaDao {
    @Insert
    suspend fun insertar(foto: FotoPropia): Long

    @Upsert
    suspend fun actualizar(foto: FotoPropia)

    @Query("SELECT * FROM fotos_propias WHERE cuentaId = :cuentaId ORDER BY fechaMs DESC")
    fun deCuenta(cuentaId: String): Flow<List<FotoPropia>>

    @Query("SELECT * FROM fotos_propias WHERE id = :id AND cuentaId = :cuentaId")
    suspend fun porId(id: Long, cuentaId: String): FotoPropia?

    @Query("DELETE FROM fotos_propias WHERE id = :id AND cuentaId = :cuentaId")
    suspend fun borrar(id: Long, cuentaId: String)

    @Query("DELETE FROM fotos_propias WHERE cuentaId = :cuentaId")
    suspend fun borrarDeCuenta(cuentaId: String)
}

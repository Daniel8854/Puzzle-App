package co.edu.univalle.puzzle.datos.local

import android.content.Context
import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [ResultadoLocal::class, PartidaGuardada::class, ImagenDescargada::class, FotoPropia::class, LogroObtenido::class],
    version = 10,
    exportSchema = true,
    // Cada versión nueva agrega columnas con valor por defecto: Room migra sola sin borrar datos.
    autoMigrations = [
        AutoMigration(from = 1, to = 2),
        AutoMigration(from = 2, to = 3),
        AutoMigration(from = 3, to = 4),
        AutoMigration(from = 4, to = 5),
        AutoMigration(from = 5, to = 6),
        AutoMigration(from = 6, to = 7),
        AutoMigration(from = 7, to = 8),
        AutoMigration(from = 8, to = 9),
        // T-59: tabla de logros.
        AutoMigration(from = 9, to = 10)
    ]
)
abstract class BaseDatosPuzzle : RoomDatabase() {
    abstract fun resultados(): ResultadoDao
    abstract fun partidas(): PartidaGuardadaDao
    abstract fun imagenes(): ImagenDescargadaDao
    abstract fun fotos(): FotoPropiaDao
    abstract fun logros(): LogroDao

    companion object {
        @Volatile private var instancia: BaseDatosPuzzle? = null

        fun obtener(context: Context): BaseDatosPuzzle =
            instancia ?: synchronized(this) {
                instancia ?: Room.databaseBuilder(context.applicationContext, BaseDatosPuzzle::class.java, "puzzle.db")
                    .build()
                    .also { instancia = it }
            }
    }
}

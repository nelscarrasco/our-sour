package com.example.oursour.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.oursour.dao.DespensaDao
import com.example.oursour.dao.FrecuenteDao
import com.example.oursour.dao.IngredienteDao
import com.example.oursour.dao.SesionDao
import com.example.oursour.model.Despensa
import com.example.oursour.model.Frecuente
import com.example.oursour.model.Ingrediente
import com.example.oursour.model.Sesion

@Database(
    entities = [Ingrediente::class, Despensa::class, Sesion::class, Frecuente::class],
    // version 3: la columna basico de la version 2 se quito
    // version 4: se agrego la tabla frecuente
    version = 4,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun ingredienteDao(): IngredienteDao
    abstract fun despensaDao(): DespensaDao
    abstract fun sesionDao(): SesionDao
    abstract fun frecuenteDao(): FrecuenteDao

    companion object {
        // una sola instancia de la base para toda la app
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "oursour_database"
                )
                    // al cambiar la version se borra y se vuelve a crear la base: solo guarda un cache,
                    // la despensa y la sesion, que se recuperan al volver a iniciar sesion
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}

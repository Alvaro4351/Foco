package com.pamn.foco.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

/**
 * Base de datos local de la app.
 *
 * Patrón Singleton: abrir una base de datos es costoso y tener varias
 * instancias a la vez puede dar problemas, así que solo se crea una.
 *
 * Al cambiar el esquema hay que subir [version] y añadir una Migration
 * para no perder los datos de los usuarios (exportSchema guarda cada
 * versión del esquema en app/schemas/).
 */
@Database(
    entities = [TaskEntity::class],
    version = 1,
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {

    abstract fun taskDao(): TaskDao

    companion object {
        private const val DATABASE_NAME = "foco.db"

        @Volatile
        private var instance: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    DATABASE_NAME,
                ).build().also { instance = it }
            }
    }
}

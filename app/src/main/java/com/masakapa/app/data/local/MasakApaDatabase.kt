package com.masakapa.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.masakapa.app.data.local.dao.PantryDao
import com.masakapa.app.data.local.dao.RecipeDao
import com.masakapa.app.data.local.dao.UserDao
import com.masakapa.app.data.local.entity.PantryIngredientEntity
import com.masakapa.app.data.local.entity.RecipeEntity
import com.masakapa.app.data.local.entity.UserEntity

@Database(
    entities = [
        UserEntity::class,
        RecipeEntity::class,
        PantryIngredientEntity::class
    ],
    version = 2,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class MasakApaDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
    abstract fun recipeDao(): RecipeDao
    abstract fun pantryDao(): PantryDao

    companion object {
        @Volatile
        private var INSTANCE: MasakApaDatabase? = null

        fun getInstance(context: Context): MasakApaDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    MasakApaDatabase::class.java,
                    "masak_apa.db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

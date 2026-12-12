package com.masakapa.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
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
    version = 3,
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

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE recipes ADD COLUMN youtubeUrl TEXT NOT NULL DEFAULT ''")
            }
        }

        fun getInstance(context: Context): MasakApaDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    MasakApaDatabase::class.java,
                    "masak_apa.db"
                )
                    .addMigrations(MIGRATION_2_3)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

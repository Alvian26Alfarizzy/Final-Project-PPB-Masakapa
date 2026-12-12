package com.masakapa.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.masakapa.app.data.local.entity.RecipeEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface RecipeDao {
    @Query("SELECT * FROM recipes ORDER BY id DESC")
    fun observeAll(): Flow<List<RecipeEntity>>

    @Query("SELECT * FROM recipes WHERE isSaved = 1 ORDER BY id DESC")
    fun observeSaved(): Flow<List<RecipeEntity>>

    @Query("SELECT * FROM recipes WHERE authorId = :userId ORDER BY id DESC")
    fun observeByAuthor(userId: Int): Flow<List<RecipeEntity>>

    @Query("SELECT * FROM recipes WHERE id = :id LIMIT 1")
    fun observeById(id: Int): Flow<RecipeEntity?>

    @Query("SELECT * FROM recipes WHERE id = :id LIMIT 1")
    suspend fun getById(id: Int): RecipeEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(recipe: RecipeEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(recipes: List<RecipeEntity>)

    @Update
    suspend fun update(recipe: RecipeEntity)

    @Query("UPDATE recipes SET isSaved = :isSaved WHERE id = :id")
    suspend fun updateSavedStatus(id: Int, isSaved: Boolean)

    @Query("UPDATE recipes SET cookedCount = cookedCount + 1 WHERE id = :id")
    suspend fun incrementCookedCount(id: Int)

    @Query("UPDATE recipes SET authorName = :authorName WHERE authorId = :authorId")
    suspend fun updateAuthorName(authorId: Int, authorName: String)

    @Query("UPDATE recipes SET youtubeUrl = :youtubeUrl WHERE title = :title AND authorId = 0 AND youtubeUrl = ''")
    suspend fun updateSeededYoutubeUrl(title: String, youtubeUrl: String)

    @Query("DELETE FROM recipes WHERE id = :id")
    suspend fun deleteById(id: Int)

    @Query("SELECT COUNT(*) FROM recipes")
    suspend fun count(): Int
}

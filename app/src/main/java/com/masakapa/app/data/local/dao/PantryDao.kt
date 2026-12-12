package com.masakapa.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.masakapa.app.data.local.entity.PantryIngredientEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PantryDao {
    @Query("SELECT * FROM pantry_ingredients ORDER BY id DESC")
    fun observeAll(): Flow<List<PantryIngredientEntity>>

    @Query("SELECT COUNT(*) FROM pantry_ingredients WHERE isOutOfStock = 0")
    fun observeInStockCount(): Flow<Int>

    @Query("SELECT * FROM pantry_ingredients")
    suspend fun getAllSync(): List<PantryIngredientEntity>

    @Query("SELECT * FROM pantry_ingredients WHERE id = :id LIMIT 1")
    suspend fun getById(id: Int): PantryIngredientEntity?

    @Query("SELECT * FROM pantry_ingredients WHERE cloudId = :cloudId LIMIT 1")
    suspend fun getByCloudId(cloudId: String): PantryIngredientEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: PantryIngredientEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<PantryIngredientEntity>)

    @Update
    suspend fun update(item: PantryIngredientEntity)

    @Query("DELETE FROM pantry_ingredients WHERE id = :id")
    suspend fun deleteById(id: Int)

    @Query("DELETE FROM pantry_ingredients WHERE cloudId != '' AND cloudId NOT IN (:activeCloudIds)")
    suspend fun deleteMissingCloudItems(activeCloudIds: List<String>)

    @Query("DELETE FROM pantry_ingredients")
    suspend fun clearAll()

    @Query("SELECT COUNT(*) FROM pantry_ingredients")
    suspend fun count(): Int
}

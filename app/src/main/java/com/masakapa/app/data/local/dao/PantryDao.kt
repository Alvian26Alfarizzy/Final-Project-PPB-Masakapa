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

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: PantryIngredientEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<PantryIngredientEntity>)

    @Update
    suspend fun update(item: PantryIngredientEntity)

    @Query("DELETE FROM pantry_ingredients WHERE id = :id")
    suspend fun deleteById(id: Int)

    @Query("SELECT COUNT(*) FROM pantry_ingredients")
    suspend fun count(): Int
}

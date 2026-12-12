package com.masakapa.app.data.repository

import com.masakapa.app.data.local.dao.PantryDao
import com.masakapa.app.data.local.entity.PantryIngredientEntity
import kotlinx.coroutines.flow.Flow

class PantryRepository(
    private val pantryDao: PantryDao
) {
    fun observeAllPantry(): Flow<List<PantryIngredientEntity>> = pantryDao.observeAll()

    fun observeInStockCount(): Flow<Int> = pantryDao.observeInStockCount()

    suspend fun addIngredient(item: PantryIngredientEntity): Long = pantryDao.insert(item)

    suspend fun updateIngredient(item: PantryIngredientEntity) = pantryDao.update(item)

    suspend fun deleteIngredient(id: Int) = pantryDao.deleteById(id)
}

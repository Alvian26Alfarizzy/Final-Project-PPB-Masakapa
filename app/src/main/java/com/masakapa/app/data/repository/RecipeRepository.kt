package com.masakapa.app.data.repository

import com.masakapa.app.data.local.dao.RecipeDao
import com.masakapa.app.data.local.entity.RecipeEntity
import kotlinx.coroutines.flow.Flow

class RecipeRepository(
    private val recipeDao: RecipeDao
) {
    fun observeAllRecipes(): Flow<List<RecipeEntity>> = recipeDao.observeAll()

    fun observeSavedRecipes(): Flow<List<RecipeEntity>> = recipeDao.observeSaved()

    fun observeRecipeById(id: Int): Flow<RecipeEntity?> = recipeDao.observeById(id)

    suspend fun getRecipeById(id: Int): RecipeEntity? = recipeDao.getById(id)

    suspend fun toggleBookmark(id: Int, currentlySaved: Boolean) {
        recipeDao.updateSavedStatus(id = id, isSaved = !currentlySaved)
    }

    suspend fun saveRecipe(recipe: RecipeEntity): Long = recipeDao.insert(recipe)

    suspend fun updateRecipe(recipe: RecipeEntity) = recipeDao.update(recipe)

    suspend fun deleteRecipe(id: Int) = recipeDao.deleteById(id)
}

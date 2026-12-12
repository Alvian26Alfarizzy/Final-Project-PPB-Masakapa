package com.masakapa.app

import com.masakapa.app.data.local.RecipeJsonConverter
import com.masakapa.app.data.local.entity.PantryIngredientEntity
import com.masakapa.app.data.model.CookingStep
import com.masakapa.app.data.model.IngredientMatcher
import com.masakapa.app.data.model.RecipeIngredient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class IngredientMatcherTest {

    @Test
    fun matchRecipe_countsOnlyInStockIngredients() {
        val recipeIngredients = listOf(
            RecipeIngredient("Kwetiau Beras", "225", "g"),
            RecipeIngredient("Udang Windu", "340", "g"),
            RecipeIngredient("Saus Tomat", "2", "sdm"),
            RecipeIngredient("Telur Ayam", "2", "btr")
        )
        val pantry = listOf(
            PantryIngredientEntity(1, "Kwetiau Beras", "8 ons", "Bahan Pokok", isOutOfStock = false),
            PantryIngredientEntity(2, "Udang Windu", "12 ons", "Protein", isOutOfStock = false),
            PantryIngredientEntity(3, "Saus Tomat", "2 sdm", "Bumbu & Saus", isOutOfStock = true)
        )

        val result = IngredientMatcher.matchRecipe(recipeIngredients, pantry)

        assertEquals(2, result.matchedCount)
        assertEquals(4, result.totalCount)
        assertTrue(result.matchedIngredientNames.contains("Kwetiau Beras"))
        assertTrue(result.matchedIngredientNames.contains("Udang Windu"))
    }

    @Test
    fun jsonConverter_roundTripsIngredientsAndSteps() {
        val ingredients = listOf(
            RecipeIngredient("Tepung Soba", "1,5", "gelas", "Taburan", "soba")
        )
        val steps = listOf(
            CookingStep(1, "Sangrai", "Sangrai tepung soba hingga harum.", 90, listOf("Tepung Soba"))
        )

        val ingJson = RecipeJsonConverter.toIngredientsJson(ingredients)
        val stepJson = RecipeJsonConverter.toStepsJson(steps)

        assertEquals(ingredients, RecipeJsonConverter.fromIngredientsJson(ingJson))
        assertEquals(steps, RecipeJsonConverter.fromStepsJson(stepJson))
    }
}

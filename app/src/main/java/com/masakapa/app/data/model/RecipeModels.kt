package com.masakapa.app.data.model

import com.masakapa.app.data.local.entity.PantryIngredientEntity
import com.masakapa.app.data.local.entity.RecipeEntity
import java.security.MessageDigest

/**
 * Represents a single ingredient item inside a recipe's ingredients JSON list.
 */
data class RecipeIngredient(
    val name: String,
    val quantity: String,
    val unit: String,
    val note: String = "",
    val iconType: String = ""
) {
    fun formattedAmount(): String {
        val qty = quantity.trim()
        val u = unit.trim()
        return when {
            qty.isEmpty() && u.isEmpty() -> ""
            u.isEmpty() -> qty
            qty.isEmpty() -> u
            else -> "$qty $u"
        }
    }
}

/**
 * Represents a single step inside a recipe's cooking steps JSON list.
 */
data class CookingStep(
    val stepNumber: Int,
    val title: String,
    val instruction: String,
    val durationSeconds: Int,
    val stepIngredients: List<String> = emptyList()
)

/**
 * Summary of how many recipe ingredients match the user's currently in-stock pantry.
 */
data class RecipeMatchInfo(
    val matchedCount: Int,
    val totalCount: Int,
    val matchedIngredientNames: Set<String>
)

/**
 * Domain model combining a [RecipeEntity] with its parsed ingredients, steps, and live pantry match info.
 */
data class RecipeWithMatch(
    val recipe: RecipeEntity,
    val ingredients: List<RecipeIngredient>,
    val steps: List<CookingStep>,
    val matchInfo: RecipeMatchInfo
)

/**
 * Matches recipe ingredients against active (in-stock) pantry ingredients.
 */
object IngredientMatcher {
    fun normalize(value: String): String {
        return value
            .trim()
            .lowercase()
            .replace(Regex("\\s+"), " ")
    }

    fun matchRecipe(
        ingredients: List<RecipeIngredient>,
        pantryItems: List<PantryIngredientEntity>
    ): RecipeMatchInfo {
        val inStockNames = pantryItems
            .filter { !it.isOutOfStock }
            .map { normalize(it.name) }
            .filter { it.isNotEmpty() }

        val matched = mutableSetOf<String>()
        for (ingredient in ingredients) {
            val target = normalize(ingredient.name)
            if (target.isEmpty()) continue
            val isMatched = inStockNames.any { pantryName ->
                pantryName == target ||
                    (pantryName.length >= 3 && target.contains(pantryName)) ||
                    (target.length >= 3 && pantryName.contains(target))
            }
            if (isMatched) {
                matched.add(ingredient.name)
            }
        }

        return RecipeMatchInfo(
            matchedCount = matched.size,
            totalCount = ingredients.size,
            matchedIngredientNames = matched
        )
    }
}

/**
 * SHA-256 password hashing utility for local user authentication.
 */
object PasswordHasher {
    private const val APP_PEPPER = "MasakApa_LocalAuth_Salt_v1"

    fun hash(plainPassword: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val bytes = digest.digest("$APP_PEPPER:$plainPassword".toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun verify(plainPassword: String, storedHash: String): Boolean {
        return hash(plainPassword) == storedHash
    }
}

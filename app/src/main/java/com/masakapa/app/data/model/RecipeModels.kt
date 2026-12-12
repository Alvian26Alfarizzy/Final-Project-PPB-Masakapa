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
    val iconType: String = "",
    val imageUri: String = ""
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
 * Supports optional local photo/video attachment and YouTube reference URL.
 */
data class CookingStep(
    val stepNumber: Int,
    val title: String,
    val instruction: String,
    val durationSeconds: Int,
    val stepIngredients: List<String> = emptyList(),
    val mediaUri: String = "",
    val mediaType: String = "", // "image", "video", or ""
    val youtubeUrl: String = ""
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
 * Domain model combining a [RecipeEntity] with its parsed ingredients, steps, tags, and live pantry match info.
 */
data class RecipeWithMatch(
    val recipe: RecipeEntity,
    val ingredients: List<RecipeIngredient>,
    val steps: List<CookingStep>,
    val tags: List<String>,
    val matchInfo: RecipeMatchInfo
)

/**
 * Extracts YouTube video IDs and thumbnail URLs from common YouTube URL formats.
 */
object YouTubeUtils {
    private val patterns = listOf(
        Regex("(?:youtube\\.com/watch\\?(?:[^#\\s]*&)?v=|youtu\\.be/|youtube\\.com/(?:shorts|embed|live)/)([A-Za-z0-9_-]{11})")
    )

    fun extractVideoId(url: String): String? {
        val trimmed = url.trim()
        if (trimmed.isEmpty()) return null
        for (pattern in patterns) {
            val match = pattern.find(trimmed)
            if (match != null && match.groupValues.size > 1) {
                return match.groupValues[1]
            }
        }
        return null
    }

    fun isValidYouTubeUrl(url: String): Boolean {
        val trimmed = url.trim()
        if (trimmed.isEmpty()) return true
        return extractVideoId(trimmed) != null
    }

    fun thumbnailUrl(url: String): String? {
        val id = extractVideoId(url) ?: return null
        return "https://img.youtube.com/vi/$id/hqdefault.jpg"
    }

    fun embedUrl(videoId: String, origin: String): String =
        "https://www.youtube.com/embed/$videoId?playsinline=1&rel=0&modestbranding=1&fs=0&origin=$origin"
}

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

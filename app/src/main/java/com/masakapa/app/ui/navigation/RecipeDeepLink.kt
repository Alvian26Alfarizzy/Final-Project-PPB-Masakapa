package com.masakapa.app.ui.navigation

import android.net.Uri
import com.masakapa.app.data.local.entity.RecipeEntity

/**
 * Builds and parses MasakApa recipe share deep links:
 * - Web/clickable format: https://masakapa.app/recipe/{cloudId}
 * - Custom scheme format: masakapa://recipe/{cloudId}
 */
object RecipeDeepLink {
    const val SHARE_HOST = "masakapa.app"
    const val CUSTOM_SCHEME = "masakapa"
    const val RECIPE_PATH_SEGMENT = "recipe"

    fun buildRecipeKey(recipe: RecipeEntity): String {
        return recipe.cloudId.ifBlank { "local-${recipe.id}" }
    }

    fun buildShareUrl(recipe: RecipeEntity): String {
        return "https://$SHARE_HOST/$RECIPE_PATH_SEGMENT/${buildRecipeKey(recipe)}"
    }

    fun buildShareMessage(recipe: RecipeEntity): String {
        return "Lihat resep ${recipe.title} di MasakApa:\n${buildShareUrl(recipe)}"
    }

    fun parseRecipeKey(uri: Uri?): String? {
        if (uri == null) return null
        return parseRecipeKeyFromString(uri.toString())
    }

    fun parseRecipeKeyFromString(rawUrl: String?): String? {
        val trimmed = rawUrl?.trim().orEmpty()
        if (trimmed.isEmpty()) return null

        val clean = trimmed.substringBefore('?').substringBefore('#').trimEnd('/')
        val httpsPrefix = "https://$SHARE_HOST/$RECIPE_PATH_SEGMENT/"
        val httpPrefix = "http://$SHARE_HOST/$RECIPE_PATH_SEGMENT/"
        val customPrefix = "$CUSTOM_SCHEME://$RECIPE_PATH_SEGMENT/"

        val key = when {
            clean.startsWith(httpsPrefix, ignoreCase = true) -> clean.substring(httpsPrefix.length)
            clean.startsWith(httpPrefix, ignoreCase = true) -> clean.substring(httpPrefix.length)
            clean.startsWith(customPrefix, ignoreCase = true) -> clean.substring(customPrefix.length)
            else -> return null
        }

        val firstSegment = key.substringBefore('/').trim()
        return firstSegment.takeIf { it.isNotEmpty() }
    }
}

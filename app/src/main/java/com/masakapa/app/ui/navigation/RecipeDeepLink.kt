package com.masakapa.app.ui.navigation

import android.net.Uri
import com.masakapa.app.data.local.entity.RecipeEntity

/**
 * Builds and parses MasakApa recipe share deep links:
 * - Clickable web fallback + auto-open link (GitHub Pages):
 *   https://alvian26alfarizzy.github.io/Final-Project-PPB-Masakapa/?recipe={cloudId}
 * - Direct custom scheme link:
 *   masakapa://recipe/{cloudId}
 * - Legacy web link format:
 *   https://masakapa.app/recipe/{cloudId}
 */
object RecipeDeepLink {
    const val GITHUB_PAGES_BASE_URL =
        "https://alvian26alfarizzy.github.io/Final-Project-PPB-Masakapa/"
    const val LEGACY_HOST = "masakapa.app"
    const val CUSTOM_SCHEME = "masakapa"
    const val RECIPE_PATH_SEGMENT = "recipe"
    const val QUERY_RECIPE = "recipe"

    fun buildRecipeKey(recipe: RecipeEntity): String {
        return recipe.cloudId.ifBlank { "local-${recipe.id}" }
    }

    fun buildShareUrl(recipe: RecipeEntity): String {
        return "${GITHUB_PAGES_BASE_URL}?$QUERY_RECIPE=${buildRecipeKey(recipe)}"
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

        val withoutFragment = trimmed.substringBefore('#')
        val basePart = withoutFragment.substringBefore('?').trimEnd('/')
        val queryPart = withoutFragment.substringAfter('?', "")

        // 1) GitHub Pages format: https://alvian26alfarizzy.github.io/Final-Project-PPB-Masakapa/?recipe=<key>
        if (basePart.startsWith(GITHUB_PAGES_BASE_URL.trimEnd('/'), ignoreCase = true) && queryPart.isNotEmpty()) {
            val recipeParam = queryPart.split('&')
                .mapNotNull { pair ->
                    val idx = pair.indexOf('=')
                    if (idx <= 0) null
                    else pair.substring(0, idx) to pair.substring(idx + 1)
                }
                .firstOrNull { (k, _) -> k.equals(QUERY_RECIPE, ignoreCase = true) }
                ?.second
                ?.trim()
            if (!recipeParam.isNullOrEmpty()) return recipeParam
        }

        // 2) Custom scheme or legacy host path format
        val httpsPrefix = "https://$LEGACY_HOST/$RECIPE_PATH_SEGMENT/"
        val httpPrefix = "http://$LEGACY_HOST/$RECIPE_PATH_SEGMENT/"
        val customPrefix = "$CUSTOM_SCHEME://$RECIPE_PATH_SEGMENT/"

        val key = when {
            basePart.startsWith(httpsPrefix, ignoreCase = true) -> basePart.substring(httpsPrefix.length)
            basePart.startsWith(httpPrefix, ignoreCase = true) -> basePart.substring(httpPrefix.length)
            basePart.startsWith(customPrefix, ignoreCase = true) -> basePart.substring(customPrefix.length)
            else -> return null
        }

        val firstSegment = key.substringBefore('/').trim()
        return firstSegment.takeIf { it.isNotEmpty() }
    }
}

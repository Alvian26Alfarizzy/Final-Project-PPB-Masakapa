package com.masakapa.app

import com.masakapa.app.data.local.RecipeJsonConverter
import com.masakapa.app.data.local.entity.PantryIngredientEntity
import com.masakapa.app.data.local.entity.RecipeEntity
import com.masakapa.app.data.model.CookingStep
import com.masakapa.app.data.model.IngredientMatcher
import com.masakapa.app.data.model.RecipeIngredient
import com.masakapa.app.data.model.YouTubeUtils
import com.masakapa.app.data.preferences.UserSession
import com.masakapa.app.ui.navigation.RecipeDeepLink
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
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
    fun jsonConverter_roundTripsIngredientsStepsMediaAndTags() {
        val ingredients = listOf(
            RecipeIngredient("Tepung Soba", "1,5", "gelas", "Taburan", "soba", "file:///tmp/soba.jpg")
        )
        val steps = listOf(
            CookingStep(
                stepNumber = 1,
                title = "Sangrai",
                instruction = "Sangrai tepung soba hingga harum.",
                durationSeconds = 90,
                stepIngredients = listOf("Tepung Soba"),
                mediaUri = "file:///tmp/step1.mp4",
                mediaType = "video"
            )
        )
        val tags = listOf("Bebas Gluten", "Mudah")

        val ingJson = RecipeJsonConverter.toIngredientsJson(ingredients)
        val stepJson = RecipeJsonConverter.toStepsJson(steps)
        val tagsJson = RecipeJsonConverter.toTagsJson(tags)

        assertEquals(ingredients, RecipeJsonConverter.fromIngredientsJson(ingJson))
        assertEquals(steps, RecipeJsonConverter.fromStepsJson(stepJson))
        assertEquals(tags, RecipeJsonConverter.fromTagsJson(tagsJson))
    }

    @Test
    fun youTubeUtils_extractsIdAndValidatesUrls() {
        assertEquals("b7YnoRFuZ9o", YouTubeUtils.extractVideoId("https://www.youtube.com/watch?v=b7YnoRFuZ9o"))
        assertEquals("b7YnoRFuZ9o", YouTubeUtils.extractVideoId("https://www.youtube.com/watch?si=xyz&v=b7YnoRFuZ9o&t=15s"))
        assertEquals("b7YnoRFuZ9o", YouTubeUtils.extractVideoId("https://youtu.be/b7YnoRFuZ9o?si=abc"))
        assertEquals("b7YnoRFuZ9o", YouTubeUtils.extractVideoId("https://youtube.com/shorts/b7YnoRFuZ9o"))
        assertEquals("b7YnoRFuZ9o", YouTubeUtils.extractVideoId("https://www.youtube.com/embed/b7YnoRFuZ9o"))
        assertNull(YouTubeUtils.extractVideoId("https://example.com/video.mp4"))

        assertTrue(YouTubeUtils.isValidYouTubeUrl(""))
        assertTrue(YouTubeUtils.isValidYouTubeUrl("https://www.youtube.com/watch?v=b7YnoRFuZ9o"))
        assertFalse(YouTubeUtils.isValidYouTubeUrl("https://www.youtube.com"))
        assertFalse(YouTubeUtils.isValidYouTubeUrl("https://vimeo.com/123456"))
    }

    @Test
    fun recipeOwnership_respectsFirebaseAuthorUidAcrossDevices() {
        val userASession = UserSession(
            userId = 1,
            fullName = "Alvian",
            email = "alvian@masakapa.id",
            firebaseUid = "uid_user_a"
        )
        val userBSession = UserSession(
            userId = 1, // Same local Room userId on a second phone, different Firebase UID
            fullName = "Budi",
            email = "budi@masakapa.id",
            firebaseUid = "uid_user_b"
        )

        val userARecipe = RecipeEntity(
            id = 10,
            title = "Nasi Goreng Spesial",
            description = "Pedas gurih",
            category = "Makan Malam",
            cookingTimeMinutes = 15,
            servings = 2,
            rating = 4.9f,
            imageUrl = "local:pad_thai",
            ingredientsJson = "[]",
            stepsJson = "[]",
            isUserCreated = true,
            authorId = 1,
            authorUid = "uid_user_a",
            cloudId = "cloud_rec_10"
        )
        val seededRecipe = userARecipe.copy(authorId = 0, authorUid = "", isUserCreated = false)

        assertTrue(userARecipe.isOwnedBy(userASession))
        assertFalse(userARecipe.isOwnedBy(userBSession))
        assertFalse(seededRecipe.isOwnedBy(userASession))
        assertFalse(userARecipe.isOwnedBy(null))
    }

    @Test
    fun recipeDeepLink_buildsAndParsesShareUrls() {
        val recipe = RecipeEntity(
            id = 7,
            title = "Pad Thai Udang",
            description = "Lezat",
            category = "Makan Malam",
            cookingTimeMinutes = 35,
            servings = 4,
            rating = 4.8f,
            imageUrl = "local:pad_thai",
            ingredientsJson = "[]",
            stepsJson = "[]",
            cloudId = "seed_pad_thai_udang"
        )

        val shareUrl = RecipeDeepLink.buildShareUrl(recipe)
        assertEquals(
            "https://alvian26alfarizzy.github.io/Final-Project-PPB-Masakapa/?recipe=seed_pad_thai_udang",
            shareUrl
        )
        assertTrue(RecipeDeepLink.buildShareMessage(recipe).contains(shareUrl))

        assertEquals(
            "seed_pad_thai_udang",
            RecipeDeepLink.parseRecipeKeyFromString(shareUrl)
        )
        assertEquals(
            "seed_pad_thai_udang",
            RecipeDeepLink.parseRecipeKeyFromString("https://masakapa.app/recipe/seed_pad_thai_udang")
        )
        assertEquals(
            "seed_pad_thai_udang",
            RecipeDeepLink.parseRecipeKeyFromString("masakapa://recipe/seed_pad_thai_udang")
        )
        assertEquals(
            "abc123XYZ",
            RecipeDeepLink.parseRecipeKeyFromString("https://alvian26alfarizzy.github.io/Final-Project-PPB-Masakapa/?recipe=abc123XYZ&utm_source=wa")
        )
        assertNull(RecipeDeepLink.parseRecipeKeyFromString("https://example.com/recipe/abc123"))
    }
}

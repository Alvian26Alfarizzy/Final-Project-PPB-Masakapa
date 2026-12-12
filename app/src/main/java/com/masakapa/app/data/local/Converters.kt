package com.masakapa.app.data.local

import androidx.room.TypeConverter
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.masakapa.app.data.model.CookingStep
import com.masakapa.app.data.model.RecipeIngredient

/**
 * JSON serialization helper and Room TypeConverters for recipe ingredients and steps.
 */
object RecipeJsonConverter {
    private val gson = Gson()
    private val ingredientListType = object : TypeToken<List<RecipeIngredient>>() {}.type
    private val stepListType = object : TypeToken<List<CookingStep>>() {}.type

    fun toIngredientsJson(ingredients: List<RecipeIngredient>): String {
        return gson.toJson(ingredients)
    }

    fun fromIngredientsJson(json: String): List<RecipeIngredient> {
        if (json.isBlank()) return emptyList()
        return runCatching {
            gson.fromJson<List<RecipeIngredient>>(json, ingredientListType) ?: emptyList()
        }.getOrDefault(emptyList())
    }

    fun toStepsJson(steps: List<CookingStep>): String {
        return gson.toJson(steps)
    }

    fun fromStepsJson(json: String): List<CookingStep> {
        if (json.isBlank()) return emptyList()
        return runCatching {
            gson.fromJson<List<CookingStep>>(json, stepListType) ?: emptyList()
        }.getOrDefault(emptyList())
    }
}

class Converters {
    @TypeConverter
    fun fromIngredientList(value: List<RecipeIngredient>): String =
        RecipeJsonConverter.toIngredientsJson(value)

    @TypeConverter
    fun toIngredientList(value: String): List<RecipeIngredient> =
        RecipeJsonConverter.fromIngredientsJson(value)

    @TypeConverter
    fun fromStepList(value: List<CookingStep>): String =
        RecipeJsonConverter.toStepsJson(value)

    @TypeConverter
    fun toStepList(value: String): List<CookingStep> =
        RecipeJsonConverter.fromStepsJson(value)
}

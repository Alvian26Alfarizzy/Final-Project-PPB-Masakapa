package com.masakapa.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "recipes")
data class RecipeEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val title: String,
    val description: String,
    val category: String,
    val cookingTimeMinutes: Int,
    val servings: Int,
    val rating: Float,
    val imageUrl: String,
    val ingredientsJson: String,
    val stepsJson: String,
    val isSaved: Boolean = false,
    val isUserCreated: Boolean = false,
    val authorId: Int = 0, // 0 = community chef / seeded recipe; > 0 = owner UserEntity.id
    val authorName: String = "Chef MasakApa",
    val tagsJson: String = "[]",
    val cookedCount: Int = 1,
    val youtubeUrl: String = ""
)

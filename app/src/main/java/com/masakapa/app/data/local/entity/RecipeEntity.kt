package com.masakapa.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.masakapa.app.data.preferences.UserSession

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
    val authorId: Int = 0, // 0 = community chef / seeded recipe; > 0 = local owner UserEntity.id
    val authorName: String = "Chef MasakApa",
    val tagsJson: String = "[]",
    val cookedCount: Int = 1,
    val youtubeUrl: String = "",
    val cloudId: String = "",
    val authorUid: String = ""
) {
    fun isOwnedBy(session: UserSession?): Boolean {
        if (session == null) return false
        if (authorUid.isNotBlank() && session.firebaseUid.isNotBlank()) {
            return authorUid == session.firebaseUid
        }
        return authorUid.isBlank() && authorId != 0 && authorId == session.userId
    }
}

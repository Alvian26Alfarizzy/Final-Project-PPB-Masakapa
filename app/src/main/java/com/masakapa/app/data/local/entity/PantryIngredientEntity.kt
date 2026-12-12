package com.masakapa.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "pantry_ingredients")
data class PantryIngredientEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val name: String,
    val quantity: String,
    val category: String,
    val isOutOfStock: Boolean = false,
    val iconType: String = "default",
    val cloudId: String = ""
)

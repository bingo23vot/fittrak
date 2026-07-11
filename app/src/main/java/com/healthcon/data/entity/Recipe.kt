package com.healthcon.data.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Recipe for a FoodItem. 1:1 with FoodItem; primary key matches food_item.id.
 */
@Entity(
    tableName = "recipe",
    foreignKeys = [ForeignKey(
        entity = FoodItem::class,
        parentColumns = ["id"],
        childColumns = ["food_item_id"],
        onDelete = ForeignKey.CASCADE,
    )],
    indices = [Index("food_item_id", unique = true)],
)
data class Recipe(
    @PrimaryKey val id: Int,
    val food_item_id: Int,
    val difficulty: String,             // Easy | Medium | Hard
    val prepTimeMin: Int,
    val cookTimeMin: Int,
    val servings: Int,
    val servingLabel: String,           // "3 idlis each", "1 katori"
    val imageAsset: String? = null,
)

@Entity(
    tableName = "recipe_ingredient",
    foreignKeys = [ForeignKey(
        entity = Recipe::class,
        parentColumns = ["id"],
        childColumns = ["recipe_id"],
        onDelete = ForeignKey.CASCADE,
    )],
    indices = [Index("recipe_id")],
)
data class RecipeIngredient(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val recipe_id: Int,
    val position: Int,
    val name: String,
    val quantity: String,
)

@Entity(
    tableName = "recipe_step",
    foreignKeys = [ForeignKey(
        entity = Recipe::class,
        parentColumns = ["id"],
        childColumns = ["recipe_id"],
        onDelete = ForeignKey.CASCADE,
    )],
    indices = [Index("recipe_id")],
)
data class RecipeStep(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val recipe_id: Int,
    val position: Int,
    val instruction: String,
)

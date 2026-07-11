package com.healthcon.seed

import kotlinx.serialization.Serializable

// Mirror of app/.../data/seed/SeedDto.kt — kept in sync by hand. Both must match for
// SeedLoader to decode what SeedParser writes.

@Serializable
data class SeedFoodItem(
    val id: Int,
    val name: String,
    val category: String,
    val cuisine: String,
    val diet: String,
    val unitType: String,
    val standardServingLabel: String,
    val standardServingGrams: Float,
    val kcal: Float,
    val proteinG: Float,
    val carbsG: Float,
    val fatG: Float,
    val fiberG: Float,
    val ironMg: Float? = null,
    val calciumMg: Float? = null,
    val vitAUg: Float? = null,
    val vitCMg: Float? = null,
    val vitDUg: Float? = null,
    val vitB12Ug: Float? = null,
    val folateUg: Float? = null,
    val zincMg: Float? = null,
    val potassiumMg: Float? = null,
    val sodiumMg: Float? = null,
    val allergens: String = "None",
    val aliases: String = "",
)

@Serializable
data class SeedIngredient(val name: String, val quantity: String)

@Serializable
data class SeedRecipe(
    val foodItemId: Int,
    val difficulty: String,
    val prepTimeMin: Int,
    val cookTimeMin: Int,
    val servings: Int,
    val servingLabel: String,
    val imageAsset: String? = null,
    val ingredients: List<SeedIngredient> = emptyList(),
    val steps: List<String> = emptyList(),
)

@Serializable
data class SeedBundle(
    val version: Int,
    val foodItems: List<SeedFoodItem>,
    val recipes: List<SeedRecipe>,
)

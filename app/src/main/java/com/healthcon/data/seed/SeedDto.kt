package com.healthcon.data.seed

import kotlinx.serialization.Serializable

/**
 * Shape of `assets/seed/seed_bundle.json`. The seed-parser tool (`tools/seed-parser`) writes this,
 * SeedLoader reads it on first launch.
 *
 * Keep additions backward-compatible (new fields nullable + @Serializable default values).
 */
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
    // Space-separated synonyms / regional names — indexed by FTS for "dahi"/"bhindi"/"okra" etc.
    val aliases: String = "",
)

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
data class SeedIngredient(val name: String, val quantity: String)

@Serializable
data class SeedBundle(
    val version: Int,
    val foodItems: List<SeedFoodItem>,
    val recipes: List<SeedRecipe>,
)

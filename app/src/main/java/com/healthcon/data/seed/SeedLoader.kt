package com.healthcon.data.seed

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.healthcon.data.dao.FoodItemDao
import com.healthcon.data.dao.RecipeDao
import com.healthcon.data.entity.FoodItem
import com.healthcon.data.entity.Recipe
import com.healthcon.data.entity.RecipeIngredient
import com.healthcon.data.entity.RecipeStep
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

private val Context.seedStore by preferencesDataStore(name = "seed_state")
private val KEY_VERSION = intPreferencesKey("seed_version")
private val KEY_RESTAURANT_VERSION = intPreferencesKey("restaurant_seed_version")
private const val RESTAURANT_BUNDLE_VERSION = 5

/**
 * Reads `assets/seed/seed_bundle.json` on first launch (or when the bundled version > installed version)
 * and populates Room. Idempotent — safe to call on every launch.
 *
 * Database is the single source of truth at runtime; the JSON is only the install/upgrade payload.
 */
@Singleton
class SeedLoader @Inject constructor(
    @ApplicationContext private val context: Context,
    private val foodItemDao: FoodItemDao,
    private val recipeDao: RecipeDao,
) {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    suspend fun loadIfNeeded() {
        loadMasterIfNeeded()
        loadRestaurantIfNeeded()
    }

    private suspend fun loadMasterIfNeeded() {
        val bundle = readBundle() ?: return
        val installed = context.seedStore.data.first()[KEY_VERSION] ?: 0
        if (installed >= bundle.version && foodItemDao.count() > 0) return

        val foodItems = bundle.foodItems.map { it.toEntity() }
        foodItemDao.upsertAll(foodItems)

        val recipes = bundle.recipes.map { it.toRecipeEntity() }
        val ingredients = bundle.recipes.flatMap { r ->
            r.ingredients.mapIndexed { idx, ing ->
                RecipeIngredient(recipe_id = r.foodItemId, position = idx, name = ing.name, quantity = ing.quantity)
            }
        }
        val steps = bundle.recipes.flatMap { r ->
            r.steps.mapIndexed { idx, step ->
                RecipeStep(recipe_id = r.foodItemId, position = idx, instruction = step)
            }
        }
        recipeDao.upsertAll(recipes, ingredients, steps)

        context.seedStore.edit { it[KEY_VERSION] = bundle.version }
    }

    private suspend fun loadRestaurantIfNeeded() {
        val installed = context.seedStore.data.first()[KEY_RESTAURANT_VERSION] ?: 0
        if (installed >= RESTAURANT_BUNDLE_VERSION) return
        val count = RestaurantSeedIngester(context, foodItemDao).ingest()
        if (count > 0) {
            context.seedStore.edit { it[KEY_RESTAURANT_VERSION] = RESTAURANT_BUNDLE_VERSION }
        }
    }

    private fun readBundle(): SeedBundle? = runCatching {
        context.assets.open("seed/seed_bundle.json").bufferedReader().use { reader ->
            json.decodeFromString(SeedBundle.serializer(), reader.readText())
        }
    }.getOrNull()
}

private fun SeedFoodItem.toEntity() = FoodItem(
    id = id, name = name, category = category, cuisine = cuisine, diet = diet,
    unitType = unitType, standardServingLabel = standardServingLabel,
    standardServingGrams = standardServingGrams,
    kcal = kcal, proteinG = proteinG, carbsG = carbsG, fatG = fatG, fiberG = fiberG,
    ironMg = ironMg, calciumMg = calciumMg, vitAUg = vitAUg, vitCMg = vitCMg, vitDUg = vitDUg,
    vitB12Ug = vitB12Ug, folateUg = folateUg, zincMg = zincMg, potassiumMg = potassiumMg, sodiumMg = sodiumMg,
    allergens = allergens, isUserCustom = false,
    aliases = aliases,
)

private fun SeedRecipe.toRecipeEntity() = Recipe(
    id = foodItemId, food_item_id = foodItemId,
    difficulty = difficulty, prepTimeMin = prepTimeMin, cookTimeMin = cookTimeMin,
    servings = servings, servingLabel = servingLabel, imageAsset = imageAsset,
)

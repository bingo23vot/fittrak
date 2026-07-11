package com.healthcon.data.repository

import com.healthcon.data.dao.RecipeDao
import com.healthcon.data.entity.Recipe
import com.healthcon.data.entity.RecipeIngredient
import com.healthcon.data.entity.RecipeStep
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RecipeRepository @Inject constructor(
    private val recipeDao: RecipeDao,
) {
    data class FullRecipe(
        val recipe: Recipe,
        val ingredients: List<RecipeIngredient>,
        val steps: List<RecipeStep>,
    )

    suspend fun byFoodItem(foodItemId: Int): FullRecipe? {
        val r = recipeDao.byFoodItem(foodItemId) ?: return null
        return FullRecipe(
            recipe = r,
            ingredients = recipeDao.ingredients(r.id),
            steps = recipeDao.steps(r.id),
        )
    }
}

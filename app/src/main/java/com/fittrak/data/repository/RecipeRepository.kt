package com.fittrak.data.repository

import com.fittrak.data.dao.RecipeDao
import com.fittrak.data.entity.Recipe
import com.fittrak.data.entity.RecipeIngredient
import com.fittrak.data.entity.RecipeStep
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

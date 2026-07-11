package com.healthcon.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.healthcon.data.entity.Recipe
import com.healthcon.data.entity.RecipeIngredient
import com.healthcon.data.entity.RecipeStep

@Dao
interface RecipeDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRecipes(recipes: List<Recipe>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertIngredients(ingredients: List<RecipeIngredient>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSteps(steps: List<RecipeStep>)

    @Query("SELECT * FROM recipe WHERE food_item_id = :foodItemId LIMIT 1")
    suspend fun byFoodItem(foodItemId: Int): Recipe?

    @Query("SELECT * FROM recipe_ingredient WHERE recipe_id = :recipeId ORDER BY position")
    suspend fun ingredients(recipeId: Int): List<RecipeIngredient>

    @Query("SELECT * FROM recipe_step WHERE recipe_id = :recipeId ORDER BY position")
    suspend fun steps(recipeId: Int): List<RecipeStep>

    @Transaction
    suspend fun upsertAll(
        recipes: List<Recipe>,
        ingredients: List<RecipeIngredient>,
        steps: List<RecipeStep>,
    ) {
        upsertRecipes(recipes)
        upsertIngredients(ingredients)
        upsertSteps(steps)
    }
}

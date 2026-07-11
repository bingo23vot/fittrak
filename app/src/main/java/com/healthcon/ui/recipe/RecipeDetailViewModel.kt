package com.healthcon.ui.recipe

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.healthcon.data.entity.FoodItem
import com.healthcon.data.entity.RecipeIngredient
import com.healthcon.data.entity.RecipeStep
import com.healthcon.data.repository.FoodLogRepository
import com.healthcon.data.repository.FoodRepository
import com.healthcon.data.repository.RecipeRepository
import com.healthcon.ui.food.log.Meal
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalTime
import javax.inject.Inject

data class RecipeDetailUi(
    val loading: Boolean = true,
    val foodItem: FoodItem? = null,
    val difficulty: String = "",
    val prepTimeMin: Int = 0,
    val cookTimeMin: Int = 0,
    val servings: Int = 0,
    val servingLabel: String = "",
    val ingredients: List<RecipeIngredient> = emptyList(),
    val steps: List<RecipeStep> = emptyList(),
    val logging: Boolean = false,
    val logged: Boolean = false,
)

@HiltViewModel
class RecipeDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val foodRepository: FoodRepository,
    private val recipeRepository: RecipeRepository,
    private val foodLogRepository: FoodLogRepository,
) : ViewModel() {

    private val foodItemId: Int = checkNotNull(savedStateHandle["foodItemId"])

    private val _ui = MutableStateFlow(RecipeDetailUi())
    val ui: StateFlow<RecipeDetailUi> = _ui.asStateFlow()

    init {
        viewModelScope.launch {
            val fi = foodRepository.byId(foodItemId)
            val full = recipeRepository.byFoodItem(foodItemId)
            _ui.update {
                it.copy(
                    loading = false,
                    foodItem = fi,
                    difficulty = full?.recipe?.difficulty.orEmpty(),
                    prepTimeMin = full?.recipe?.prepTimeMin ?: 0,
                    cookTimeMin = full?.recipe?.cookTimeMin ?: 0,
                    servings = full?.recipe?.servings ?: 0,
                    servingLabel = full?.recipe?.servingLabel.orEmpty(),
                    ingredients = full?.ingredients.orEmpty(),
                    steps = full?.steps.orEmpty(),
                )
            }
        }
    }

    fun logOneServing() {
        val fi = _ui.value.foodItem ?: return
        if (_ui.value.logging) return
        _ui.update { it.copy(logging = true) }
        viewModelScope.launch {
            foodLogRepository.log(
                foodItem = fi,
                quantityGrams = fi.standardServingGrams,
                meal = defaultMealForTimeOfDay().name,
            )
            _ui.update { it.copy(logging = false, logged = true) }
        }
    }
}

private fun defaultMealForTimeOfDay(now: LocalTime = LocalTime.now()): Meal = when (now.hour) {
    in 4..10 -> Meal.Breakfast
    in 11..14 -> Meal.Lunch
    in 15..17 -> Meal.Snacks
    in 18..22 -> Meal.Dinner
    else -> Meal.Other
}

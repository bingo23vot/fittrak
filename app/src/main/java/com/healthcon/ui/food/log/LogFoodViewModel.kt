package com.healthcon.ui.food.log

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.healthcon.data.entity.FoodItem
import com.healthcon.data.entity.FoodLog
import com.healthcon.data.repository.FoodLogRepository
import com.healthcon.data.repository.FoodRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalTime
import javax.inject.Inject
import kotlin.math.roundToInt

enum class Meal { Breakfast, Lunch, Snacks, Dinner, Other }

data class LogFormUi(
    val foodItem: FoodItem? = null,
    val existingLog: FoodLog? = null,
    val quantityText: String = "",
    val meal: Meal = Meal.Breakfast,
    val isSaving: Boolean = false,
    val savedOk: Boolean = false,
) {
    val isEdit: Boolean = existingLog != null
    val quantityValue: Float? = quantityText.toFloatOrNull()?.takeIf { it > 0f }
    val canSubmit: Boolean = foodItem != null && quantityValue != null && !isSaving

    val previewKcal: Int? = computePreview(foodItem, quantityValue) { it.kcal }
    val previewProtein: Int? = computePreview(foodItem, quantityValue) { it.proteinG }
    val previewCarbs: Int? = computePreview(foodItem, quantityValue) { it.carbsG }
    val previewFat: Int? = computePreview(foodItem, quantityValue) { it.fatG }
}

private fun computePreview(fi: FoodItem?, q: Float?, pick: (FoodItem) -> Float): Int? {
    if (fi == null || q == null) return null
    val factor = q / fi.standardServingGrams.coerceAtLeast(0.0001f)
    return (pick(fi) * factor).roundToInt()
}

@HiltViewModel
class LogFoodViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val foodRepository: FoodRepository,
    private val foodLogRepository: FoodLogRepository,
) : ViewModel() {

    private val foodItemId: Int = checkNotNull(savedStateHandle["foodItemId"])
    private val editingLogId: Long = savedStateHandle.get<Long>("logId") ?: -1L

    private val _ui = MutableStateFlow(LogFormUi(meal = defaultMealForTimeOfDay()))
    val ui: StateFlow<LogFormUi> = _ui.asStateFlow()

    init {
        viewModelScope.launch {
            val fi = foodRepository.byId(foodItemId) ?: return@launch
            val existing = if (editingLogId > 0) foodLogRepository.byId(editingLogId) else null
            _ui.update {
                it.copy(
                    foodItem = fi,
                    existingLog = existing,
                    quantityText = (existing?.quantityGrams ?: fi.standardServingGrams).roundToInt().toString(),
                    meal = existing?.meal?.let { m -> runCatching { Meal.valueOf(m) }.getOrNull() } ?: it.meal,
                )
            }
        }
    }

    fun setQuantityGrams(g: Float) = _ui.update { it.copy(quantityText = g.roundToInt().toString()) }
    fun onQuantityChange(text: String) = _ui.update { it.copy(quantityText = text.filter { c -> c.isDigit() || c == '.' }.take(6)) }
    fun setMeal(m: Meal) = _ui.update { it.copy(meal = m) }
    fun useStandardServing() = _ui.update {
        val fi = it.foodItem
        if (fi != null) it.copy(quantityText = fi.standardServingGrams.roundToInt().toString()) else it
    }

    fun submit() {
        val state = _ui.value
        val fi = state.foodItem ?: return
        val qty = state.quantityValue ?: return
        _ui.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            val existing = state.existingLog
            if (existing == null) {
                foodLogRepository.log(foodItem = fi, quantityGrams = qty, meal = state.meal.name)
            } else {
                foodLogRepository.edit(
                    existing = existing,
                    foodItem = fi,
                    quantityGrams = qty,
                    meal = state.meal.name,
                )
            }
            _ui.update { it.copy(isSaving = false, savedOk = true) }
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

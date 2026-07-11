package com.healthcon.ui.food.custom

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.healthcon.data.entity.FoodItem
import com.healthcon.data.repository.FoodRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class CustomFoodForm(
    val name: String = "",
    val category: String = "Custom",
    val cuisine: String = "Custom",
    val diet: String = "Veg",
    val servingLabel: String = "",
    val servingGramsText: String = "100",
    val kcalText: String = "",
    val proteinText: String = "",
    val carbsText: String = "",
    val fatText: String = "",
    val fiberText: String = "",
    val allergiesCsv: String = "",
    val isSaving: Boolean = false,
    val savedId: Int? = null,
) {
    val canSubmit: Boolean = !isSaving &&
        name.isNotBlank() &&
        servingGramsText.toFloatOrNull()?.let { it > 0f } == true &&
        kcalText.toFloatOrNull()?.let { it >= 0f } == true
}

@HiltViewModel
class CustomFoodViewModel @Inject constructor(
    private val foodRepository: FoodRepository,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    // Pre-filled with whatever the user typed into the search box, if they reached this screen
    // from the empty-state CTA. NavHost URL-decodes string args, so no manual decode needed.
    private val initialName: String = savedStateHandle.get<String>("name").orEmpty()

    private val _form = MutableStateFlow(CustomFoodForm(name = initialName))
    val form: StateFlow<CustomFoodForm> = _form.asStateFlow()

    fun updateName(v: String) = _form.update { it.copy(name = v) }
    fun updateServingLabel(v: String) = _form.update { it.copy(servingLabel = v) }
    fun updateServingGrams(v: String) = _form.update { it.copy(servingGramsText = numeric(v)) }
    fun updateKcal(v: String) = _form.update { it.copy(kcalText = numeric(v)) }
    fun updateProtein(v: String) = _form.update { it.copy(proteinText = numeric(v)) }
    fun updateCarbs(v: String) = _form.update { it.copy(carbsText = numeric(v)) }
    fun updateFat(v: String) = _form.update { it.copy(fatText = numeric(v)) }
    fun updateFiber(v: String) = _form.update { it.copy(fiberText = numeric(v)) }
    fun updateDiet(v: String) = _form.update { it.copy(diet = v) }
    fun updateAllergies(v: String) = _form.update { it.copy(allergiesCsv = v) }

    private fun numeric(v: String) = v.filter { it.isDigit() || it == '.' }.take(6)

    fun submit() {
        val f = _form.value
        if (!f.canSubmit) return
        _form.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            val grams = f.servingGramsText.toFloat()
            val id = foodRepository.createCustom(
                FoodItem(
                    id = 0,                                // overwritten by repository
                    name = f.name.trim(),
                    category = f.category,
                    cuisine = f.cuisine,
                    diet = f.diet,
                    unitType = "g",
                    standardServingLabel = f.servingLabel.ifBlank { "${grams.toInt()} g" },
                    standardServingGrams = grams,
                    kcal = f.kcalText.toFloatOrNull() ?: 0f,
                    proteinG = f.proteinText.toFloatOrNull() ?: 0f,
                    carbsG = f.carbsText.toFloatOrNull() ?: 0f,
                    fatG = f.fatText.toFloatOrNull() ?: 0f,
                    fiberG = f.fiberText.toFloatOrNull() ?: 0f,
                    allergens = f.allergiesCsv.ifBlank { "None" },
                    isUserCustom = true,
                )
            )
            _form.update { it.copy(isSaving = false, savedId = id) }
        }
    }
}

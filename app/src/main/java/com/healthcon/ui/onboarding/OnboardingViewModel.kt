package com.healthcon.ui.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.healthcon.data.repository.UserRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class Gender { Male, Female, Other }
enum class ActivityLevel { Sedentary, Light, Moderate, Active, VeryActive }
enum class DietPreference { Veg, NonVeg, Vegan, Eggetarian }
enum class Goal { WeightLoss, Maintenance, WeightGain, MuscleBuilding }

data class OnboardingForm(
    val name: String = "",
    val ageText: String = "",
    val gender: Gender = Gender.Male,
    val heightCmText: String = "",
    val weightKgText: String = "",
    val activityLevel: ActivityLevel = ActivityLevel.Light,
    val dietPreference: DietPreference = DietPreference.Veg,
    val allergiesCsv: String = "",
    val goal: Goal = Goal.Maintenance,
    val isSaving: Boolean = false,
    val savedOk: Boolean = false,
) {
    val nameError: String? = if (name.isBlank()) "Name is required" else null
    val ageError: String? = when (val p = ageText.toIntOrNull()) {
        null -> "Age required"
        else -> if (p !in 13..120) "Age 13–120" else null
    }
    val heightError: String? = when (val p = heightCmText.toFloatOrNull()) {
        null -> "Height required"
        else -> if (p !in 100f..230f) "Height 100–230 cm" else null
    }
    val weightError: String? = when (val p = weightKgText.toFloatOrNull()) {
        null -> "Weight required"
        else -> if (p !in 30f..250f) "Weight 30–250 kg" else null
    }
    val canSubmit: Boolean = nameError == null && ageError == null && heightError == null && weightError == null && !isSaving
}

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val userRepository: UserRepository,
) : ViewModel() {

    private val _form = MutableStateFlow(OnboardingForm())
    val form: StateFlow<OnboardingForm> = _form.asStateFlow()

    fun updateName(v: String)        = _form.update { it.copy(name = v) }
    fun updateAge(v: String)         = _form.update { it.copy(ageText = v.filter(Char::isDigit).take(3)) }
    fun updateGender(v: Gender)      = _form.update { it.copy(gender = v) }
    fun updateHeight(v: String)      = _form.update { it.copy(heightCmText = v.filter { c -> c.isDigit() || c == '.' }.take(5)) }
    fun updateWeight(v: String)      = _form.update { it.copy(weightKgText = v.filter { c -> c.isDigit() || c == '.' }.take(5)) }
    fun updateActivity(v: ActivityLevel)  = _form.update { it.copy(activityLevel = v) }
    fun updateDiet(v: DietPreference)     = _form.update { it.copy(dietPreference = v) }
    fun updateAllergies(v: String)        = _form.update { it.copy(allergiesCsv = v) }
    fun updateGoal(v: Goal)               = _form.update { it.copy(goal = v) }

    fun submit() {
        val f = _form.value
        if (!f.canSubmit) return
        _form.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            userRepository.saveProfile(
                name = f.name.trim(),
                ageYears = f.ageText.toInt(),
                gender = f.gender.name,
                heightCm = f.heightCmText.toFloat(),
                weightKg = f.weightKgText.toFloat(),
                activityLevel = f.activityLevel.name,
                dietPreference = f.dietPreference.name,
                allergies = f.allergiesCsv.trim(),
                goal = f.goal.name,
            )
            _form.update { it.copy(isSaving = false, savedOk = true) }
            // No nav-from-VM — the App-level gate switches to the main scaffold when User row appears.
        }
    }
}

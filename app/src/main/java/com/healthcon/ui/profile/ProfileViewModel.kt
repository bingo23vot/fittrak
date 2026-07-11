package com.healthcon.ui.profile

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.healthcon.data.backup.BackupRepository
import com.healthcon.data.entity.User
import com.healthcon.data.repository.UserRepository
import com.healthcon.domain.TargetCalculator
import com.healthcon.ui.onboarding.ActivityLevel
import com.healthcon.ui.onboarding.DietPreference
import com.healthcon.ui.onboarding.Gender
import com.healthcon.ui.onboarding.Goal
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ProfileForm(
    val loading: Boolean = true,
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
    val saved: Boolean = false,
    val current: User? = null,
    val backupMessage: String? = null,
) {
    val nameError: String?  = if (name.isBlank()) "Name is required" else null
    val ageError: String?   = ageText.toIntOrNull()?.let { if (it !in 13..120) "Age 13–120" else null } ?: "Age required"
    val heightError: String? = heightCmText.toFloatOrNull()?.let { if (it !in 100f..230f) "Height 100–230 cm" else null } ?: "Height required"
    val weightError: String? = weightKgText.toFloatOrNull()?.let { if (it !in 30f..250f) "Weight 30–250 kg" else null } ?: "Weight required"
    val canSubmit: Boolean = nameError == null && ageError == null && heightError == null && weightError == null && !isSaving
    val bmi: Float? = run {
        val h = heightCmText.toFloatOrNull() ?: return@run null
        val w = weightKgText.toFloatOrNull() ?: return@run null
        if (h <= 0f) null else TargetCalculator.bmi(h, w)
    }
}

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val userRepository: UserRepository,
    private val backupRepository: BackupRepository,
) : ViewModel() {

    private val _form = MutableStateFlow(ProfileForm())
    val form: StateFlow<ProfileForm> = _form.asStateFlow()

    init {
        viewModelScope.launch {
            val user = userRepository.get()
            if (user != null) {
                _form.update {
                    it.copy(
                        loading = false,
                        name = user.name,
                        ageText = user.ageYears.toString(),
                        gender = runCatching { Gender.valueOf(user.gender) }.getOrDefault(Gender.Male),
                        heightCmText = user.heightCm.toString(),
                        weightKgText = user.weightKg.toString(),
                        activityLevel = runCatching { ActivityLevel.valueOf(user.activityLevel) }.getOrDefault(ActivityLevel.Light),
                        dietPreference = runCatching { DietPreference.valueOf(user.dietPreference) }.getOrDefault(DietPreference.Veg),
                        allergiesCsv = user.allergies,
                        goal = runCatching { Goal.valueOf(user.goal) }.getOrDefault(Goal.Maintenance),
                        current = user,
                    )
                }
            } else _form.update { it.copy(loading = false) }
        }
    }

    fun updateName(v: String)        = _form.update { it.copy(name = v, saved = false) }
    fun updateAge(v: String)         = _form.update { it.copy(ageText = v.filter(Char::isDigit).take(3), saved = false) }
    fun updateGender(v: Gender)      = _form.update { it.copy(gender = v, saved = false) }
    fun updateHeight(v: String)      = _form.update { it.copy(heightCmText = v.filter { c -> c.isDigit() || c == '.' }.take(5), saved = false) }
    fun updateWeight(v: String)      = _form.update { it.copy(weightKgText = v.filter { c -> c.isDigit() || c == '.' }.take(5), saved = false) }
    fun updateActivity(v: ActivityLevel)  = _form.update { it.copy(activityLevel = v, saved = false) }
    fun updateDiet(v: DietPreference)     = _form.update { it.copy(dietPreference = v, saved = false) }
    fun updateAllergies(v: String)        = _form.update { it.copy(allergiesCsv = v, saved = false) }
    fun updateGoal(v: Goal)               = _form.update { it.copy(goal = v, saved = false) }

    fun export(uri: Uri) {
        viewModelScope.launch {
            val result = backupRepository.export(uri)
            _form.update {
                it.copy(
                    backupMessage = result.fold(
                        onSuccess = { count -> "Backed up · $count records" },
                        onFailure = { e -> "Backup failed: ${e.message}" },
                    )
                )
            }
        }
    }

    fun restore(uri: Uri) {
        viewModelScope.launch {
            val result = backupRepository.restore(uri)
            val message = result.fold(
                onSuccess = { count -> "Restored · $count records" },
                onFailure = { e -> "Restore failed: ${e.message}" },
            )
            _form.update { it.copy(backupMessage = message) }
            // Reload form from restored DB.
            val user = userRepository.get()
            if (user != null) _form.update { it.copy(current = user, name = user.name, ageText = user.ageYears.toString()) }
        }
    }

    fun clearBackupMessage() = _form.update { it.copy(backupMessage = null) }

    fun save() {
        val f = _form.value
        if (!f.canSubmit) return
        _form.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            val updated = userRepository.saveProfile(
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
            _form.update { it.copy(isSaving = false, saved = true, current = updated) }
        }
    }
}

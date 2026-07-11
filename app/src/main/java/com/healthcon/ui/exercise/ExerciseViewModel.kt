package com.healthcon.ui.exercise

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.healthcon.data.entity.ExerciseLog
import com.healthcon.data.repository.ExerciseRepository
import com.healthcon.data.repository.UserRepository
import com.healthcon.domain.ExerciseCalories
import com.healthcon.domain.ExerciseType
import com.healthcon.domain.Intensity
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

data class ExerciseFormUi(
    val type: ExerciseType = ExerciseType.Walking,
    val intensity: Intensity = Intensity.Moderate,
    val durationText: String = "30",
    val notes: String = "",
    val customName: String = "",
    val isSaving: Boolean = false,
) {
    val durationMin: Int? = durationText.toIntOrNull()?.takeIf { it in 1..600 }
    // For Custom the user must label what they did, otherwise history says nothing useful.
    private val customOk: Boolean = type != ExerciseType.Custom || customName.isNotBlank()
    val canSubmit: Boolean = durationMin != null && customOk && !isSaving
}

data class ExerciseDayUi(
    val date: LocalDate = LocalDate.now(),
    val totalKcal: Float = 0f,
    val logs: List<ExerciseLog> = emptyList(),
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ExerciseViewModel @Inject constructor(
    private val exerciseRepository: ExerciseRepository,
    private val userRepository: UserRepository,
) : ViewModel() {

    private val today = MutableStateFlow(LocalDate.now())

    private val _form = MutableStateFlow(ExerciseFormUi())
    val form: StateFlow<ExerciseFormUi> = _form.asStateFlow()

    val day: StateFlow<ExerciseDayUi> = today
        .flatMapLatest { d ->
            exerciseRepository.byDate(d).map { logs ->
                ExerciseDayUi(
                    date = d,
                    totalKcal = logs.sumOf { it.kcalBurned.toDouble() }.toFloat(),
                    logs = logs,
                )
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ExerciseDayUi())

    private val userWeight: StateFlow<Float?> = userRepository.observe()
        .map { it?.weightKg }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val previewKcal: StateFlow<Float?> = kotlinx.coroutines.flow.combine(_form, userWeight) { f, w ->
        val mins = f.durationMin ?: return@combine null
        val kg = w ?: return@combine null
        ExerciseCalories.forSession(f.type, f.intensity, mins, kg)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun selectType(t: ExerciseType) = _form.update { it.copy(type = t) }
    fun selectIntensity(i: Intensity) = _form.update { it.copy(intensity = i) }
    fun updateDuration(v: String) = _form.update { it.copy(durationText = v.filter(Char::isDigit).take(3)) }
    fun updateNotes(v: String) = _form.update { it.copy(notes = v) }
    fun updateCustomName(v: String) = _form.update { it.copy(customName = v.take(40)) }

    fun submit() {
        val f = _form.value
        val mins = f.durationMin ?: return
        val kg = userWeight.value ?: return
        if (f.type == ExerciseType.Custom && f.customName.isBlank()) return
        _form.update { it.copy(isSaving = true) }
        val kcal = ExerciseCalories.forSession(f.type, f.intensity, mins, kg)
        // Save the user-typed label for Custom (so history shows "Stair climbing" not "Custom");
        // built-in types continue to use the enum name so ExerciseType.valueOf still works.
        val typeStr = if (f.type == ExerciseType.Custom) f.customName.trim() else f.type.name
        viewModelScope.launch {
            exerciseRepository.log(
                type = typeStr,
                durationMin = mins,
                intensity = f.intensity.name,
                kcalBurned = kcal,
                notes = f.notes,
            )
            _form.update { ExerciseFormUi() }
        }
    }

    fun delete(log: ExerciseLog) {
        viewModelScope.launch { exerciseRepository.delete(log.id) }
    }

    fun edit(
        original: ExerciseLog,
        type: ExerciseType,
        intensity: Intensity,
        durationMin: Int,
        customName: String? = null,
    ) {
        val kg = userWeight.value ?: 70f
        val kcal = ExerciseCalories.forSession(type, intensity, durationMin, kg)
        val typeStr = if (type == ExerciseType.Custom) {
            customName?.trim().orEmpty().ifBlank { return }
        } else {
            type.name
        }
        viewModelScope.launch {
            exerciseRepository.update(
                original.copy(
                    type = typeStr,
                    durationMin = durationMin,
                    intensity = intensity.name,
                    kcalBurned = kcal,
                )
            )
        }
    }
}

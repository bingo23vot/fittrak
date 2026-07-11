package com.healthcon.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.healthcon.data.entity.User
import com.healthcon.data.entity.WeightLog
import com.healthcon.data.repository.ActivityRepository
import com.healthcon.data.repository.ExerciseRepository
import com.healthcon.data.repository.FoodLogRepository
import com.healthcon.data.repository.UserRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject
import kotlin.math.roundToInt

data class DashboardUi(
    val loading: Boolean = true,
    val date: LocalDate = LocalDate.now(),
    val user: User? = null,
    val kcalIn: Float = 0f,
    val proteinG: Float = 0f,
    val carbsG: Float = 0f,
    val fatG: Float = 0f,
    val steps: Int = 0,
    val distanceKm: Float = 0f,
    val activeKcal: Float = 0f,
    val exerciseKcal: Float = 0f,
    val weeklySteps: List<Pair<LocalDate, Int>> = emptyList(),
    val weightHistory: List<WeightLog> = emptyList(),
) {
    val targetKcal: Int = user?.targetKcal ?: 0
    val kcalNet: Int = (kcalIn - activeKcal - exerciseKcal).roundToInt()
}

@HiltViewModel
class DashboardViewModel @Inject constructor(
    userRepository: UserRepository,
    foodLogRepository: FoodLogRepository,
    private val activityRepository: ActivityRepository,
    exerciseRepository: ExerciseRepository,
) : ViewModel() {

    private val today = LocalDate.now()
    private val weekStart = today.minusDays(6)

    val state: StateFlow<DashboardUi> = combine(
        userRepository.observe(),
        foodLogRepository.totalsForDate(today),
        activityRepository.observeDaily(today),
        activityRepository.range(weekStart, today),
        combine(activityRepository.weightHistory(), exerciseRepository.byDate(today)) { weights, exercises ->
            weights to exercises.sumOf { it.kcalBurned.toDouble() }.toFloat()
        },
    ) { user, macros, todayActivity, weekActivity, weightsAndExerciseKcal ->
        val (weights, exerciseKcal) = weightsAndExerciseKcal
        val weeklySteps = (0..6).map { offset ->
            val d = weekStart.plusDays(offset.toLong())
            d to (weekActivity.firstOrNull { it.date == d }?.steps ?: 0)
        }
        DashboardUi(
            loading = false,
            date = today,
            user = user,
            kcalIn = macros.kcal,
            proteinG = macros.proteinG,
            carbsG = macros.carbsG,
            fatG = macros.fatG,
            steps = todayActivity?.steps ?: 0,
            distanceKm = (todayActivity?.distanceMeters ?: 0f) / 1000f,
            activeKcal = todayActivity?.activeKcal ?: 0f,
            exerciseKcal = exerciseKcal,
            weeklySteps = weeklySteps,
            weightHistory = weights.takeLast(30),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DashboardUi())

    /**
     * Records today's activity. distanceKm and activeKcal are optional — if null, they're
     * estimated from steps × the user's stored weight (or 70 kg fallback).
     */
    fun logActivity(steps: Int, distanceKm: Float?, activeKcal: Float?) {
        val weightKg = state.value.user?.weightKg ?: 70f
        viewModelScope.launch {
            activityRepository.logActivity(
                steps = steps,
                weightKg = weightKg,
                distanceMeters = distanceKm?.let { it * 1000f },
                activeKcal = activeKcal,
            )
        }
    }

    fun logWeight(kg: Float) {
        viewModelScope.launch { activityRepository.logWeight(kg) }
    }
}

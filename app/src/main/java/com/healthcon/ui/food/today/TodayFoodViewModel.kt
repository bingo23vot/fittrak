package com.healthcon.ui.food.today

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.healthcon.data.dao.FoodLogDao
import com.healthcon.data.entity.FoodLog
import com.healthcon.data.repository.FoodLogRepository
import com.healthcon.data.repository.UserRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import javax.inject.Inject

data class TodayUi(
    val date: LocalDate,
    val byMeal: Map<String, List<FoodLogDao.LogWithName>>,
    val totals: FoodLogDao.DailyTotals,
    val targetKcal: Int,
)

private val MEAL_ORDER = listOf("Breakfast", "Lunch", "Snacks", "Dinner", "Other")

@HiltViewModel
class TodayFoodViewModel @Inject constructor(
    private val foodLogRepository: FoodLogRepository,
    userRepository: UserRepository,
) : ViewModel() {

    private val today: LocalDate = LocalDate.now()

    val ui: StateFlow<TodayUi> = combine(
        foodLogRepository.byDateWithName(today),
        foodLogRepository.totalsForDate(today),
        userRepository.observe(),
    ) { logs, totals, user ->
        TodayUi(
            date = today,
            byMeal = logs.groupBy { it.meal }.toSortedMap(
                compareBy { MEAL_ORDER.indexOf(it).let { idx -> if (idx == -1) MEAL_ORDER.size else idx } },
            ),
            totals = totals,
            targetKcal = user?.targetKcal ?: 0,
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        TodayUi(today, emptyMap(), FoodLogDao.DailyTotals(0f, 0f, 0f, 0f, 0f), 0),
    )

    fun delete(row: FoodLogDao.LogWithName) {
        viewModelScope.launch {
            foodLogRepository.delete(
                FoodLog(
                    id = row.id,
                    date = row.date,
                    meal = row.meal,
                    food_item_id = row.food_item_id,
                    quantityGrams = row.quantityGrams,
                    kcal = row.kcal,
                    proteinG = row.proteinG,
                    carbsG = row.carbsG,
                    fatG = row.fatG,
                    fiberG = row.fiberG,
                    loggedAt = row.loggedAt,
                )
            )
        }
    }
}

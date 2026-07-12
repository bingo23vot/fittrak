package com.fittrak.ui.deficiency

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fittrak.data.dao.FoodLogDao
import com.fittrak.data.entity.FoodItem
import com.fittrak.data.entity.User
import com.fittrak.data.repository.FoodLogRepository
import com.fittrak.data.repository.FoodSuggester
import com.fittrak.data.repository.UserRepository
import com.fittrak.domain.DeficiencyAnalyzer
import com.fittrak.domain.Nutrient
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

data class DeficiencyUi(
    val loading: Boolean = true,
    val date: LocalDate = LocalDate.now(),
    val user: User? = null,
    val report: DeficiencyAnalyzer.Report? = null,
    val suggestions: Map<Nutrient, List<FoodItem>> = emptyMap(),
)

@HiltViewModel
class DeficiencyViewModel @Inject constructor(
    private val userRepository: UserRepository,
    private val foodLogRepository: FoodLogRepository,
    private val foodSuggester: FoodSuggester,
) : ViewModel() {

    private val _ui = MutableStateFlow(DeficiencyUi())
    val ui: StateFlow<DeficiencyUi> = _ui.asStateFlow()

    init { refresh() }

    fun refresh() {
        viewModelScope.launch {
            val user = userRepository.get() ?: run {
                _ui.update { it.copy(loading = false) }
                return@launch
            }
            val today = LocalDate.now()
            val macros = foodLogRepository.totalsForDate(today).first()
            val micros = foodLogRepository.microTotalsForDate(today)
            val report = DeficiencyAnalyzer.analyze(user, macros, micros)
            val suggestions = report.deficitsBySeverity
                .associate { it.nutrient to foodSuggester.suggest(user, it.nutrient) }

            _ui.update {
                it.copy(
                    loading = false,
                    date = today,
                    user = user,
                    report = report,
                    suggestions = suggestions,
                )
            }
        }
    }
}

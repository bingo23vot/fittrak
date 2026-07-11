package com.healthcon.ui.food.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.healthcon.data.entity.FoodItem
import com.healthcon.data.repository.FavouriteRepository
import com.healthcon.data.repository.FoodRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SearchUi(
    val query: String,
    val results: List<FoodItem>,
    val favouriteIds: Set<Int>,
    val showOnlyFavourites: Boolean,
    val isSearching: Boolean,
)

@OptIn(FlowPreview::class, kotlinx.coroutines.ExperimentalCoroutinesApi::class)
@HiltViewModel
class FoodSearchViewModel @Inject constructor(
    private val foodRepository: FoodRepository,
    private val favouriteRepository: FavouriteRepository,
) : ViewModel() {

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    private val _favouritesOnly = MutableStateFlow(false)
    val favouritesOnly: StateFlow<Boolean> = _favouritesOnly.asStateFlow()

    val results: StateFlow<SearchUi> = combine(
        _query.debounce(150).distinctUntilChanged()
            .flatMapLatest { q ->
                flow {
                    emit(SearchPartial(q, emptyList(), isSearching = true))
                    val r = foodRepository.search(q)
                    emit(SearchPartial(q, r, isSearching = false))
                }
            },
        favouriteRepository.favouriteIds(),
        favouriteRepository.favouriteFoods(),
        _favouritesOnly,
    ) { partial, favIds, favFoods, favOnly ->
        val base = if (favOnly && partial.query.length < 2) favFoods else partial.results
        val filtered = if (favOnly) base.filter { it.id in favIds.toSet() } else base
        SearchUi(
            query = partial.query,
            results = filtered,
            favouriteIds = favIds.toSet(),
            showOnlyFavourites = favOnly,
            isSearching = partial.isSearching,
        )
    }.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000),
        SearchUi("", emptyList(), emptySet(), false, false),
    )

    fun onQueryChange(q: String) { _query.value = q }
    fun toggleFavouritesOnly() { _favouritesOnly.value = !_favouritesOnly.value }

    fun toggleFavourite(foodItemId: Int) {
        val currentlyFav = results.value.favouriteIds.contains(foodItemId)
        viewModelScope.launch { favouriteRepository.toggle(foodItemId, currentlyFav) }
    }

    private data class SearchPartial(val query: String, val results: List<FoodItem>, val isSearching: Boolean)
}

package com.healthcon.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.healthcon.data.entity.User
import com.healthcon.data.repository.UserRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

sealed interface RootUiState {
    data object Loading : RootUiState
    data object Onboarding : RootUiState
    data class Ready(val user: User) : RootUiState
}

@HiltViewModel
class HealthconAppViewModel @Inject constructor(
    userRepository: UserRepository,
) : ViewModel() {

    val state: StateFlow<RootUiState> = userRepository.observe()
        .map<User?, RootUiState> { user -> if (user == null) RootUiState.Onboarding else RootUiState.Ready(user) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), RootUiState.Loading)
}

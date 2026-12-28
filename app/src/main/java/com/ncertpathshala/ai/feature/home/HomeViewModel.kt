package com.ncertpathshala.ai.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ncertpathshala.ai.domain.model.Curriculum
import com.ncertpathshala.ai.domain.repository.CurriculumRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

sealed interface HomeUiState {
    data object Loading : HomeUiState
    data class Ready(val curriculum: Curriculum) : HomeUiState
}

@HiltViewModel
class HomeViewModel @Inject constructor(
    repository: CurriculumRepository,
) : ViewModel() {
    val uiState: StateFlow<HomeUiState> = repository.observeCurriculum()
        .map<Curriculum, HomeUiState> { HomeUiState.Ready(it) }
        .stateIn(
            scope = viewModelScope,
            // Survives configuration changes without restarting the source flow.
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = HomeUiState.Loading,
        )
}

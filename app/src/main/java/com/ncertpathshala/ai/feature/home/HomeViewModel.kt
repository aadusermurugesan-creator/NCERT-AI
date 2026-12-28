package com.ncertpathshala.ai.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ncertpathshala.ai.domain.model.Curriculum
import com.ncertpathshala.ai.domain.repository.CurriculumRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

sealed interface HomeUiState {
    data object Loading : HomeUiState
    data object Error : HomeUiState
    data class Ready(val curriculum: Curriculum) : HomeUiState
}

/** Loads the class and subject list for the dashboard and selection screens. */
@HiltViewModel
class HomeViewModel @Inject constructor(
    private val repository: CurriculumRepository,
) : ViewModel() {
    private val attempt = MutableStateFlow(0)

    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<HomeUiState> = attempt
        .flatMapLatest {
            repository.observeCurriculum()
                .map<Curriculum, HomeUiState> { HomeUiState.Ready(it) }
                .catch { emit(HomeUiState.Error) }
        }
        .stateIn(
            scope = viewModelScope,
            // Survives configuration changes without restarting the source flow.
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = HomeUiState.Loading,
        )

    fun retry() {
        attempt.value++
    }
}

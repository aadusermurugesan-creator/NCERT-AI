package com.ncertpathshala.ai.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ncertpathshala.ai.data.repository.dayOf
import com.ncertpathshala.ai.domain.repository.ActivityRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/** Study time recorded today; null until it has been read. */
@HiltViewModel
class TodayViewModel @Inject constructor(activity: ActivityRepository) : ViewModel() {
    val seconds: StateFlow<Int?> = activity.observeStudyTime()
        .map { rows ->
            val today = dayOf(System.currentTimeMillis())
            val total: Int? = rows.filter { it.day == today }.sumOf { it.seconds }
            total
        }
        .catch { emit(null) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}

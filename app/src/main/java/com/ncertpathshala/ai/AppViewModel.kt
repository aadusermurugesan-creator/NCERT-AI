package com.ncertpathshala.ai

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ncertpathshala.ai.domain.model.AppSettings
import com.ncertpathshala.ai.domain.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Holds the device settings that the whole app reads and changes. */
@HiltViewModel
class AppViewModel @Inject constructor(
    private val repository: SettingsRepository,
) : ViewModel() {
    /** Null until the stored settings have been read. */
    val settings: StateFlow<AppSettings?> = repository.settings
        .stateIn(viewModelScope, SharingStarted.Eagerly, initialValue = null)

    private val _saveFailed = MutableStateFlow(false)
    val saveFailed: StateFlow<Boolean> = _saveFailed.asStateFlow()

    fun update(transform: (AppSettings) -> AppSettings) {
        viewModelScope.launch {
            try {
                repository.update(transform)
            } catch (_: IOException) {
                _saveFailed.value = true
            }
        }
    }

    fun onSaveFailureShown() {
        _saveFailed.value = false
    }
}

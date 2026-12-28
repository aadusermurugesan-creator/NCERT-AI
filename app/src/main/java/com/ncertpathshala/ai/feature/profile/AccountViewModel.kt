package com.ncertpathshala.ai.feature.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ncertpathshala.ai.domain.model.AuthState
import com.ncertpathshala.ai.domain.model.SyncStatus
import com.ncertpathshala.ai.domain.repository.AuthRepository
import com.ncertpathshala.ai.domain.repository.LanguageStore
import com.ncertpathshala.ai.domain.repository.PersonalDataStore
import com.ncertpathshala.ai.domain.repository.ProfileRepository
import com.ncertpathshala.ai.domain.repository.SettingsRepository
import com.ncertpathshala.ai.domain.usecase.ProfileSync
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class AccountUiState(
    val auth: AuthState,
    val sync: SyncStatus = SyncStatus.IDLE,
)

/** App-wide account state. Lives as long as the activity and runs the profile sync. */
@HiltViewModel
class AccountViewModel @Inject constructor(
    private val auth: AuthRepository,
    private val language: LanguageStore,
    settings: SettingsRepository,
    profiles: ProfileRepository,
    personalData: PersonalDataStore,
) : ViewModel() {
    private val sync = ProfileSync(settings, profiles, language, personalData)
    private val retries = MutableStateFlow(0)

    val state: StateFlow<AccountUiState> = combine(auth.state, sync.status, ::AccountUiState)
        .stateIn(viewModelScope, SharingStarted.Eagerly, AccountUiState(auth.currentState))

    init {
        // Read the stored language before the first sync compares it.
        language.refresh()
        viewModelScope.launch { sync.run(auth.state, retries) }
    }

    fun onLanguageMayHaveChanged() = language.refresh()

    fun signOut() = auth.signOut()

    fun retrySync() {
        retries.value++
    }
}

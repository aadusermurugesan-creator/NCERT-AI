package com.ncertpathshala.ai.feature.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ncertpathshala.ai.domain.model.AuthState
import com.ncertpathshala.ai.domain.model.SyncStatus
import com.ncertpathshala.ai.domain.repository.AuthRepository
import com.ncertpathshala.ai.domain.repository.LanguageStore
import com.ncertpathshala.ai.domain.repository.NetworkMonitor
import com.ncertpathshala.ai.domain.repository.PersonalDataStore
import com.ncertpathshala.ai.domain.repository.ProfileRepository
import com.ncertpathshala.ai.domain.repository.SettingsRepository
import com.ncertpathshala.ai.domain.sync.CloudStudyStore
import com.ncertpathshala.ai.domain.sync.LocalStudyData
import com.ncertpathshala.ai.domain.sync.StudySync
import com.ncertpathshala.ai.domain.usecase.ProfileSync
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/** Where the student is in the sign-out confirmation. */
sealed interface SignOutStep {
    data object None : SignOutStep

    /** [unsynced] changes have not reached the account yet. */
    data class Confirm(val unsynced: Int) : SignOutStep

    data object Saving : SignOutStep

    /** Saving failed: signing out now loses [unsynced] changes. */
    data class Unsaved(val unsynced: Int) : SignOutStep
}

data class AccountUiState(
    val auth: AuthState,
    val sync: SyncStatus = SyncStatus.IDLE,
    val studySync: SyncStatus = SyncStatus.IDLE,
    val signOut: SignOutStep = SignOutStep.None,
)

private const val FINAL_SYNC_TIMEOUT_MILLIS = 15_000L

/** App-wide account state. Lives as long as the activity and runs both syncs. */
@HiltViewModel
class AccountViewModel @Inject constructor(
    private val auth: AuthRepository,
    private val language: LanguageStore,
    settings: SettingsRepository,
    profiles: ProfileRepository,
    personalData: PersonalDataStore,
    private val localStudy: LocalStudyData,
    cloudStudy: CloudStudyStore,
    network: NetworkMonitor,
) : ViewModel() {
    private val sync = ProfileSync(settings, profiles, language, personalData)
    private val studySync = StudySync(localStudy, cloudStudy) { (auth.currentState as? AuthState.SignedIn)?.uid }
    private val retries = MutableStateFlow(0)
    private val signOutStep = MutableStateFlow<SignOutStep>(SignOutStep.None)
    private var signOutJob: Job? = null

    val state: StateFlow<AccountUiState> =
        combine(auth.state, sync.status, studySync.status, signOutStep, ::AccountUiState)
            .stateIn(viewModelScope, SharingStarted.Eagerly, AccountUiState(auth.currentState))

    init {
        // Read the stored language before the first sync compares it.
        language.refresh()
        viewModelScope.launch { sync.run(auth.state, retries) }
        viewModelScope.launch {
            val reconnected = network.available().catch { }.map { }
            // A returning connection also retries a failed profile sync.
            val again = merge(
                reconnected.map { if (sync.status.value == SyncStatus.FAILED) retries.value++ },
                // The initial value is not a retry.
                retries.drop(1).map { },
            )
            studySync.run(auth.state, settings.settings.map { it.accountUid }, again)
        }
    }

    fun onLanguageMayHaveChanged() = language.refresh()

    /** Asks first: signing out removes this account's data from the device. */
    fun requestSignOut() {
        signOutJob?.cancel()
        signOutJob = viewModelScope.launch {
            signOutStep.value = SignOutStep.Confirm(localStudy.unsyncedCount())
        }
    }

    fun confirmSignOut() {
        when (signOutStep.value) {
            is SignOutStep.Unsaved -> finishSignOut()
            is SignOutStep.Confirm -> {
                signOutStep.value = SignOutStep.Saving
                signOutJob = viewModelScope.launch {
                    val uid = (auth.currentState as? AuthState.SignedIn)?.uid
                    if (uid != null) {
                        withTimeoutOrNull(FINAL_SYNC_TIMEOUT_MILLIS) { studySync.sync(uid, pull = false) }
                    }
                    val left = localStudy.unsyncedCount()
                    if (left == 0) finishSignOut() else signOutStep.value = SignOutStep.Unsaved(left)
                }
            }

            SignOutStep.None, SignOutStep.Saving -> Unit
        }
    }

    fun cancelSignOut() {
        signOutJob?.cancel()
        signOutStep.value = SignOutStep.None
    }

    private fun finishSignOut() {
        signOutStep.value = SignOutStep.None
        auth.signOut()
    }

    fun retrySync() {
        retries.value++
    }
}

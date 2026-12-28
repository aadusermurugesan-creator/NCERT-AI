package com.ncertpathshala.ai.domain.usecase

import com.ncertpathshala.ai.domain.model.AuthState
import com.ncertpathshala.ai.domain.model.StudentProfile
import com.ncertpathshala.ai.domain.model.SyncStatus
import com.ncertpathshala.ai.domain.model.toProfile
import com.ncertpathshala.ai.domain.model.withProfile
import com.ncertpathshala.ai.domain.model.withoutPersonalData
import com.ncertpathshala.ai.domain.repository.LanguageStore
import com.ncertpathshala.ai.domain.repository.PersonalDataStore
import com.ncertpathshala.ai.domain.repository.ProfileRepository
import com.ncertpathshala.ai.domain.repository.SettingsRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Keeps the settings on this device and the account profile in step.
 *
 * - Signing in: the account profile replaces the local one. A new account
 *   receives the local one instead.
 * - While signed in: local changes are uploaded.
 * - Signed out: personal data left by an account is removed from the device.
 */
class ProfileSync(
    private val settings: SettingsRepository,
    private val profiles: ProfileRepository,
    private val language: LanguageStore,
    private val personalData: PersonalDataStore,
) {
    private val _status = MutableStateFlow(SyncStatus.IDLE)
    val status: StateFlow<SyncStatus> = _status.asStateFlow()

    /** Runs until cancelled. Each new value of [retries] repeats the initial sync. */
    suspend fun run(authState: Flow<AuthState>, retries: Flow<Int>) {
        combine(authState.distinctUntilChanged(), retries) { state, _ -> state }
            .collectLatest { state ->
                try {
                    handle(state)
                } catch (error: CancellationException) {
                    throw error
                } catch (_: Exception) {
                    _status.value = SyncStatus.FAILED
                }
            }
    }

    private suspend fun handle(state: AuthState) {
        when (state) {
            AuthState.NotConfigured -> _status.value = SyncStatus.IDLE
            AuthState.SignedOut -> {
                // The stored owner also covers a session that ended while the app was closed.
                if (settings.settings.first().accountUid != null) removePersonalData()
                _status.value = SyncStatus.IDLE
            }

            is AuthState.SignedIn -> syncAccount(state.uid)
        }
    }

    private suspend fun syncAccount(uid: String) {
        _status.value = SyncStatus.SYNCING
        // Never upload one account's data into another.
        val owner = settings.settings.first().accountUid
        if (owner != null && owner != uid) removePersonalData()
        val returning = settings.settings.first().accountUid == uid

        var uploaded: StudentProfile
        try {
            val remote = profiles.load(uid)
            if (remote != null) {
                settings.update { it.withProfile(remote).copy(accountUid = uid) }
                language.apply(remote.language)
                uploaded = remote
                _status.value = SyncStatus.SYNCED
            } else {
                uploaded = localProfile()
                save(uid, uploaded)
                settings.update { it.copy(accountUid = uid) }
            }
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            // Without one successful sync, uploading could overwrite the account's profile.
            if (!returning) throw error
            _status.value = SyncStatus.FAILED
            uploaded = localProfile()
        }

        combine(settings.settings, language.tag) { local, tag -> local.toProfile(tag) }
            .distinctUntilChanged()
            .collectLatest { profile ->
                if (profile == uploaded) return@collectLatest
                try {
                    save(uid, profile)
                    uploaded = profile
                } catch (error: CancellationException) {
                    throw error
                } catch (_: Exception) {
                    _status.value = SyncStatus.FAILED
                }
            }
    }

    /** The database is cleared first: the stored owner stays until everything is gone. */
    private suspend fun removePersonalData() {
        personalData.clear()
        settings.update { it.withoutPersonalData() }
    }

    private suspend fun localProfile() = settings.settings.first().toProfile(language.tag.value)

    /** Firestore queues writes while offline, so waiting forever would only stall the screen. */
    private suspend fun save(uid: String, profile: StudentProfile) {
        _status.value = SyncStatus.SYNCING
        val accepted = withTimeoutOrNull(SAVE_TIMEOUT_MILLIS) { profiles.save(uid, profile) }
        _status.value = if (accepted == null) SyncStatus.FAILED else SyncStatus.SYNCED
    }

    private companion object {
        const val SAVE_TIMEOUT_MILLIS = 10_000L
    }
}

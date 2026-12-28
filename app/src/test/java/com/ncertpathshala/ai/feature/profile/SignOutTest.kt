package com.ncertpathshala.ai.feature.profile

import com.ncertpathshala.ai.domain.analytics.TestRecord
import com.ncertpathshala.ai.domain.model.AppSettings
import com.ncertpathshala.ai.domain.model.AuthResult
import com.ncertpathshala.ai.domain.model.AuthState
import com.ncertpathshala.ai.domain.model.StudentProfile
import com.ncertpathshala.ai.domain.repository.AuthRepository
import com.ncertpathshala.ai.domain.repository.LanguageStore
import com.ncertpathshala.ai.domain.repository.NetworkMonitor
import com.ncertpathshala.ai.domain.repository.PersonalDataStore
import com.ncertpathshala.ai.domain.repository.ProfileRepository
import com.ncertpathshala.ai.domain.repository.SettingsRepository
import com.ncertpathshala.ai.domain.sync.CloudStudyStore
import com.ncertpathshala.ai.domain.sync.DeviceTime
import com.ncertpathshala.ai.domain.sync.LocalStudyData
import com.ncertpathshala.ai.domain.sync.StudyItem
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

private class FakeAuth : AuthRepository {
    override val state = MutableStateFlow<AuthState>(AuthState.SignedIn("alice", "a@example.com"))
    override val currentState get() = state.value
    override suspend fun register(email: String, password: String): AuthResult = AuthResult.Success
    override suspend fun signIn(email: String, password: String): AuthResult = AuthResult.Success
    override suspend fun sendPasswordReset(email: String): AuthResult = AuthResult.Success
    override fun signOut() {
        state.value = AuthState.SignedOut
    }
}

private class Fakes : LanguageStore, SettingsRepository, ProfileRepository, PersonalDataStore,
    LocalStudyData, CloudStudyStore {
    override val tag = MutableStateFlow("")
    override fun apply(tag: String) = Unit
    override fun refresh() = Unit
    override val settings = MutableStateFlow(AppSettings(accountUid = "alice"))
    override suspend fun update(transform: (AppSettings) -> AppSettings) {
        settings.value = transform(settings.value)
    }

    override suspend fun load(uid: String): StudentProfile? = null
    override suspend fun save(uid: String, profile: StudentProfile) = Unit
    override suspend fun clear() = Unit

    val pending = mutableListOf(StudyItem(StudyItem.NOTE, "t", "c", "x", false, 1))
    var offline = false
    override suspend fun pendingItems() = pending.toList()
    override suspend fun pendingResults() = emptyList<TestRecord>()
    override suspend fun pendingTimes() = emptyList<DeviceTime>()
    override suspend fun markItemSynced(item: StudyItem) {
        pending.remove(item)
    }

    override suspend fun markResultSynced(id: String) = Unit
    override suspend fun markTimeSynced(time: DeviceTime) = Unit
    override suspend fun applyRemote(
        items: List<StudyItem>,
        results: List<TestRecord>,
        times: List<DeviceTime>,
        stillOwner: () -> Boolean,
    ) = Unit

    override fun observePendingChanges() = MutableStateFlow(0)
    override suspend fun unsyncedCount() = pending.size

    override suspend fun list(uid: String, collection: String): List<Map<String, Any?>> =
        if (offline) throw IOException("offline") else emptyList()

    override suspend fun write(uid: String, collection: String, id: String, fields: Map<String, Any>) {
        if (offline) throw IOException("offline")
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class SignOutTest {
    private val auth = FakeAuth()
    private val fakes = Fakes()

    @Before
    fun setUp() = Dispatchers.setMain(StandardTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun viewModel() = AccountViewModel(
        auth, fakes, fakes, fakes, fakes, fakes, fakes, NetworkMonitor { emptyFlow() },
    )

    @Test
    fun askingAndCancellingKeepsTheSession() = runTest {
        fakes.offline = true
        val model = viewModel()
        model.requestSignOut()
        advanceUntilIdle()
        assertEquals(SignOutStep.Confirm(1), model.state.value.signOut)

        model.cancelSignOut()
        advanceUntilIdle()

        assertEquals(SignOutStep.None, model.state.value.signOut)
        assertEquals("a@example.com", (auth.currentState as AuthState.SignedIn).email)
    }

    @Test
    fun confirmingSavesFirstThenSignsOut() = runTest {
        val model = viewModel()
        model.requestSignOut()
        advanceUntilIdle()

        model.confirmSignOut()
        advanceUntilIdle()

        assertEquals(0, fakes.pending.size)
        assertEquals(AuthState.SignedOut, auth.currentState)
    }

    @Test
    fun unsavedChangesNeedASecondConfirmation() = runTest {
        fakes.offline = true
        val model = viewModel()
        model.requestSignOut()
        advanceUntilIdle()
        model.confirmSignOut()
        advanceUntilIdle()

        assertEquals(SignOutStep.Unsaved(1), model.state.value.signOut)
        assertEquals("a@example.com", (auth.currentState as AuthState.SignedIn).email)

        model.confirmSignOut()
        advanceUntilIdle()

        assertEquals(AuthState.SignedOut, auth.currentState)
    }
}

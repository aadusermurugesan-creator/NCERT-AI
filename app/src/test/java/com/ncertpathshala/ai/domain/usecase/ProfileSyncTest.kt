package com.ncertpathshala.ai.domain.usecase

import com.ncertpathshala.ai.domain.model.AppSettings
import com.ncertpathshala.ai.domain.model.AuthState
import com.ncertpathshala.ai.domain.model.StudentProfile
import com.ncertpathshala.ai.domain.model.SyncStatus
import com.ncertpathshala.ai.domain.model.ThemeMode
import com.ncertpathshala.ai.domain.repository.LanguageStore
import com.ncertpathshala.ai.domain.repository.PersonalDataStore
import com.ncertpathshala.ai.domain.repository.ProfileRepository
import com.ncertpathshala.ai.domain.repository.SettingsRepository
import java.io.IOException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private class FakeSettings(initial: AppSettings) : SettingsRepository {
    override val settings = MutableStateFlow(initial)

    override suspend fun update(transform: (AppSettings) -> AppSettings) {
        settings.value = transform(settings.value)
    }
}

private class FakeProfiles : ProfileRepository {
    val stored = mutableMapOf<String, StudentProfile>()
    var offline = false

    override suspend fun load(uid: String): StudentProfile? {
        if (offline) throw IOException("offline")
        return stored[uid]
    }

    override suspend fun save(uid: String, profile: StudentProfile) {
        stored[uid] = profile
    }
}

private class FakeLanguage : LanguageStore {
    override val tag = MutableStateFlow("")

    override fun apply(tag: String) {
        this.tag.value = tag
    }

    override fun refresh() = Unit
}

private class FakePersonalData : PersonalDataStore {
    var clears = 0

    override suspend fun clear() {
        clears++
    }
}

class ProfileSyncTest {
    private val personalData = FakePersonalData()
    private val profiles = FakeProfiles()
    private val language = FakeLanguage()
    private val auth = MutableStateFlow<AuthState>(AuthState.SignedOut)
    private val alice = AuthState.SignedIn("alice", "alice@example.com")
    private val remote = StudentProfile("Alice", "ta", 9, 60, 1.5f)

    /** Runs the sync on the calling thread, so every change is handled before the next line. */
    private fun withSync(settings: FakeSettings, block: suspend (ProfileSync) -> Unit) = runBlocking {
        val sync = ProfileSync(settings, profiles, language, personalData)
        val job = launch(Dispatchers.Unconfined, CoroutineStart.UNDISPATCHED) {
            sync.run(auth, MutableStateFlow(0))
        }
        block(sync)
        job.cancelAndJoin()
    }

    @Test
    fun aNewAccountReceivesTheGuestProfile() {
        val settings = FakeSettings(AppSettings(studentName = "Guest", preferredClass = 7))
        withSync(settings) { sync ->
            auth.value = alice

            assertEquals("Guest", profiles.stored.getValue("alice").name)
            assertEquals("alice", settings.settings.value.accountUid)
            assertEquals(SyncStatus.SYNCED, sync.status.value)
        }
    }

    @Test
    fun theAccountProfileReplacesTheLocalOne() {
        profiles.stored["alice"] = remote
        val settings = FakeSettings(AppSettings(studentName = "Guest"))
        withSync(settings) {
            auth.value = alice

            assertEquals("Alice", settings.settings.value.studentName)
            assertEquals(9, settings.settings.value.preferredClass)
            assertEquals("ta", language.tag.value)
        }
    }

    @Test
    fun changesWhileSignedInAreUploaded() {
        profiles.stored["alice"] = remote
        val settings = FakeSettings(AppSettings())
        withSync(settings) {
            auth.value = alice
            settings.update { it.copy(preferredClass = 10) }
            language.apply("en")

            assertEquals(remote.copy(preferredClass = 10, language = "en"), profiles.stored["alice"])
        }
    }

    @Test
    fun signingOutRemovesPersonalDataButKeepsTheTheme() {
        profiles.stored["alice"] = remote
        val settings = FakeSettings(
            AppSettings(themeMode = ThemeMode.DARK, bookmarkedTopicIds = setOf("t")),
        )
        withSync(settings) {
            auth.value = alice
            auth.value = AuthState.SignedOut

            assertEquals(AppSettings(themeMode = ThemeMode.DARK), settings.settings.value)
            assertEquals(remote, profiles.stored["alice"])
            assertEquals(1, personalData.clears)
        }
    }

    @Test
    fun oneAccountsDataNeverReachesAnother() {
        val settings = FakeSettings(AppSettings(studentName = "Alice", accountUid = "alice"))
        auth.value = AuthState.SignedIn("bob", "bob@example.com")
        withSync(settings) {
            assertEquals("", profiles.stored.getValue("bob").name)
            assertEquals(1, personalData.clears)
        }
    }

    @Test
    fun aFailedFirstSyncUploadsNothing() {
        profiles.offline = true
        val settings = FakeSettings(AppSettings(studentName = "Guest"))
        withSync(settings) { sync ->
            auth.value = alice
            settings.update { it.copy(preferredClass = 10) }

            assertTrue(profiles.stored.isEmpty())
            assertEquals(SyncStatus.FAILED, sync.status.value)
        }
    }

    @Test
    fun aGuestIsLeftAlone() {
        val guest = AppSettings(studentName = "Guest", bookmarkedTopicIds = setOf("t"))
        val settings = FakeSettings(guest)
        withSync(settings) {
            assertEquals(guest, settings.settings.value)
            assertEquals(0, personalData.clears)
        }
    }
}

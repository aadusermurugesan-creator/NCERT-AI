package com.ncertpathshala.ai.firebase

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Source
import com.ncertpathshala.ai.data.remote.FirebaseAuthRepository
import com.ncertpathshala.ai.data.remote.FirestoreProfileRepository
import com.ncertpathshala.ai.domain.model.AuthError
import com.ncertpathshala.ai.domain.model.AuthResult
import com.ncertpathshala.ai.domain.model.AuthState
import com.ncertpathshala.ai.domain.model.StudentProfile
import com.ncertpathshala.ai.data.remote.FirestoreStudyStore
import com.ncertpathshala.ai.domain.analytics.ChapterScore
import com.ncertpathshala.ai.domain.analytics.TestRecord
import com.ncertpathshala.ai.domain.exam.TestKind
import com.ncertpathshala.ai.domain.exam.label
import com.ncertpathshala.ai.domain.sync.DeviceTime
import com.ncertpathshala.ai.domain.sync.ITEMS
import com.ncertpathshala.ai.domain.sync.RESULTS
import com.ncertpathshala.ai.domain.sync.StudyItem
import com.ncertpathshala.ai.domain.sync.TIMES
import com.ncertpathshala.ai.domain.sync.documentId
import com.ncertpathshala.ai.domain.sync.itemFromDocument
import com.ncertpathshala.ai.domain.sync.resultFromDocument
import com.ncertpathshala.ai.domain.sync.timeFromDocument
import com.ncertpathshala.ai.domain.sync.toDocument
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** The app's account classes against the real SDKs and the Firebase emulators. */
@RunWith(AndroidJUnit4::class)
class FirebaseAccountTest {
    private lateinit var client: EmulatorClient
    private lateinit var auth: FirebaseAuthRepository
    private lateinit var profiles: FirestoreProfileRepository

    private val profile = StudentProfile(
        name = "Student",
        language = "ta",
        preferredClass = 8,
        dailyTargetMinutes = 45,
        playbackSpeed = 1.25f,
    )

    @Before
    fun setUp() {
        assumeEmulators()
        client = emulatorClient("accounts")
        auth = FirebaseAuthRepository(client.auth)
        profiles = FirestoreProfileRepository(client.firestore)
        auth.signOut()
    }

    @Test
    fun registrationSignsInAndLogoutSignsOut() = test {
        val email = newEmail()

        assertEquals(AuthResult.Success, auth.register(email, PASSWORD))
        assertEquals(email, (auth.currentState as AuthState.SignedIn).email)

        auth.signOut()
        assertEquals(AuthState.SignedOut, auth.currentState)
    }

    @Test
    fun validLoginSucceedsAndInvalidLoginsFail() = test {
        val email = newEmail()
        auth.register(email, PASSWORD)
        auth.signOut()

        val rejected = AuthResult.Failure(AuthError.INVALID_CREDENTIALS)
        assertEquals(rejected, auth.signIn(email, "wrong-password"))
        assertEquals(rejected, auth.signIn(newEmail(), PASSWORD))
        assertEquals(AuthState.SignedOut, auth.currentState)

        assertEquals(AuthResult.Success, auth.signIn(email, PASSWORD))
    }

    @Test
    fun registeringAnExistingAddressFails() = test {
        val email = newEmail()
        auth.register(email, PASSWORD)
        auth.signOut()

        assertEquals(AuthResult.Failure(AuthError.EMAIL_IN_USE), auth.register(email, PASSWORD))
    }

    @Test
    fun passwordResetSendsAMailAndHidesUnknownAddresses() = test {
        val email = newEmail()
        auth.register(email, PASSWORD)
        auth.signOut()

        assertEquals(AuthResult.Success, auth.sendPasswordReset(email))
        assertTrue(emulatorOutOfBandCodes().contains(email))
        assertEquals(AuthResult.Success, auth.sendPasswordReset(newEmail()))
    }

    @Test
    fun ownProfileIsSavedAndLoaded() = test {
        val uid = register()
        assertNull(profiles.load(uid))

        profiles.save(uid, profile)

        assertEquals(profile, profiles.load(uid))
    }

    @Test
    fun anotherUserCannotReadOrOverwriteAProfile() = test {
        val owner = register()
        profiles.save(owner, profile)
        auth.signOut()
        register()

        assertDenied { profiles.load(owner) }
        assertDenied { profiles.save(owner, profile) }
    }

    @Test
    fun signedOutUsersCannotReadAProfile() = test {
        val uid = register()
        profiles.save(uid, profile)
        auth.signOut()

        assertDenied { client.firestore.collection("users").document(uid).get(Source.SERVER).await() }
    }

    @Test
    fun rulesRejectInvalidValues() = test {
        val uid = register()

        assertDenied { profiles.save(uid, profile.copy(name = "x".repeat(41))) }
        assertDenied { profiles.save(uid, profile.copy(preferredClass = 99)) }
    }

    @Test
    fun studyDataIsAcceptedFromItsOwnerOnly() = test {
        val store = FirestoreStudyStore(client.firestore)
        val owner = register()
        val note = StudyItem(StudyItem.NOTE, "t1", "c1", "remember", false, 100)
        val result = TestRecord(
            "r1", TestKind.MOCK, label("Paper"), "", 5, 2, 1, 0, 2.0, 3.0,
            listOf(ChapterScore("c1", "PHYSICS", 2, 1)),
        )
        val time = DeviceTime("2026-12-28", "device", 60)

        // The same documents twice: a retry after a lost reply must be accepted.
        repeat(2) {
            store.write(owner, ITEMS, note.documentId(), note.toDocument())
            store.write(owner, RESULTS, result.id, result.toDocument())
            store.write(owner, TIMES, time.documentId(), time.toDocument())
        }

        assertEquals(listOf(note), store.list(owner, ITEMS).mapNotNull(::itemFromDocument))
        assertEquals(listOf(result), store.list(owner, RESULTS).mapNotNull(::resultFromDocument))
        assertEquals(listOf(time), store.list(owner, TIMES).mapNotNull(::timeFromDocument))
        assertDenied { store.write(owner, ITEMS, note.documentId(), note.copy(updatedAt = 99).toDocument()) }

        auth.signOut()
        register()
        assertDenied { store.list(owner, ITEMS) }
        assertDenied { store.write(owner, ITEMS, note.documentId(), note.toDocument()) }
    }

    private suspend fun register(): String {
        assertEquals(AuthResult.Success, auth.register(newEmail(), PASSWORD))
        return (auth.currentState as AuthState.SignedIn).uid
    }

    private suspend fun assertDenied(action: suspend () -> Unit) {
        try {
            action()
            fail("The security rules should have denied this")
        } catch (error: FirebaseFirestoreException) {
            assertEquals(FirebaseFirestoreException.Code.PERMISSION_DENIED, error.code)
        }
    }

    private fun test(block: suspend () -> Unit) = runBlocking { withTimeout(60_000) { block() } }
}

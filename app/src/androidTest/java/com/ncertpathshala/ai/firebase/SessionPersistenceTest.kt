package com.ncertpathshala.ai.firebase

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.ncertpathshala.ai.data.remote.FirebaseAuthRepository
import com.ncertpathshala.ai.domain.model.AuthResult
import com.ncertpathshala.ai.domain.model.AuthState
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Run once per step by scripts/ci-auth-emulator-tests.sh, which starts a new app
 * process each time. Skipped in an ordinary test run.
 */
@RunWith(AndroidJUnit4::class)
class SessionPersistenceTest {
    @Test
    fun sessionSurvivesAProcessRestart() {
        assumeEmulators()
        val step = argument("sessionStep")
        assumeTrue("Needs -e sessionStep", step != null)
        val auth = FirebaseAuthRepository(emulatorClient("session").auth)

        when (step) {
            "sign_in" -> runBlocking {
                auth.signOut()
                assertEquals(AuthResult.Success, auth.register(newEmail(), PASSWORD))
                waitForSessionWrite()
            }

            "verify_then_sign_out" -> {
                assertTrue("The session was not restored", auth.currentState is AuthState.SignedIn)
                auth.signOut()
                waitForSessionWrite()
            }

            "verify_signed_out" -> assertEquals(AuthState.SignedOut, auth.currentState)
            else -> throw AssertionError("Unknown step $step")
        }
    }

    /**
     * The SDK saves the session in the background, and the test process is killed
     * as soon as the test returns. Give the write time to reach disk.
     */
    private fun waitForSessionWrite() = Thread.sleep(SESSION_WRITE_MILLIS)

    private companion object {
        const val SESSION_WRITE_MILLIS = 3_000L
    }
}

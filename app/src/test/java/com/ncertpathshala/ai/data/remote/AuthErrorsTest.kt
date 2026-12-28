package com.ncertpathshala.ai.data.remote

import com.ncertpathshala.ai.domain.model.AuthError
import com.ncertpathshala.ai.domain.model.StudentProfile
import org.junit.Assert.assertEquals
import org.junit.Test

class AuthErrorsTest {
    @Test
    fun wrongPasswordAndUnknownUserLookTheSame() {
        listOf("ERROR_INVALID_CREDENTIAL", "ERROR_WRONG_PASSWORD", "ERROR_USER_NOT_FOUND")
            .forEach { assertEquals(AuthError.INVALID_CREDENTIALS, authErrorFromCode(it)) }
    }

    @Test
    fun unexpectedCodesAreUnknown() {
        assertEquals(AuthError.UNKNOWN, authErrorFromCode("ERROR_SOMETHING_NEW"))
        assertEquals(AuthError.UNKNOWN, authErrorFromCode(null))
    }

    @Test
    fun profileSurvivesTheDocumentRoundTrip() {
        val profile = StudentProfile("Student", "", null, 45, 0.75f)

        assertEquals(profile, profileFromDocument(profile.toDocument()))
        assertEquals("system", profile.toDocument()["language"])
    }

    @Test
    fun invalidStoredValuesFallBackToDefaults() {
        val profile = profileFromDocument(
            mapOf("language" to "fr", "preferredClass" to 99L, "dailyTargetMinutes" to 7L),
        )

        assertEquals(StudentProfile("", "", null, 30, 1f), profile)
    }
}

package com.ncertpathshala.ai.domain.usecase

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class InputValidationTest {
    @Test
    fun acceptsAnOrdinaryAddressAndIgnoresOuterSpaces() {
        assertTrue(InputValidation.isValidEmail(" student@example.com "))
    }

    @Test
    fun rejectsIncompleteAddresses() {
        listOf("", "student", "student@", "@example.com", "student@example", "a b@example.com")
            .forEach { assertFalse(it, InputValidation.isValidEmail(it)) }
    }

    @Test
    fun newPasswordsNeedEightCharacters() {
        assertFalse(InputValidation.isValidNewPassword("1234567"))
        assertTrue(InputValidation.isValidNewPassword("12345678"))
    }
}

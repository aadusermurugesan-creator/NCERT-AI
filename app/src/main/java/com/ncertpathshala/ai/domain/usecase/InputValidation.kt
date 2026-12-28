package com.ncertpathshala.ai.domain.usecase

/** Client-side form checks. The server must repeat them once accounts exist. */
object InputValidation {
    const val MIN_PASSWORD_LENGTH = 8

    private val emailPattern = Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")

    fun isValidEmail(email: String): Boolean = emailPattern.matches(email.trim())

    fun isValidNewPassword(password: String): Boolean = password.length >= MIN_PASSWORD_LENGTH
}

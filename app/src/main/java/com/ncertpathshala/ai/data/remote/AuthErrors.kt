package com.ncertpathshala.ai.data.remote

import com.ncertpathshala.ai.domain.model.AuthError

/** Translates a Firebase Authentication error code into an app error. */
fun authErrorFromCode(code: String?): AuthError = when (code) {
    // Email enumeration protection reports one code for a wrong password or unknown address.
    "ERROR_INVALID_CREDENTIAL",
    "ERROR_WRONG_PASSWORD",
    "ERROR_USER_NOT_FOUND",
    -> AuthError.INVALID_CREDENTIALS

    "ERROR_INVALID_EMAIL" -> AuthError.INVALID_EMAIL
    "ERROR_EMAIL_ALREADY_IN_USE" -> AuthError.EMAIL_IN_USE
    "ERROR_WEAK_PASSWORD",
    "ERROR_PASSWORD_DOES_NOT_MEET_REQUIREMENTS",
    -> AuthError.WEAK_PASSWORD

    "ERROR_USER_DISABLED" -> AuthError.USER_DISABLED
    "ERROR_OPERATION_NOT_ALLOWED" -> AuthError.NOT_ENABLED
    else -> AuthError.UNKNOWN
}

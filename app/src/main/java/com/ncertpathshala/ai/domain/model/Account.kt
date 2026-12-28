package com.ncertpathshala.ai.domain.model

/** Whether someone is signed in. [NotConfigured] means this build has no Firebase project. */
sealed interface AuthState {
    data object NotConfigured : AuthState
    data object SignedOut : AuthState
    data class SignedIn(val uid: String, val email: String) : AuthState
}

/** Reasons an account action can fail. Each one has a localised message. */
enum class AuthError {
    INVALID_CREDENTIALS,
    INVALID_EMAIL,
    EMAIL_IN_USE,
    WEAK_PASSWORD,
    USER_DISABLED,
    TOO_MANY_REQUESTS,
    NETWORK,
    NOT_ENABLED,
    NOT_CONFIGURED,
    UNKNOWN,
}

sealed interface AuthResult {
    data object Success : AuthResult
    data class Failure(val error: AuthError) : AuthResult
}

/** Progress of copying the profile between this device and the account. */
enum class SyncStatus { IDLE, SYNCING, SYNCED, FAILED }

/**
 * The part of a student's data that is stored in the account.
 * [language] is a BCP 47 tag, or empty to follow the device language.
 */
data class StudentProfile(
    val name: String,
    val language: String,
    val preferredClass: Int?,
    val dailyTargetMinutes: Int,
    val playbackSpeed: Float,
)

/** The accepted profile values. `firestore.rules` enforces the same limits. */
object ProfileLimits {
    const val MAX_NAME_LENGTH = 40
    val CLASS_LEVELS = 6..12
    val DAILY_TARGETS = listOf(15, 30, 45, 60)
    val PLAYBACK_SPEEDS = listOf(0.75f, 1f, 1.25f, 1.5f, 2f)
    val LANGUAGES = listOf("en", "ta")
}

fun AppSettings.toProfile(language: String) = StudentProfile(
    name = studentName.take(ProfileLimits.MAX_NAME_LENGTH),
    language = language,
    preferredClass = preferredClass?.takeIf { it in ProfileLimits.CLASS_LEVELS },
    dailyTargetMinutes = dailyTargetMinutes.takeIf { it in ProfileLimits.DAILY_TARGETS }
        ?: AppSettings().dailyTargetMinutes,
    playbackSpeed = playbackSpeed.takeIf { it in ProfileLimits.PLAYBACK_SPEEDS }
        ?: AppSettings().playbackSpeed,
)

fun AppSettings.withProfile(profile: StudentProfile) = copy(
    studentName = profile.name,
    preferredClass = profile.preferredClass,
    dailyTargetMinutes = profile.dailyTargetMinutes,
    playbackSpeed = profile.playbackSpeed,
)

/** Removes everything that belongs to a person, keeping device choices such as the theme. */
fun AppSettings.withoutPersonalData() = AppSettings(
    onboardingDone = onboardingDone,
    themeMode = themeMode,
)

package com.ncertpathshala.ai.domain.model

/** How the app chooses between light and dark colours. */
enum class ThemeMode { SYSTEM, LIGHT, DARK }

/** The subject the student last opened, used by "Continue learning". */
data class StudyPosition(val classLevel: Int, val subject: Subject)

/** Choices stored on this device. The app language is stored by AppCompat instead. */
data class AppSettings(
    val onboardingDone: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val studentName: String = "",
    val preferredClass: Int? = null,
    val dailyTargetMinutes: Int = 30,
    val playbackSpeed: Float = 1f,
    /** Bookmarks saved by earlier versions, until they are moved into the database. */
    val bookmarkedTopicIds: Set<String> = emptySet(),
    val lastPosition: StudyPosition? = null,
    /** The account whose data is currently on this device, or null for a guest. */
    val accountUid: String? = null,
    /** Random ID of this installation, used to label its study time. */
    val deviceId: String = "",
)

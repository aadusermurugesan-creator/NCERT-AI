package com.ncertpathshala.ai.data.remote

import com.ncertpathshala.ai.domain.model.AppSettings
import com.ncertpathshala.ai.domain.model.ProfileLimits
import com.ncertpathshala.ai.domain.model.StudentProfile

/* Field layout of users/{uid}. Keep it in step with firestore.rules. */

private const val SYSTEM_LANGUAGE = "system"

/** The stored fields, except the server timestamp that the repository adds. */
fun StudentProfile.toDocument(): Map<String, Any> = buildMap {
    put("name", name)
    put("language", language.ifEmpty { SYSTEM_LANGUAGE })
    preferredClass?.let { put("preferredClass", it) }
    put("dailyTargetMinutes", dailyTargetMinutes)
    put("playbackSpeed", playbackSpeed.toDouble())
}

/** Missing or unexpected values fall back to defaults. Firestore returns numbers as Long or Double. */
fun profileFromDocument(data: Map<String, Any?>): StudentProfile {
    val defaults = AppSettings()
    val language = data["language"] as? String
    val preferredClass = (data["preferredClass"] as? Number)?.toInt()
    val target = (data["dailyTargetMinutes"] as? Number)?.toInt()
    val speed = (data["playbackSpeed"] as? Number)?.toFloat()
    return StudentProfile(
        name = (data["name"] as? String).orEmpty().take(ProfileLimits.MAX_NAME_LENGTH),
        language = language?.takeIf { it in ProfileLimits.LANGUAGES }.orEmpty(),
        preferredClass = preferredClass?.takeIf { it in ProfileLimits.CLASS_LEVELS },
        dailyTargetMinutes = target?.takeIf { it in ProfileLimits.DAILY_TARGETS }
            ?: defaults.dailyTargetMinutes,
        playbackSpeed = speed?.takeIf { it in ProfileLimits.PLAYBACK_SPEEDS }
            ?: defaults.playbackSpeed,
    )
}

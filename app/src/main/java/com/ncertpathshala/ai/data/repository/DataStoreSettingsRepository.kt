package com.ncertpathshala.ai.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.ncertpathshala.ai.domain.model.AppSettings
import com.ncertpathshala.ai.domain.model.StudyPosition
import com.ncertpathshala.ai.domain.model.Subject
import com.ncertpathshala.ai.domain.model.ThemeMode
import com.ncertpathshala.ai.domain.repository.SettingsRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

// Must be declared once per process, so it lives at file level.
private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

private object Keys {
    val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
    val THEME_MODE = stringPreferencesKey("theme_mode")
    val STUDENT_NAME = stringPreferencesKey("student_name")
    val PREFERRED_CLASS = intPreferencesKey("preferred_class")
    val DAILY_TARGET = intPreferencesKey("daily_target_minutes")
    val PLAYBACK_SPEED = floatPreferencesKey("playback_speed")
    val BOOKMARKS = stringSetPreferencesKey("bookmarked_topics")
    val LAST_CLASS = intPreferencesKey("last_class")
    val LAST_SUBJECT = stringPreferencesKey("last_subject")
    val ACCOUNT_UID = stringPreferencesKey("account_uid")
    val DEVICE_ID = stringPreferencesKey("device_id")
}

/** Stores [AppSettings] in Preferences DataStore. */
@Singleton
class DataStoreSettingsRepository @Inject constructor(
    @ApplicationContext private val context: Context,
) : SettingsRepository {

    override val settings: Flow<AppSettings> = context.settingsDataStore.data
        // An unreadable file falls back to defaults instead of crashing at startup.
        .catch { error -> if (error is IOException) emit(emptyPreferences()) else throw error }
        .map { it.toSettings() }

    override suspend fun update(transform: (AppSettings) -> AppSettings) {
        context.settingsDataStore.edit { preferences ->
            preferences.write(transform(preferences.toSettings()))
        }
    }

    private fun Preferences.toSettings(): AppSettings {
        val defaults = AppSettings()
        val lastClass = this[Keys.LAST_CLASS]
        val lastSubject = Subject.entries.firstOrNull { it.name == this[Keys.LAST_SUBJECT] }
        return AppSettings(
            onboardingDone = this[Keys.ONBOARDING_DONE] ?: defaults.onboardingDone,
            themeMode = ThemeMode.entries.firstOrNull { it.name == this[Keys.THEME_MODE] }
                ?: defaults.themeMode,
            studentName = this[Keys.STUDENT_NAME] ?: defaults.studentName,
            preferredClass = this[Keys.PREFERRED_CLASS],
            dailyTargetMinutes = this[Keys.DAILY_TARGET] ?: defaults.dailyTargetMinutes,
            playbackSpeed = this[Keys.PLAYBACK_SPEED] ?: defaults.playbackSpeed,
            bookmarkedTopicIds = this[Keys.BOOKMARKS] ?: defaults.bookmarkedTopicIds,
            lastPosition = if (lastClass != null && lastSubject != null) {
                StudyPosition(lastClass, lastSubject)
            } else {
                null
            },
            accountUid = this[Keys.ACCOUNT_UID],
            deviceId = this[Keys.DEVICE_ID] ?: defaults.deviceId,
        )
    }

    private fun MutablePreferences.write(settings: AppSettings) {
        this[Keys.ONBOARDING_DONE] = settings.onboardingDone
        this[Keys.THEME_MODE] = settings.themeMode.name
        this[Keys.STUDENT_NAME] = settings.studentName
        this[Keys.DAILY_TARGET] = settings.dailyTargetMinutes
        this[Keys.PLAYBACK_SPEED] = settings.playbackSpeed
        this[Keys.BOOKMARKS] = settings.bookmarkedTopicIds
        this[Keys.DEVICE_ID] = settings.deviceId
        val preferredClass = settings.preferredClass
        if (preferredClass == null) {
            remove(Keys.PREFERRED_CLASS)
        } else {
            this[Keys.PREFERRED_CLASS] = preferredClass
        }
        val accountUid = settings.accountUid
        if (accountUid == null) remove(Keys.ACCOUNT_UID) else this[Keys.ACCOUNT_UID] = accountUid
        val position = settings.lastPosition
        if (position == null) {
            remove(Keys.LAST_CLASS)
            remove(Keys.LAST_SUBJECT)
        } else {
            this[Keys.LAST_CLASS] = position.classLevel
            this[Keys.LAST_SUBJECT] = position.subject.name
        }
    }
}

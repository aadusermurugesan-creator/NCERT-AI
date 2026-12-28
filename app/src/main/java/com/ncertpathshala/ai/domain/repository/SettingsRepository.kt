package com.ncertpathshala.ai.domain.repository

import com.ncertpathshala.ai.domain.model.AppSettings
import kotlinx.coroutines.flow.Flow

interface SettingsRepository {
    val settings: Flow<AppSettings>

    /** Applies [transform] atomically. Throws IOException if the change cannot be written. */
    suspend fun update(transform: (AppSettings) -> AppSettings)
}

package com.ncertpathshala.ai.domain.usecase

import com.ncertpathshala.ai.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.first

/**
 * Moves bookmarks that earlier versions kept in DataStore into the database.
 * They are removed from DataStore only after [save] returns, so an interrupted move
 * is repeated, never lost. [save] must ignore IDs that are already stored.
 */
class LegacyBookmarkMigrator(
    private val settings: SettingsRepository,
    private val save: suspend (Set<String>) -> Unit,
) {
    suspend fun migrate() {
        val ids = settings.settings.first().bookmarkedTopicIds
        if (ids.isEmpty()) return
        save(ids)
        settings.update { it.copy(bookmarkedTopicIds = it.bookmarkedTopicIds - ids) }
    }
}

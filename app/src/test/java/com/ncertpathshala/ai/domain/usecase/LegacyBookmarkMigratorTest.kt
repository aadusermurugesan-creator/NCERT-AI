package com.ncertpathshala.ai.domain.usecase

import com.ncertpathshala.ai.domain.model.AppSettings
import com.ncertpathshala.ai.domain.repository.SettingsRepository
import java.io.IOException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class LegacyBookmarkMigratorTest {
    private val settings = object : SettingsRepository {
        override val settings = MutableStateFlow(AppSettings(bookmarkedTopicIds = setOf("a", "b")))

        override suspend fun update(transform: (AppSettings) -> AppSettings) {
            settings.value = transform(settings.value)
        }
    }
    private val saved = mutableListOf<Set<String>>()

    @Test
    fun movesBookmarksOnce() = runBlocking {
        val migrator = LegacyBookmarkMigrator(settings) { saved.add(it) }

        migrator.migrate()
        migrator.migrate()

        assertEquals(listOf(setOf("a", "b")), saved)
        assertEquals(emptySet<String>(), settings.settings.value.bookmarkedTopicIds)
    }

    @Test
    fun keepsBookmarksWhenSavingFails() {
        val migrator = LegacyBookmarkMigrator(settings) { throw IOException("disk full") }

        assertThrows(IOException::class.java) { runBlocking { migrator.migrate() } }

        assertEquals(setOf("a", "b"), settings.settings.value.bookmarkedTopicIds)
    }
}

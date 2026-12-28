package com.ncertpathshala.ai.data.content

import android.content.Context
import com.ncertpathshala.ai.core.database.ClassEntity
import com.ncertpathshala.ai.core.database.ContentDao
import com.ncertpathshala.ai.core.database.SubjectEntity
import com.ncertpathshala.ai.domain.model.ProfileLimits
import com.ncertpathshala.ai.domain.model.Subject
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** Content packs shipped inside the app. Approved material is added here. */
private val BUNDLED_PACKS = listOf("content/sample_pack.json", "content/history11_pack.json")

/**
 * Fills the database from the bundled packs once per process. A pack is imported
 * when it is new or has a higher version than the stored one.
 */
@Singleton
class ContentInitializer @Inject constructor(
    @ApplicationContext private val context: Context,
    private val dao: ContentDao,
) {
    private val mutex = Mutex()
    private var done = false

    /** Throws if a pack cannot be read; the next call tries again. */
    suspend fun ensureReady() = mutex.withLock {
        if (done) return@withLock
        dao.insertClasses(ProfileLimits.CLASS_LEVELS.map { ClassEntity(classId(it), it) })
        dao.insertSubjects(Subject.entries.map { SubjectEntity(it.name, it.area.name, it.ordinal) })
        BUNDLED_PACKS.forEach { path ->
            val rows = withContext(Dispatchers.IO) {
                parseContentPack(context.assets.open(path).bufferedReader().use { it.readText() })
            }
            val stored = dao.packVersion(rows.pack.id)
            if (stored == null || stored < rows.pack.version) dao.replacePack(rows)
        }
        done = true
    }
}

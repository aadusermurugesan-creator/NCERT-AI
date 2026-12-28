package com.ncertpathshala.ai.data.audio

import com.ncertpathshala.ai.core.database.AudioDao
import com.ncertpathshala.ai.core.database.AudioLessonEntity
import com.ncertpathshala.ai.core.database.DownloadEntity
import com.ncertpathshala.ai.domain.audio.LessonId
import javax.inject.Inject
import kotlinx.coroutines.flow.first

class RoomLessonRecords @Inject constructor(private val dao: AudioDao) : LessonRecords {
    override suspend fun put(record: LessonRecord) {
        val id = record.id.toString()
        dao.putLessonDownload(
            AudioLessonEntity(id, record.id.chapterId, record.id.language, record.hash),
            DownloadEntity(id, id, record.status.name, "audio/$id/${record.hash}", System.currentTimeMillis()),
        )
    }

    override suspend fun all(): List<LessonRecord> = dao.observeDownloads().first().mapNotNull { row ->
        val id = LessonId.parse(row.lessonId) ?: return@mapNotNull null
        val status = DownloadStatus.entries.firstOrNull { it.name == row.status } ?: return@mapNotNull null
        LessonRecord(id, row.contentHash, status)
    }

    override suspend fun delete(id: LessonId) = dao.deleteLesson(id.toString())
}

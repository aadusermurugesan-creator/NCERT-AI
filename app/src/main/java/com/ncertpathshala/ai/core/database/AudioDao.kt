package com.ncertpathshala.ai.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

/** A generated lesson and the state of its files. */
data class LessonDownloadRow(val lessonId: String, val contentHash: String, val status: String, val updatedAt: Long)

@Dao
interface AudioDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putLesson(row: AudioLessonEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putDownload(row: DownloadEntity)

    /** Replacing a lesson row removes its download row, so both are written together. */
    @Transaction
    suspend fun putLessonDownload(lesson: AudioLessonEntity, download: DownloadEntity) {
        putLesson(lesson)
        putDownload(download)
    }

    @Query(
        """
        SELECT l.id AS lessonId, l.contentHash AS contentHash, d.status AS status, d.updatedAt AS updatedAt
        FROM audio_lessons l JOIN downloads d ON d.audioLessonId = l.id
        ORDER BY d.updatedAt DESC, l.id
        """,
    )
    fun observeDownloads(): Flow<List<LessonDownloadRow>>

    /** Removes the download row too. */
    @Query("DELETE FROM audio_lessons WHERE id = :lessonId")
    suspend fun deleteLesson(lessonId: String)

    @Query("SELECT * FROM audio_positions WHERE lessonId = :lessonId")
    suspend fun position(lessonId: String): AudioPositionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putPosition(row: AudioPositionEntity)

    @Query("SELECT * FROM audio_bookmarks ORDER BY createdAt DESC, id DESC")
    fun observeBookmarks(): Flow<List<AudioBookmarkEntity>>

    @Insert
    suspend fun addBookmark(row: AudioBookmarkEntity)

    @Query("DELETE FROM audio_bookmarks WHERE id = :id")
    suspend fun removeBookmark(id: Long)

    @Query("SELECT * FROM playlists ORDER BY name, id")
    fun observePlaylists(): Flow<List<PlaylistEntity>>

    @Query("SELECT * FROM playlist_items ORDER BY playlistId, position")
    fun observePlaylistItems(): Flow<List<PlaylistItemEntity>>

    @Insert
    suspend fun addPlaylist(row: PlaylistEntity): Long

    @Query("DELETE FROM playlists WHERE id = :id")
    suspend fun removePlaylist(id: Long)

    @Query("SELECT COALESCE(MAX(position), -1) + 1 FROM playlist_items WHERE playlistId = :playlistId")
    suspend fun nextPlaylistPosition(playlistId: Long): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertPlaylistItem(row: PlaylistItemEntity)

    /** Adding a lesson that is already in the list changes nothing. */
    @Transaction
    suspend fun addToPlaylist(playlistId: Long, lessonId: String) {
        insertPlaylistItem(PlaylistItemEntity(playlistId, lessonId, nextPlaylistPosition(playlistId)))
    }

    @Query("DELETE FROM playlist_items WHERE playlistId = :playlistId AND lessonId = :lessonId")
    suspend fun removeFromPlaylist(playlistId: Long, lessonId: String)
}

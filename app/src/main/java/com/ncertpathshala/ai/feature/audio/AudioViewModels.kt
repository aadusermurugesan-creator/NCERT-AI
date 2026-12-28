package com.ncertpathshala.ai.feature.audio

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ncertpathshala.ai.core.database.AudioBookmarkEntity
import com.ncertpathshala.ai.core.database.AudioDao
import com.ncertpathshala.ai.core.database.LessonDownloadRow
import com.ncertpathshala.ai.core.database.PlaylistEntity
import com.ncertpathshala.ai.core.database.PlaylistItemEntity
import com.ncertpathshala.ai.data.audio.AudioJobs
import com.ncertpathshala.ai.data.audio.AudioLibrary
import com.ncertpathshala.ai.data.audio.AudioProblem
import com.ncertpathshala.ai.data.audio.LessonPlayer
import com.ncertpathshala.ai.data.audio.ListeningPosition
import com.ncertpathshala.ai.data.audio.PlayerConnection
import com.ncertpathshala.ai.data.audio.PlayerState
import com.ncertpathshala.ai.data.audio.TtsEngine
import com.ncertpathshala.ai.data.audio.audioProblem
import com.ncertpathshala.ai.domain.analytics.testRecord
import com.ncertpathshala.ai.domain.exam.MarkingScheme
import com.ncertpathshala.ai.domain.exam.TestKind
import com.ncertpathshala.ai.domain.exam.label
import com.ncertpathshala.ai.domain.exam.resultOf
import com.ncertpathshala.ai.domain.repository.ActivityRepository
import com.ncertpathshala.ai.domain.audio.AudioCategory
import com.ncertpathshala.ai.domain.audio.AudioQuiz
import com.ncertpathshala.ai.domain.audio.LessonId
import com.ncertpathshala.ai.domain.audio.QuizState
import com.ncertpathshala.ai.domain.audio.SleepTimer
import com.ncertpathshala.ai.domain.model.ChapterItem
import com.ncertpathshala.ai.domain.model.McqQuestion
import com.ncertpathshala.ai.domain.repository.ContentRepository
import com.ncertpathshala.ai.domain.repository.StudyRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.UUID
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Daily revision queues at most this many chapters. */
private const val REVISION_CHAPTERS = 5

/** Keeps a list current while the screen is visible. A read failure leaves it empty. */
private fun <T> ViewModel.listState(source: Flow<List<T>>): StateFlow<List<T>> =
    source.catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

data class PlayRequest(val preparing: Boolean = false, val problem: AudioProblem? = null, val started: Boolean = false)

/** Shared by the screens that can start playback. */
abstract class PlayingViewModel(private val player: LessonPlayer) : ViewModel() {
    private val _play = MutableStateFlow(PlayRequest())
    val play: StateFlow<PlayRequest> = _play.asStateFlow()
    private var job: Job? = null

    protected fun start(speed: Float, position: ListeningPosition? = null, lessons: suspend () -> List<LessonId>) {
        job?.cancel()
        _play.value = PlayRequest(preparing = true)
        job = viewModelScope.launch {
            _play.value = try {
                player.play(lessons(), speed, position)
                PlayRequest(started = true)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                PlayRequest(problem = audioProblem(error))
            }
        }
    }

    /** Called once the player screen has been opened. */
    fun onPlayerOpened() {
        _play.value = PlayRequest()
    }

    override fun onCleared() = player.connection.release()
}

data class Selection(val chapterId: String, val category: AudioCategory, val language: String)

@HiltViewModel
class ListenViewModel @Inject constructor(
    player: LessonPlayer,
    content: ContentRepository,
    private val study: StudyRepository,
    private val jobs: AudioJobs,
    private val dao: AudioDao,
    private val savedState: SavedStateHandle,
) : PlayingViewModel(player) {
    val chapters: StateFlow<List<ChapterItem>> = listState(content.observeAllChapters())
    val playlists: StateFlow<List<PlaylistEntity>> = listState(dao.observePlaylists())
    val downloading: StateFlow<Set<LessonId>> = jobs.busy
    val downloadProblem: StateFlow<AudioProblem?> = jobs.problem

    val chapterId: StateFlow<String> = savedState.getStateFlow(CHAPTER, "")
    val category: StateFlow<String> = savedState.getStateFlow(CATEGORY, AudioCategory.CHAPTER.name)

    /** Empty until chosen: then the app's language is used. */
    val language: StateFlow<String> = savedState.getStateFlow(LANGUAGE, "")

    init {
        jobs.refresh()
    }

    fun selectChapter(id: String) {
        savedState[CHAPTER] = id
    }

    fun selectCategory(category: AudioCategory) {
        savedState[CATEGORY] = category.name
    }

    fun selectLanguage(language: String) {
        savedState[LANGUAGE] = language
    }

    fun playLesson(selection: Selection, speed: Float) =
        start(speed) { listOf(LessonId(selection.chapterId, selection.category, selection.language)) }

    fun download(selection: Selection) =
        jobs.download(LessonId(selection.chapterId, selection.category, selection.language))

    /** Revision of the chapter read last, then the others. */
    fun playDailyRevision(language: String, speed: Float) = start(speed, ListeningPosition(0, 0)) {
        val last = study.observeLastRead().first()?.chapterId
        chapters.value.map { it.id }
            .sortedByDescending { it == last }
            .take(REVISION_CHAPTERS)
            .map { LessonId(it, AudioCategory.REVISION, language) }
    }

    fun addToPlaylist(playlistId: Long, selection: Selection) {
        val id = LessonId(selection.chapterId, selection.category, selection.language)
        viewModelScope.launch { runCatching { dao.addToPlaylist(playlistId, id.toString()) } }
    }

    fun createPlaylist(name: String, selection: Selection) {
        val clean = name.trim().take(MAX_PLAYLIST_NAME)
        if (clean.isEmpty()) return
        viewModelScope.launch {
            runCatching {
                val playlist = dao.addPlaylist(PlaylistEntity(name = clean))
                val id = LessonId(selection.chapterId, selection.category, selection.language)
                dao.addToPlaylist(playlist, id.toString())
            }
        }
    }

    companion object {
        const val MAX_PLAYLIST_NAME = 40
        private const val CHAPTER = "listen_chapter"
        private const val CATEGORY = "listen_category"
        private const val LANGUAGE = "listen_language"
    }
}

/** Downloads, bookmarks and playlists. */
@HiltViewModel
class AudioLibraryViewModel @Inject constructor(
    player: LessonPlayer,
    content: ContentRepository,
    private val dao: AudioDao,
    private val library: AudioLibrary,
    private val jobs: AudioJobs,
) : PlayingViewModel(player) {
    val chapters: StateFlow<List<ChapterItem>> = listState(content.observeAllChapters())
    val downloads: StateFlow<List<LessonDownloadRow>> = listState(dao.observeDownloads())
    val bookmarks: StateFlow<List<AudioBookmarkEntity>> = listState(dao.observeBookmarks())
    val playlists: StateFlow<List<PlaylistEntity>> = listState(dao.observePlaylists())
    val playlistItems: StateFlow<List<PlaylistItemEntity>> = listState(dao.observePlaylistItems())
    val downloading: StateFlow<Set<LessonId>> = jobs.busy
    val downloadProblem: StateFlow<AudioProblem?> = jobs.problem

    init {
        jobs.refresh()
    }

    fun playLesson(id: LessonId, speed: Float) = start(speed) { listOf(id) }

    fun playBookmark(bookmark: AudioBookmarkEntity, speed: Float) {
        val id = LessonId.parse(bookmark.lessonId) ?: return
        start(speed, ListeningPosition(bookmark.itemIndex, bookmark.positionMs)) { listOf(id) }
    }

    fun playPlaylist(playlistId: Long, speed: Float) = start(speed, ListeningPosition(0, 0)) {
        playlistItems.value.filter { it.playlistId == playlistId }.mapNotNull { LessonId.parse(it.lessonId) }
    }

    fun retry(id: LessonId) = jobs.download(id)

    fun deleteDownload(id: LessonId) = change { library.delete(id) }

    fun removeBookmark(id: Long) = change { dao.removeBookmark(id) }

    fun removePlaylist(id: Long) = change { dao.removePlaylist(id) }

    fun removeFromPlaylist(playlistId: Long, lessonId: String) =
        change { dao.removeFromPlaylist(playlistId, lessonId) }

    private fun change(block: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                block()
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                // The list still shows the item, which tells the student it remains.
            }
        }
    }
}

@HiltViewModel
class PlayerViewModel @Inject constructor(
    private val connection: PlayerConnection,
    private val dao: AudioDao,
    private val sleepTimer: SleepTimer,
) : ViewModel() {
    val state: StateFlow<PlayerState> = connection.state
    val sleepMinutes: StateFlow<Int?> = sleepTimer.minutes

    private val _bookmarked = MutableStateFlow(false)
    val bookmarked: StateFlow<Boolean> = _bookmarked.asStateFlow()

    init {
        viewModelScope.launch {
            try {
                connection.controller()
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                // The screen stays on "no lesson loaded".
                return@launch
            }
            while (true) {
                delay(500)
                connection.tick()
            }
        }
    }

    private fun command(block: androidx.media3.session.MediaController.() -> Unit) {
        viewModelScope.launch {
            try {
                connection.controller().block()
                connection.tick()
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                // The service is gone; the controls stay as they are.
            }
        }
    }

    fun togglePlay() = command {
        if (isPlaying) {
            pause()
        } else {
            // Recovers after an error, and restarts a finished queue.
            if (playbackState == androidx.media3.common.Player.STATE_ENDED) seekTo(0, 0)
            prepare()
            play()
        }
    }

    fun rewind() = command { seekBack() }

    fun forward() = command { seekForward() }

    fun previousPart() = command { seekToPreviousMediaItem() }

    fun nextPart() = command { seekToNextMediaItem() }

    fun setSpeed(speed: Float) = command { setPlaybackSpeed(speed) }

    fun setSleepTimer(minutes: Int?) {
        if (minutes == null) sleepTimer.cancel() else sleepTimer.start(minutes)
    }

    fun addBookmark() {
        val current = connection.state.value
        val lesson = current.lessonId ?: return
        viewModelScope.launch {
            val row = AudioBookmarkEntity(
                lessonId = lesson.toString(),
                itemIndex = current.index,
                positionMs = current.positionMs,
                createdAt = System.currentTimeMillis(),
            )
            _bookmarked.value = runCatching { dao.addBookmark(row) }.isSuccess
            delay(2000)
            _bookmarked.value = false
        }
    }

    override fun onCleared() = connection.release()
}

@HiltViewModel
class AudioQuizViewModel @Inject constructor(
    content: ContentRepository,
    private val tts: TtsEngine,
    private val connection: PlayerConnection,
    private val activity: ActivityRepository,
) : ViewModel() {
    val questions: StateFlow<List<McqQuestion>> = listState(content.observePracticeQuestions())

    private val _state = MutableStateFlow<QuizState>(QuizState.Idle)
    val state: StateFlow<QuizState> = _state.asStateFlow()
    private val _problem = MutableStateFlow<AudioProblem?>(null)
    val problem: StateFlow<AudioProblem?> = _problem.asStateFlow()

    private var job: Job? = null
    private var quiz: AudioQuiz? = null

    fun start(language: String) {
        stop()
        val chosen = questions.value
        if (chosen.isEmpty()) return
        _problem.value = null
        val next = AudioQuiz(chosen, language, tts.speaker(language))
        quiz = next
        job = viewModelScope.launch {
            // A lesson playing at the same time would drown the question.
            runCatching { connection.controller().pause() }
            val mirror = launch { next.state.collect { _state.value = it } }
            try {
                next.run()
                _state.value = next.state.value
                record(chosen, next.answers.toList())
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _problem.value = audioProblem(error)
                _state.value = QuizState.Idle
            } finally {
                mirror.cancel()
            }
        }
    }

    private suspend fun record(chosen: List<McqQuestion>, answers: List<Int>) {
        // A result that cannot be stored must not look like a speech problem.
        runCatching {
            activity.recordResult(
                testRecord(
                    UUID.randomUUID().toString(), TestKind.AUDIO_QUIZ, label(""), "",
                    System.currentTimeMillis(), resultOf(chosen, answers, MarkingScheme()), chosen, answers,
                ),
            )
        }
    }

    fun select(option: Int) {
        quiz?.select(option)
    }

    fun stop() {
        job?.cancel()
        job = null
        quiz = null
        if (_state.value !is QuizState.Finished) _state.value = QuizState.Idle
    }

    override fun onCleared() = connection.release()
}

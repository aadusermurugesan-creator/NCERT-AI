package com.ncertpathshala.ai.core.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalConfiguration
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.ncertpathshala.ai.domain.audio.AudioCategory
import com.ncertpathshala.ai.domain.model.AppSettings
import com.ncertpathshala.ai.feature.audio.AudioLibraryScreen
import com.ncertpathshala.ai.feature.audio.AudioLibraryViewModel
import com.ncertpathshala.ai.feature.audio.AudioQuizScreen
import com.ncertpathshala.ai.feature.audio.AudioQuizViewModel
import com.ncertpathshala.ai.feature.audio.DownloadsScreen
import com.ncertpathshala.ai.feature.audio.ListenScreen
import com.ncertpathshala.ai.feature.audio.ListenViewModel
import com.ncertpathshala.ai.feature.audio.PlayRequest
import com.ncertpathshala.ai.feature.audio.PlayerScreen
import com.ncertpathshala.ai.feature.audio.PlayerViewModel
import com.ncertpathshala.ai.feature.audio.Selection
import com.ncertpathshala.ai.feature.reader.PdfReaderScreen
import com.ncertpathshala.ai.feature.reader.PdfReaderViewModel

/** The language of the screen, as a content language code. */
@Composable
private fun screenLanguage(): String = if (LocalConfiguration.current.locales[0].language == "ta") "ta" else "en"

/** Opens the player once a lesson has started. */
@Composable
private fun OpenPlayerWhenStarted(request: PlayRequest, onOpened: () -> Unit, open: (String) -> Unit) {
    LaunchedEffect(request.started) {
        if (request.started) {
            onOpened()
            open(Routes.PLAYER)
        }
    }
}

/** The Listen tab and the screens reached from it. */
internal fun NavGraphBuilder.audioGraph(
    settingsState: State<AppSettings>,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    open: (String) -> Unit,
    back: () -> Unit,
    onOpenTab: (TopLevelDestination) -> Unit,
) {
    composable(TopLevelDestination.LISTEN.route) {
        val viewModel: ListenViewModel = hiltViewModel()
        val chapters by viewModel.chapters.collectAsStateWithLifecycle()
        val playlists by viewModel.playlists.collectAsStateWithLifecycle()
        val chapterId by viewModel.chapterId.collectAsStateWithLifecycle()
        val category by viewModel.category.collectAsStateWithLifecycle()
        val chosenLanguage by viewModel.language.collectAsStateWithLifecycle()
        val request by viewModel.play.collectAsStateWithLifecycle()
        val downloading by viewModel.downloading.collectAsStateWithLifecycle()
        val downloadProblem by viewModel.downloadProblem.collectAsStateWithLifecycle()
        val language = chosenLanguage.ifEmpty { screenLanguage() }
        val selection = Selection(
            chapterId,
            AudioCategory.entries.firstOrNull { it.name == category } ?: AudioCategory.CHAPTER,
            language,
        )
        OpenPlayerWhenStarted(request, viewModel::onPlayerOpened, open)
        ListenScreen(
            chapters = chapters,
            selection = selection,
            playlists = playlists,
            preparing = request.preparing,
            downloading = downloading.any {
                it.chapterId == selection.chapterId && it.category == selection.category && it.language == language
            },
            problem = request.problem ?: downloadProblem,
            onSelectLanguage = viewModel::selectLanguage,
            onSelectChapter = viewModel::selectChapter,
            onSelectCategory = viewModel::selectCategory,
            onPlay = { viewModel.playLesson(selection, settingsState.value.playbackSpeed) },
            onDownload = { viewModel.download(selection) },
            onDailyRevision = { viewModel.playDailyRevision(language, settingsState.value.playbackSpeed) },
            onAddToPlaylist = { viewModel.addToPlaylist(it, selection) },
            onCreatePlaylist = { viewModel.createPlaylist(it, selection) },
            onOpenQuiz = { open(Routes.AUDIO_QUIZ) },
            onOpenPlayer = { open(Routes.PLAYER) },
            onOpenDownloads = { open(Routes.DOWNLOADS) },
            onOpenPdfReader = { open(Routes.PDF_READER) },
            onOpenLibrary = { open(Routes.AUDIO_LIBRARY) },
        )
    }
    composable(Routes.PDF_READER) {
        val viewModel: PdfReaderViewModel = hiltViewModel()
        val state by viewModel.state.collectAsStateWithLifecycle()
        PdfReaderScreen(
            state = state,
            onOpen = viewModel::open,
            onPlay = viewModel::play,
            onPause = viewModel::pause,
            onPage = viewModel::goToPage,
            onSpeed = viewModel::setSpeed,
            onBack = back,
        )
    }
    composable(Routes.PLAYER) {
        val viewModel: PlayerViewModel = hiltViewModel()
        val state by viewModel.state.collectAsStateWithLifecycle()
        val sleepMinutes by viewModel.sleepMinutes.collectAsStateWithLifecycle()
        val bookmarked by viewModel.bookmarked.collectAsStateWithLifecycle()
        PlayerScreen(
            state = state,
            speed = settingsState.value.playbackSpeed,
            sleepMinutes = sleepMinutes,
            bookmarked = bookmarked,
            onTogglePlay = viewModel::togglePlay,
            onRewind = viewModel::rewind,
            onForward = viewModel::forward,
            onPreviousPart = viewModel::previousPart,
            onNextPart = viewModel::nextPart,
            onSpeedSelected = { speed ->
                viewModel.setSpeed(speed)
                onUpdateSettings { it.copy(playbackSpeed = speed) }
            },
            onSleepSelected = viewModel::setSleepTimer,
            onBookmark = viewModel::addBookmark,
            onBack = back,
        )
    }
    composable(Routes.DOWNLOADS) {
        val viewModel: AudioLibraryViewModel = hiltViewModel()
        val downloads by viewModel.downloads.collectAsStateWithLifecycle()
        val chapters by viewModel.chapters.collectAsStateWithLifecycle()
        val downloading by viewModel.downloading.collectAsStateWithLifecycle()
        val downloadProblem by viewModel.downloadProblem.collectAsStateWithLifecycle()
        val request by viewModel.play.collectAsStateWithLifecycle()
        OpenPlayerWhenStarted(request, viewModel::onPlayerOpened, open)
        DownloadsScreen(
            downloads = downloads,
            chapters = chapters,
            downloading = downloading,
            preparing = request.preparing,
            problem = request.problem ?: downloadProblem,
            onPlay = { viewModel.playLesson(it, settingsState.value.playbackSpeed) },
            onRetry = viewModel::retry,
            onDelete = viewModel::deleteDownload,
            onOpenListen = { onOpenTab(TopLevelDestination.LISTEN) },
            onBack = back,
        )
    }
    composable(Routes.AUDIO_LIBRARY) {
        val viewModel: AudioLibraryViewModel = hiltViewModel()
        val chapters by viewModel.chapters.collectAsStateWithLifecycle()
        val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()
        val playlists by viewModel.playlists.collectAsStateWithLifecycle()
        val items by viewModel.playlistItems.collectAsStateWithLifecycle()
        val request by viewModel.play.collectAsStateWithLifecycle()
        OpenPlayerWhenStarted(request, viewModel::onPlayerOpened, open)
        AudioLibraryScreen(
            chapters = chapters,
            bookmarks = bookmarks,
            playlists = playlists,
            items = items,
            preparing = request.preparing,
            problem = request.problem,
            onPlayBookmark = { viewModel.playBookmark(it, settingsState.value.playbackSpeed) },
            onRemoveBookmark = viewModel::removeBookmark,
            onPlayPlaylist = { viewModel.playPlaylist(it, settingsState.value.playbackSpeed) },
            onRemovePlaylist = viewModel::removePlaylist,
            onRemoveFromPlaylist = viewModel::removeFromPlaylist,
            onBack = back,
        )
    }
    composable(Routes.AUDIO_QUIZ) {
        val viewModel: AudioQuizViewModel = hiltViewModel()
        val questions by viewModel.questions.collectAsStateWithLifecycle()
        val state by viewModel.state.collectAsStateWithLifecycle()
        val problem by viewModel.problem.collectAsStateWithLifecycle()
        AudioQuizScreen(
            questionCount = questions.size,
            state = state,
            defaultLanguage = screenLanguage(),
            problem = problem,
            onStart = viewModel::start,
            onSelect = viewModel::select,
            onStop = viewModel::stop,
            onBack = back,
        )
    }
}

package com.ncertpathshala.ai.core.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import com.ncertpathshala.ai.R
import com.ncertpathshala.ai.core.common.ScreenColumn
import com.ncertpathshala.ai.domain.model.ContentSection
import com.ncertpathshala.ai.feature.chapters.ChapterScreen
import com.ncertpathshala.ai.feature.learning.BookmarksScreen
import com.ncertpathshala.ai.feature.learning.BookmarksViewModel
import com.ncertpathshala.ai.feature.learning.ChapterViewModel
import com.ncertpathshala.ai.feature.learning.LoadContent
import com.ncertpathshala.ai.feature.learning.LoadState
import com.ncertpathshala.ai.feature.learning.SearchScreen
import com.ncertpathshala.ai.feature.learning.SearchViewModel
import com.ncertpathshala.ai.feature.learning.SectionScreen
import com.ncertpathshala.ai.feature.learning.SectionViewModel
import com.ncertpathshala.ai.feature.learning.TopicScreen
import com.ncertpathshala.ai.feature.learning.TopicViewModel
import com.ncertpathshala.ai.feature.learning.VisualsViewModel
import com.ncertpathshala.ai.feature.visuals.VisualsScreen
import com.ncertpathshala.ai.feature.learning.labelRes

/**
 * Chapter, lesson, search and bookmark screens. Lesson screens are composed only once
 * their data is loaded, so that the reading position can be restored.
 */
internal fun NavGraphBuilder.learningGraph(
    navController: NavHostController,
    open: (String) -> Unit,
    back: () -> Unit,
) {
    composable(Routes.CHAPTER) {
        val viewModel: ChapterViewModel = hiltViewModel()
        val state by viewModel.state.collectAsStateWithLifecycle()
        val saveFailed by viewModel.saveFailed.collectAsStateWithLifecycle()
        Loaded(state, "screen_topics", viewModel::retry, back) { ui ->
            ChapterScreen(
                ui = ui,
                saveFailed = saveFailed,
                onOpenTopic = { open(Routes.content(it)) },
                onOpenSection = { section -> ui.chapter?.let { open(Routes.section(it.id, section)) } },
                onContinue = { open(Routes.resume(it)) },
                onOpenVisuals = { ui.chapter?.let { open(Routes.visuals(it.id)) } },
                onSetBookmarked = viewModel::setBookmarked,
                onSaveNote = viewModel::saveNote,
                onBack = back,
            )
        }
    }
    composable(Routes.CONTENT) {
        val viewModel: TopicViewModel = hiltViewModel()
        val state by viewModel.state.collectAsStateWithLifecycle()
        val saveFailed by viewModel.saveFailed.collectAsStateWithLifecycle()
        Loaded(state, "screen_content", viewModel::retry, back) { ui ->
            TopicScreen(
                ui = ui,
                saveFailed = saveFailed,
                onSetCompleted = viewModel::setCompleted,
                onSetBookmarked = viewModel::setBookmarked,
                onSaveNote = viewModel::saveNote,
                onPositionChanged = viewModel::savePosition,
                onOpenQuestions = { open(Routes.section(it, ContentSection.ONE_LINE)) },
                // Replaces this topic. Single-top would keep the old topic's ViewModel.
                onOpenTopic = { id ->
                    navController.navigate(Routes.content(id)) {
                        popUpTo(Routes.CONTENT) { inclusive = true }
                    }
                },
                onBack = back,
            )
        }
    }
    composable(Routes.SECTION) {
        val viewModel: SectionViewModel = hiltViewModel()
        val state by viewModel.state.collectAsStateWithLifecycle()
        val saveFailed by viewModel.saveFailed.collectAsStateWithLifecycle()
        val screenTag = if (viewModel.section.isQuestion) "screen_qa" else "screen_section"
        Loaded(state, screenTag, viewModel::retry, back) { ui ->
            SectionScreen(
                ui = ui,
                sectionTitle = stringResource(viewModel.section.labelRes),
                isQuestion = viewModel.section.isQuestion,
                saveFailed = saveFailed,
                onSetBookmarked = viewModel::setBookmarked,
                onPositionChanged = viewModel::savePosition,
                onBack = back,
            )
        }
    }
    composable(Routes.VISUALS) {
        val viewModel: VisualsViewModel = hiltViewModel()
        val state by viewModel.state.collectAsStateWithLifecycle()
        Loaded(state, "screen_visuals", viewModel::retry, back) { ui -> VisualsScreen(ui, back) }
    }
    composable(Routes.SEARCH) {
        val viewModel: SearchViewModel = hiltViewModel()
        val query by viewModel.query.collectAsStateWithLifecycle()
        val filter by viewModel.filter.collectAsStateWithLifecycle()
        val results by viewModel.results.collectAsStateWithLifecycle()
        SearchScreen(
            query = query,
            filter = filter,
            results = results,
            onQueryChanged = viewModel::setQuery,
            onFilterChanged = viewModel::setFilter,
            onRetry = viewModel::retry,
            onOpen = { open(Routes.link(it)) },
            onBack = back,
        )
    }
    composable(Routes.BOOKMARKS) {
        val viewModel: BookmarksViewModel = hiltViewModel()
        val state by viewModel.state.collectAsStateWithLifecycle()
        val saveFailed by viewModel.saveFailed.collectAsStateWithLifecycle()
        BookmarksScreen(
            state = state,
            saveFailed = saveFailed,
            onRetry = viewModel::retry,
            onOpen = { open(Routes.link(it)) },
            onRemove = viewModel::remove,
            onBack = back,
        )
    }
}

/** Shows loading and failure with a Back button, and [content] once there is data. */
@Composable
private fun <T> Loaded(
    state: LoadState<T>,
    screenTag: String,
    onRetry: () -> Unit,
    onBack: () -> Unit,
    content: @Composable (T) -> Unit,
) {
    if (state is LoadState.Ready) {
        content(state.value)
    } else {
        ScreenColumn(stringResource(R.string.app_name), "${screenTag}_pending", onBack = onBack) {
            LoadContent(state, onRetry) {}
        }
    }
}

package com.ncertpathshala.ai.core.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.ncertpathshala.ai.R
import com.ncertpathshala.ai.core.common.ErrorState
import com.ncertpathshala.ai.core.common.ScreenColumn
import com.ncertpathshala.ai.data.sample.SampleContent
import com.ncertpathshala.ai.data.sample.Score
import com.ncertpathshala.ai.domain.model.AppSettings
import com.ncertpathshala.ai.domain.model.AuthState
import com.ncertpathshala.ai.domain.model.StudyPosition
import com.ncertpathshala.ai.domain.model.Subject
import com.ncertpathshala.ai.domain.model.SubjectArea
import com.ncertpathshala.ai.feature.ai.AiAssistantScreen
import com.ncertpathshala.ai.feature.analytics.AnalyticsScreen
import com.ncertpathshala.ai.feature.audio.ListenScreen
import com.ncertpathshala.ai.feature.audio.PlayerScreen
import com.ncertpathshala.ai.feature.auth.AuthViewModel
import com.ncertpathshala.ai.feature.auth.ForgotPasswordScreen
import com.ncertpathshala.ai.feature.auth.LoginScreen
import com.ncertpathshala.ai.feature.auth.RegistrationScreen
import com.ncertpathshala.ai.feature.chapters.ChapterSelectionScreen
import com.ncertpathshala.ai.feature.chapters.TopicSelectionScreen
import com.ncertpathshala.ai.feature.classes.ClassSelectionScreen
import com.ncertpathshala.ai.feature.home.HomeActions
import com.ncertpathshala.ai.feature.home.HomeRoute
import com.ncertpathshala.ai.feature.learning.LearningContentScreen
import com.ncertpathshala.ai.feature.learning.QuestionAnswerScreen
import com.ncertpathshala.ai.feature.practice.ExamResultScreen
import com.ncertpathshala.ai.feature.practice.McqPracticeScreen
import com.ncertpathshala.ai.feature.practice.MockExamScreen
import com.ncertpathshala.ai.feature.practice.MockTestScreen
import com.ncertpathshala.ai.feature.practice.PracticeScreen
import com.ncertpathshala.ai.feature.practice.PreviousYearQuestionsScreen
import com.ncertpathshala.ai.feature.profile.AccountUiState
import com.ncertpathshala.ai.feature.profile.BookmarksScreen
import com.ncertpathshala.ai.feature.profile.DownloadsScreen
import com.ncertpathshala.ai.feature.profile.ProfileScreen
import com.ncertpathshala.ai.feature.profile.SettingsScreen
import com.ncertpathshala.ai.feature.subjects.SubjectSelectionScreen

/** Every destination inside the bottom navigation scaffold. */
internal fun NavGraphBuilder.pathshalaGraph(
    navController: NavHostController,
    // Read through State: NavHost keeps this builder, so a plain value would go stale.
    settingsState: State<AppSettings>,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    accountState: State<AccountUiState>,
    onSignOut: () -> Unit,
    onRetrySync: () -> Unit,
    onOpenTab: (TopLevelDestination) -> Unit,
) {
    val open: (String) -> Unit = { route -> navController.navigate(route) { launchSingleTop = true } }
    // The guard stops a fast double tap from popping the first screen.
    val back: () -> Unit = {
        if (navController.previousBackStackEntry != null) navController.popBackStack()
    }

    composable(TopLevelDestination.HOME.route) {
        HomeRoute(
            settings = settingsState.value,
            onUpdateSettings = onUpdateSettings,
            actions = HomeActions(
                open = open,
                openTab = onOpenTab,
            ),
        )
    }
    composable(TopLevelDestination.LEARN.route) {
        ClassSelectionScreen(
            screenTag = "screen_learn",
            onClassSelected = { open(Routes.subjects(it)) },
        )
    }
    composable(TopLevelDestination.LISTEN.route) {
        ListenScreen(
            onOpenPlayer = { open(Routes.PLAYER) },
            onOpenDownloads = { open(Routes.DOWNLOADS) },
        )
    }
    composable(TopLevelDestination.PRACTICE.route) { PracticeScreen(onOpen = open) }
    composable(TopLevelDestination.PROFILE.route) {
        ProfileScreen(
            settings = settingsState.value,
            account = accountState.value,
            onUpdateSettings = onUpdateSettings,
            onSignOut = onSignOut,
            onRetrySync = onRetrySync,
            onOpen = open,
        )
    }

    // After signing in or registering, return to the screen that opened the forms.
    val leaveSignIn: () -> Unit = {
        if (!navController.popBackStack(Routes.LOGIN, inclusive = true)) {
            navController.popBackStack(Routes.REGISTER, inclusive = true)
        }
    }
    composable(Routes.LOGIN) {
        val viewModel: AuthViewModel = hiltViewModel()
        val form by viewModel.form.collectAsStateWithLifecycle()
        LaunchedEffect(form.succeeded) { if (form.succeeded) leaveSignIn() }
        LoginScreen(
            configured = accountState.value.auth != AuthState.NotConfigured,
            form = form,
            onSubmit = viewModel::signIn,
            onBack = back,
            onRegister = { open(Routes.REGISTER) },
            onForgotPassword = { open(Routes.FORGOT_PASSWORD) },
        )
    }
    composable(Routes.REGISTER) {
        val viewModel: AuthViewModel = hiltViewModel()
        val form by viewModel.form.collectAsStateWithLifecycle()
        LaunchedEffect(form.succeeded) { if (form.succeeded) leaveSignIn() }
        RegistrationScreen(
            configured = accountState.value.auth != AuthState.NotConfigured,
            form = form,
            onSubmit = viewModel::register,
            onBack = back,
        )
    }
    composable(Routes.FORGOT_PASSWORD) {
        val viewModel: AuthViewModel = hiltViewModel()
        val form by viewModel.form.collectAsStateWithLifecycle()
        ForgotPasswordScreen(
            configured = accountState.value.auth != AuthState.NotConfigured,
            form = form,
            onSubmit = viewModel::sendPasswordReset,
            onBack = back,
        )
    }

    composable(Routes.AREA_CLASSES) { entry ->
        val area = SubjectArea.entries.firstOrNull { it.name == entry.arguments?.getString("area") }
        ClassSelectionScreen(
            screenTag = "screen_area_classes",
            onClassSelected = { open(Routes.subjects(it, area)) },
            onBack = back,
        )
    }
    composable(
        route = Routes.SUBJECTS,
        arguments = listOf(
            navArgument("classLevel") { type = NavType.IntType },
            navArgument("area") {
                type = NavType.StringType
                nullable = true
            },
        ),
    ) { entry ->
        val classLevel = entry.arguments?.getInt("classLevel") ?: 0
        val area = SubjectArea.entries.firstOrNull { it.name == entry.arguments?.getString("area") }
        SubjectSelectionScreen(
            classLevel = classLevel,
            area = area,
            onSubjectSelected = { open(Routes.chapters(classLevel, it)) },
            onBack = back,
        )
    }
    composable(
        route = Routes.CHAPTERS,
        arguments = listOf(navArgument("classLevel") { type = NavType.IntType }),
    ) { entry ->
        val classLevel = entry.arguments?.getInt("classLevel") ?: 0
        val subject = Subject.entries.firstOrNull { it.name == entry.arguments?.getString("subject") }
        if (subject == null) {
            UnavailableScreen(onGoHome = { onOpenTab(TopLevelDestination.HOME) })
        } else {
            LaunchedEffect(classLevel, subject) {
                onUpdateSettings { it.copy(lastPosition = StudyPosition(classLevel, subject)) }
            }
            ChapterSelectionScreen(
                classLevel = classLevel,
                subject = subject,
                onOpenSample = { open(Routes.TOPICS) },
                onBack = back,
            )
        }
    }
    composable(Routes.TOPICS) {
        TopicSelectionScreen(onTopicSelected = { open(Routes.content(it)) }, onBack = back)
    }
    composable(Routes.CONTENT) { entry ->
        val topic = SampleContent.topic(entry.arguments?.getString("topicId"))
        if (topic == null) {
            UnavailableScreen(onGoHome = { onOpenTab(TopLevelDestination.HOME) })
        } else {
            LearningContentScreen(
                topic = topic,
                bookmarked = topic.id in settingsState.value.bookmarkedTopicIds,
                onToggleBookmark = {
                    onUpdateSettings {
                        val ids = it.bookmarkedTopicIds
                        it.copy(bookmarkedTopicIds = if (topic.id in ids) ids - topic.id else ids + topic.id)
                    }
                },
                onOpenQuestions = { open(Routes.qa(topic.id)) },
                onBack = back,
            )
        }
    }
    composable(Routes.QA) { QuestionAnswerScreen(onBack = back) }

    composable(Routes.PLAYER) {
        PlayerScreen(
            speed = settingsState.value.playbackSpeed,
            onSpeedSelected = { speed -> onUpdateSettings { it.copy(playbackSpeed = speed) } },
            onBack = back,
        )
    }
    composable(Routes.AI_ASSISTANT) { AiAssistantScreen(onBack = back) }
    composable(Routes.PYQ) { PreviousYearQuestionsScreen(onBack = back) }
    composable(Routes.MOCK) {
        MockExamScreen(onStartSample = { open(Routes.MOCK_TEST) }, onBack = back)
    }

    // The finished test is removed from the back stack so Back cannot resubmit it.
    fun showResult(from: String, score: Score) {
        navController.navigate(Routes.result(score.correct, score.incorrect, score.unanswered)) {
            popUpTo(from) { inclusive = true }
        }
    }
    composable(Routes.QUIZ) {
        McqPracticeScreen(onFinished = { showResult(Routes.QUIZ, it) }, onBack = back)
    }
    composable(Routes.MOCK_TEST) {
        MockTestScreen(onSubmitted = { showResult(Routes.MOCK_TEST, it) }, onBack = back)
    }
    composable(
        route = Routes.RESULT,
        arguments = listOf("correct", "incorrect", "unanswered").map { name ->
            navArgument(name) { type = NavType.IntType }
        },
    ) { entry ->
        ExamResultScreen(
            score = Score(
                correct = entry.arguments?.getInt("correct") ?: 0,
                incorrect = entry.arguments?.getInt("incorrect") ?: 0,
                unanswered = entry.arguments?.getInt("unanswered") ?: 0,
            ),
            onDone = back,
        )
    }

    composable(Routes.ANALYTICS) {
        AnalyticsScreen(onPractise = { open(Routes.QUIZ) }, onBack = back)
    }
    composable(Routes.BOOKMARKS) {
        BookmarksScreen(
            bookmarkedIds = settingsState.value.bookmarkedTopicIds,
            onOpen = { open(Routes.content(it)) },
            onRemove = { id -> onUpdateSettings { it.copy(bookmarkedTopicIds = it.bookmarkedTopicIds - id) } },
            onBack = back,
        )
    }
    composable(Routes.DOWNLOADS) {
        DownloadsScreen(onOpenListen = { onOpenTab(TopLevelDestination.LISTEN) }, onBack = back)
    }
    composable(Routes.SETTINGS) {
        SettingsScreen(
            themeMode = settingsState.value.themeMode,
            onThemeSelected = { mode -> onUpdateSettings { it.copy(themeMode = mode) } },
            onShowOnboarding = { onUpdateSettings { it.copy(onboardingDone = false) } },
            onBack = back,
        )
    }
}

/** Shown when a route carries an argument that no longer matches anything. */
@Composable
private fun UnavailableScreen(onGoHome: () -> Unit) {
    ScreenColumn(title = stringResource(R.string.app_name), screenTag = "screen_unavailable") {
        ErrorState(
            message = stringResource(R.string.error_page),
            actionLabel = stringResource(R.string.action_go_home),
            onAction = onGoHome,
        )
    }
}

package com.ncertpathshala.ai.core.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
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
import com.ncertpathshala.ai.domain.model.AppSettings
import com.ncertpathshala.ai.domain.model.AuthState
import com.ncertpathshala.ai.domain.model.McqQuestion
import com.ncertpathshala.ai.domain.model.Score
import com.ncertpathshala.ai.domain.model.StudyPosition
import com.ncertpathshala.ai.domain.model.Subject
import com.ncertpathshala.ai.domain.model.SubjectArea
import com.ncertpathshala.ai.feature.ai.AiAssistantScreen
import com.ncertpathshala.ai.feature.ai.AiPracticeScreen
import com.ncertpathshala.ai.feature.ai.AiPracticeViewModel
import com.ncertpathshala.ai.feature.ai.AiViewModel
import com.ncertpathshala.ai.data.repository.dayOf
import com.ncertpathshala.ai.domain.exam.TestKind
import com.ncertpathshala.ai.domain.exam.dailyQuestions
import com.ncertpathshala.ai.feature.activity.ActivityLogViewModel
import com.ncertpathshala.ai.feature.analytics.AnalyticsScreen
import com.ncertpathshala.ai.feature.analytics.AnalyticsViewModel
import com.ncertpathshala.ai.feature.auth.AuthViewModel
import com.ncertpathshala.ai.feature.auth.ForgotPasswordScreen
import com.ncertpathshala.ai.feature.auth.LoginScreen
import com.ncertpathshala.ai.feature.auth.RegistrationScreen
import com.ncertpathshala.ai.feature.chapters.ChapterSelectionScreen
import com.ncertpathshala.ai.feature.classes.ClassSelectionScreen
import com.ncertpathshala.ai.feature.home.HomeActions
import com.ncertpathshala.ai.feature.home.HomeRoute
import com.ncertpathshala.ai.feature.learning.ChapterListViewModel
import com.ncertpathshala.ai.feature.learning.LoadContent
import com.ncertpathshala.ai.feature.learning.LoadState
import com.ncertpathshala.ai.feature.learning.PracticeQuestionsViewModel
import com.ncertpathshala.ai.feature.practice.ExamResultScreen
import com.ncertpathshala.ai.feature.practice.McqPracticeScreen
import com.ncertpathshala.ai.feature.practice.ExamScreen
import com.ncertpathshala.ai.feature.practice.ExamViewModel
import com.ncertpathshala.ai.feature.practice.PyqViewModel
import com.ncertpathshala.ai.feature.practice.QuizRun
import com.ncertpathshala.ai.feature.practice.TestHubScreen
import com.ncertpathshala.ai.feature.practice.TestHubViewModel
import com.ncertpathshala.ai.feature.practice.PracticeScreen
import com.ncertpathshala.ai.feature.practice.PreviousYearQuestionsScreen
import com.ncertpathshala.ai.feature.profile.AccountUiState
import com.ncertpathshala.ai.feature.profile.ProfileScreen
import com.ncertpathshala.ai.feature.profile.SettingsScreen
import com.ncertpathshala.ai.feature.subjects.SubjectSelectionScreen

/** The sign-out button and its confirmation. */
internal class SignOutActions(val request: () -> Unit, val confirm: () -> Unit, val cancel: () -> Unit)

/** Every destination inside the bottom navigation scaffold. */
internal fun NavGraphBuilder.pathshalaGraph(
    navController: NavHostController,
    // Read through State: NavHost keeps this builder, so a plain value would go stale.
    settingsState: State<AppSettings>,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    accountState: State<AccountUiState>,
    signOut: SignOutActions,
    log: ActivityLogViewModel,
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
            onSearch = { open(Routes.SEARCH) },
        )
    }
    audioGraph(settingsState, onUpdateSettings, open, back, onOpenTab)
    composable(TopLevelDestination.PRACTICE.route) { PracticeScreen(onOpen = open) }
    composable(TopLevelDestination.PROFILE.route) {
        ProfileScreen(
            settings = settingsState.value,
            account = accountState.value,
            onUpdateSettings = onUpdateSettings,
            onSignOut = signOut.request,
            onConfirmSignOut = signOut.confirm,
            onCancelSignOut = signOut.cancel,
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
            val viewModel: ChapterListViewModel = hiltViewModel()
            val state by viewModel.state.collectAsStateWithLifecycle()
            ChapterSelectionScreen(
                classLevel = classLevel,
                subject = subject,
                state = state,
                onRetry = viewModel::retry,
                onOpenChapter = { open(Routes.chapter(it)) },
                onBack = back,
            )
        }
    }
    learningGraph(navController, open, back)

    composable(Routes.AI_ASSISTANT) {
        val viewModel: AiViewModel = hiltViewModel()
        val chapters by viewModel.chapters.collectAsStateWithLifecycle()
        val chapterId by viewModel.chapterId.collectAsStateWithLifecycle()
        val state by viewModel.state.collectAsStateWithLifecycle()
        AiAssistantScreen(
            chapters = chapters,
            chapterId = chapterId,
            state = state,
            onSelectChapter = viewModel::selectChapter,
            onDraftChanged = viewModel::setDraft,
            onStyleSelected = viewModel::setStyle,
            onSend = viewModel::send,
            onSignIn = { open(Routes.LOGIN) },
            onBack = back,
        )
    }
    composable(Routes.PYQ) {
        val viewModel: PyqViewModel = hiltViewModel()
        val links by viewModel.links.collectAsStateWithLifecycle()
        PreviousYearQuestionsScreen(links = links, onBack = back)
    }
    composable(Routes.MOCK) {
        val viewModel: TestHubViewModel = hiltViewModel()
        val ui by viewModel.state.collectAsStateWithLifecycle()
        val failed by viewModel.failed.collectAsStateWithLifecycle()
        val started by viewModel.started.collectAsStateWithLifecycle()
        LaunchedEffect(started) {
            started?.let {
                viewModel.onOpened()
                open(Routes.exam(it))
            }
        }
        TestHubScreen(
            ui = ui,
            failed = failed,
            onStart = viewModel::start,
            onResume = { open(Routes.exam(it)) },
            onDiscard = viewModel::discard,
            onDailyQuiz = { open(Routes.QUIZ) },
            onPreviousPapers = { open(Routes.PYQ) },
            onBack = back,
        )
    }
    composable(Routes.EXAM) {
        val viewModel: ExamViewModel = hiltViewModel()
        val state by viewModel.state.collectAsStateWithLifecycle()
        ExamScreen(
            state = state,
            onSelect = viewModel::select,
            onClear = viewModel::clearAnswer,
            onToggleMark = viewModel::toggleMark,
            onGoTo = viewModel::goTo,
            onSubmit = viewModel::submit,
            onPersist = viewModel::persist,
            onBack = back,
        )
    }

    // The finished quiz is removed from the back stack so Back cannot resubmit it.
    fun showResult(from: String, run: QuizRun, kind: TestKind) {
        log.recordQuiz(run.id, kind, run.questions, run.answers)
        val score = run.score
        navController.navigate(Routes.result(score.correct, score.incorrect, score.unanswered)) {
            popUpTo(from) { inclusive = true }
        }
    }
    composable(Routes.QUIZ) {
        PracticeQuestions(back) { questions ->
            val daily = remember(questions) { dailyQuestions(questions, dayOf(System.currentTimeMillis())) }
            McqPracticeScreen(
                daily,
                onFinished = { showResult(Routes.QUIZ, it, TestKind.DAILY) },
                onBack = back,
                title = stringResource(R.string.test_kind_daily),
            )
        }
    }
    composable(Routes.AI_PRACTICE) {
        val viewModel: AiPracticeViewModel = hiltViewModel()
        val chapters by viewModel.chapters.collectAsStateWithLifecycle()
        val state by viewModel.state.collectAsStateWithLifecycle()
        AiPracticeScreen(
            chapters = chapters,
            state = state,
            onSelectChapter = viewModel::load,
            onFinished = { showResult(Routes.AI_PRACTICE, it, TestKind.AI_PRACTICE) },
            onBack = back,
        )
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
        val viewModel: AnalyticsViewModel = hiltViewModel()
        val ui by viewModel.state.collectAsStateWithLifecycle()
        val action by viewModel.action.collectAsStateWithLifecycle()
        LaunchedEffect(action.startedTest) {
            action.startedTest?.let {
                viewModel.onTestOpened()
                open(Routes.exam(it))
            }
        }
        AnalyticsScreen(
            ui = ui,
            action = action,
            targetMinutes = settingsState.value.dailyTargetMinutes,
            onPractise = { open(Routes.QUIZ) },
            onPractiseChapter = viewModel::practise,
            onReviseChapter = { open(Routes.chapter(it)) },
            onCreatePlaylist = viewModel::createPlaylist,
            onOpenLibrary = { open(Routes.AUDIO_LIBRARY) },
            onBack = back,
        )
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

@Composable
private fun PracticeQuestions(onBack: () -> Unit, content: @Composable (List<McqQuestion>) -> Unit) {
    val viewModel: PracticeQuestionsViewModel = hiltViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val current = state
    if (current is LoadState.Ready) {
        // Composed only once loaded, so the screen's saved answers can be restored.
        content(current.value)
    } else {
        ScreenColumn(stringResource(R.string.practice_title), "screen_loading_questions", onBack = onBack) {
            LoadContent(current, viewModel::retry) {}
        }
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

package com.ncertpathshala.ai.core.navigation

import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.ncertpathshala.ai.R
import com.ncertpathshala.ai.core.common.LoadingState
import com.ncertpathshala.ai.domain.model.AppSettings
import com.ncertpathshala.ai.feature.onboarding.OnboardingScreen
import com.ncertpathshala.ai.feature.profile.AccountUiState

/** Root layout: onboarding on first launch, then bottom navigation and the graph. */
@Composable
fun PathshalaApp(
    settings: AppSettings?,
    darkTheme: Boolean,
    saveFailed: Boolean,
    onSaveFailureShown: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    account: AccountUiState,
    onSignOut: () -> Unit,
    onRetrySync: () -> Unit,
) {
    // The tag lets UI tests confirm which theme is applied.
    Surface(modifier = Modifier.fillMaxSize().testTag(if (darkTheme) "theme_dark" else "theme_light")) {
        when {
            settings == null -> LoadingState(Modifier.safeDrawingPadding())
            !settings.onboardingDone -> OnboardingScreen(
                onFinish = { onUpdateSettings { it.copy(onboardingDone = true) } },
                modifier = Modifier.safeDrawingPadding(),
            )

            else -> MainScaffold(
                settings = settings,
                saveFailed = saveFailed,
                onSaveFailureShown = onSaveFailureShown,
                onUpdateSettings = onUpdateSettings,
                account = account,
                onSignOut = onSignOut,
                onRetrySync = onRetrySync,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MainScaffold(
    settings: AppSettings,
    saveFailed: Boolean,
    onSaveFailureShown: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    account: AccountUiState,
    onSignOut: () -> Unit,
    onRetrySync: () -> Unit,
    navController: NavHostController = rememberNavController(),
) {
    val settingsState = rememberUpdatedState(settings)
    val accountState = rememberUpdatedState(account)
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    var selectedTab by rememberSaveable { mutableStateOf(TopLevelDestination.HOME.route) }
    // Follows Back presses that land on another tab's first screen.
    LaunchedEffect(currentRoute) {
        if (TopLevelDestination.entries.any { it.route == currentRoute }) {
            selectedTab = checkNotNull(currentRoute)
        }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    val saveError = stringResource(R.string.error_save)
    LaunchedEffect(saveFailed) {
        if (saveFailed) {
            snackbarHostState.showSnackbar(saveError)
            onSaveFailureShown()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            PathshalaBottomBar(
                selectedRoute = selectedTab,
                onDestinationClick = { destination ->
                    navController.openTab(destination, reselected = destination.route == selectedTab)
                    selectedTab = destination.route
                },
            )
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = TopLevelDestination.HOME.route,
            modifier = Modifier
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding),
        ) {
            pathshalaGraph(
                navController = navController,
                settingsState = settingsState,
                onUpdateSettings = onUpdateSettings,
                accountState = accountState,
                onSignOut = onSignOut,
                onRetrySync = onRetrySync,
                onOpenTab = { destination ->
                    navController.openTab(destination, reselected = false)
                    // openTab restores the tab's saved screens. A button that names a tab must
                    // show its first screen, or "Audio learning" on Downloads would restore
                    // Downloads again and appear to do nothing.
                    navController.popBackStack(destination.route, inclusive = false)
                    selectedTab = destination.route
                },
            )
        }
    }
}

/**
 * Switches tabs, keeping each tab's screens. Choosing the current tab again, or
 * choosing Home, returns to that tab's first screen.
 */
private fun NavHostController.openTab(destination: TopLevelDestination, reselected: Boolean) {
    val home = TopLevelDestination.HOME.route
    if (destination.route == home) {
        popBackStack(home, inclusive = false, saveState = !reselected)
        return
    }
    if (reselected && popBackStack(destination.route, inclusive = false)) return
    navigate(destination.route) {
        popUpTo(home) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

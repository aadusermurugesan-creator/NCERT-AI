package com.ncertpathshala.ai.core.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.ncertpathshala.ai.feature.audio.ListenScreen
import com.ncertpathshala.ai.feature.home.HomeRoute
import com.ncertpathshala.ai.feature.learning.LearnScreen
import com.ncertpathshala.ai.feature.practice.PracticeScreen
import com.ncertpathshala.ai.feature.profile.ProfileScreen

/** Root layout: bottom navigation plus the navigation graph. */
@Composable
fun PathshalaApp(navController: NavHostController = rememberNavController()) {
    val backStackEntry by navController.currentBackStackEntryAsState()

    Scaffold(
        bottomBar = {
            PathshalaBottomBar(
                selectedRoute = backStackEntry?.destination?.route,
                onDestinationClick = navController::navigateToTopLevel,
            )
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = TopLevelDestination.HOME.route,
            modifier = Modifier.padding(innerPadding),
        ) {
            composable(TopLevelDestination.HOME.route) {
                HomeRoute(
                    onOpenLearn = { navController.navigateToTopLevel(TopLevelDestination.LEARN) },
                )
            }
            composable(TopLevelDestination.LEARN.route) { LearnScreen() }
            composable(TopLevelDestination.LISTEN.route) { ListenScreen() }
            composable(TopLevelDestination.PRACTICE.route) { PracticeScreen() }
            composable(TopLevelDestination.PROFILE.route) { ProfileScreen() }
        }
    }
}

/** Switches tabs without stacking duplicates, keeping each tab's state. */
private fun NavHostController.navigateToTopLevel(destination: TopLevelDestination) {
    navigate(destination.route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

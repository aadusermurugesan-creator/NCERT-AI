package com.ncertpathshala.ai.feature.practice

import androidx.compose.runtime.Composable
import com.ncertpathshala.ai.R
import com.ncertpathshala.ai.core.common.PlaceholderScreen

@Composable
fun PracticeScreen() {
    PlaceholderScreen(
        titleRes = R.string.nav_practice,
        messageRes = R.string.practice_later,
        screenTag = "screen_practice",
    )
}

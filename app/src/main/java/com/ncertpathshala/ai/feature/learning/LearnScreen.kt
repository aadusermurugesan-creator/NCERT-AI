package com.ncertpathshala.ai.feature.learning

import androidx.compose.runtime.Composable
import com.ncertpathshala.ai.R
import com.ncertpathshala.ai.core.common.PlaceholderScreen

@Composable
fun LearnScreen() {
    PlaceholderScreen(
        titleRes = R.string.nav_learn,
        messageRes = R.string.learn_later,
        screenTag = "screen_learn",
    )
}

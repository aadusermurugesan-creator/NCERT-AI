package com.ncertpathshala.ai.feature.audio

import androidx.compose.runtime.Composable
import com.ncertpathshala.ai.R
import com.ncertpathshala.ai.core.common.PlaceholderScreen

@Composable
fun ListenScreen() {
    PlaceholderScreen(
        titleRes = R.string.nav_listen,
        messageRes = R.string.listen_later,
        screenTag = "screen_listen",
    )
}

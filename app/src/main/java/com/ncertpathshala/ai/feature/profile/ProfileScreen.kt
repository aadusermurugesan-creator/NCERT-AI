package com.ncertpathshala.ai.feature.profile

import androidx.compose.runtime.Composable
import com.ncertpathshala.ai.R
import com.ncertpathshala.ai.core.common.PlaceholderScreen

@Composable
fun ProfileScreen() {
    PlaceholderScreen(
        titleRes = R.string.nav_profile,
        messageRes = R.string.profile_later,
        screenTag = "screen_profile",
    )
}

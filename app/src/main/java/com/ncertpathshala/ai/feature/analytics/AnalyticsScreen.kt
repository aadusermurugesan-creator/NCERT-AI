package com.ncertpathshala.ai.feature.analytics

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import com.ncertpathshala.ai.R
import com.ncertpathshala.ai.core.common.EmptyState
import com.ncertpathshala.ai.core.common.ScreenColumn
import com.ncertpathshala.ai.core.common.SecondaryButton

/** Empty until real study activity is recorded; no figures are invented. */
@Composable
fun AnalyticsScreen(onPractise: () -> Unit, onBack: () -> Unit) {
    ScreenColumn(stringResource(R.string.analytics_title), "screen_analytics", onBack = onBack) {
        EmptyState(message = stringResource(R.string.analytics_empty))
        SecondaryButton(
            text = stringResource(R.string.practice_quiz),
            onClick = onPractise,
            modifier = Modifier.testTag("analytics_practise"),
        )
    }
}

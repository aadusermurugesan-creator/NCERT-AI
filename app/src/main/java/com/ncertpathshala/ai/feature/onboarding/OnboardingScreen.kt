package com.ncertpathshala.ai.feature.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import com.ncertpathshala.ai.R
import com.ncertpathshala.ai.core.common.PrimaryButton
import com.ncertpathshala.ai.core.common.ScreenColumn

private val pages = listOf(
    R.string.onboarding_title_1 to R.string.onboarding_body_1,
    R.string.onboarding_title_2 to R.string.onboarding_body_2,
    R.string.onboarding_title_3 to R.string.onboarding_body_3,
)

@Composable
fun OnboardingScreen(onFinish: () -> Unit, modifier: Modifier = Modifier) {
    var page by rememberSaveable { mutableIntStateOf(0) }
    val (titleRes, bodyRes) = pages[page]
    val isLast = page == pages.lastIndex
    BackHandler(enabled = page > 0) { page-- }

    ScreenColumn(title = stringResource(titleRes), screenTag = "screen_onboarding", modifier = modifier) {
        Text(stringResource(bodyRes))
        Text(stringResource(R.string.onboarding_step, page + 1, pages.size))
        PrimaryButton(
            text = stringResource(if (isLast) R.string.onboarding_start else R.string.action_next),
            onClick = { if (isLast) onFinish() else page++ },
            modifier = Modifier.testTag("onboarding_next"),
        )
        if (!isLast) {
            TextButton(onClick = onFinish, modifier = Modifier.testTag("onboarding_skip")) {
                Text(stringResource(R.string.action_skip))
            }
        }
    }
}

package com.ncertpathshala.ai.feature.practice

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import com.ncertpathshala.ai.R
import com.ncertpathshala.ai.core.common.ScreenColumn
import com.ncertpathshala.ai.core.common.SecondaryButton
import com.ncertpathshala.ai.core.navigation.Routes

@Composable
fun PracticeScreen(onOpen: (String) -> Unit) {
    ScreenColumn(stringResource(R.string.practice_title), "screen_practice") {
        listOf(
            Routes.QUIZ to R.string.practice_quiz,
            Routes.AI_PRACTICE to R.string.ai_practice_title,
            Routes.PYQ to R.string.practice_pyq,
            Routes.MOCK to R.string.practice_mock,
            Routes.ANALYTICS to R.string.practice_analytics,
            Routes.AI_ASSISTANT to R.string.practice_ai,
        ).forEach { (route, label) ->
            SecondaryButton(
                text = stringResource(label),
                onClick = { onOpen(route) },
                modifier = Modifier.testTag("practice_$route"),
            )
        }
    }
}

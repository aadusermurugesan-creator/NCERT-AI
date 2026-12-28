package com.ncertpathshala.ai.feature.ai

import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import com.ncertpathshala.ai.R
import com.ncertpathshala.ai.core.common.EmptyState
import com.ncertpathshala.ai.core.common.PrimaryButton
import com.ncertpathshala.ai.core.common.ScreenColumn

/** Question box for the assistant. No AI service is connected, and it says so. */
@Composable
fun AiAssistantScreen(onBack: () -> Unit) {
    var question by rememberSaveable { mutableStateOf("") }
    var asked by rememberSaveable { mutableStateOf(false) }

    ScreenColumn(stringResource(R.string.ai_title), "screen_ai", onBack = onBack) {
        EmptyState(title = stringResource(R.string.coming_soon), message = stringResource(R.string.ai_note))
        OutlinedTextField(
            value = question,
            onValueChange = {
                question = it
                asked = false
            },
            label = { Text(stringResource(R.string.ai_question_label)) },
            isError = asked && question.isBlank(),
            supportingText = if (asked && question.isBlank()) {
                { Text(stringResource(R.string.ai_empty_question)) }
            } else {
                null
            },
            minLines = 3,
            modifier = Modifier.testTag("ai_question"),
        )
        PrimaryButton(
            text = stringResource(R.string.ai_send),
            onClick = { asked = true },
            modifier = Modifier.testTag("ai_send"),
        )
        if (asked && question.isNotBlank()) {
            EmptyState(
                title = stringResource(R.string.coming_soon),
                message = stringResource(R.string.ai_unavailable),
            )
        }
    }
}

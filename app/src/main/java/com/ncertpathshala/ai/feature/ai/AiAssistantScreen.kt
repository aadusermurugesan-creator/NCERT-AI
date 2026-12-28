package com.ncertpathshala.ai.feature.ai

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import com.ncertpathshala.ai.R
import com.ncertpathshala.ai.core.common.ChipGroup
import com.ncertpathshala.ai.core.common.EmptyState
import com.ncertpathshala.ai.core.common.LoadingState
import com.ncertpathshala.ai.core.common.PrimaryButton
import com.ncertpathshala.ai.core.common.SampleNotice
import com.ncertpathshala.ai.core.common.ScreenColumn
import com.ncertpathshala.ai.core.common.SecondaryButton
import com.ncertpathshala.ai.core.common.SectionCard
import com.ncertpathshala.ai.domain.model.AiError
import com.ncertpathshala.ai.domain.model.AnswerStyle
import com.ncertpathshala.ai.domain.model.ChapterItem
import com.ncertpathshala.ai.feature.learning.localized

@get:StringRes
internal val AiError.messageRes: Int
    get() = when (this) {
        AiError.NOT_CONFIGURED -> R.string.ai_error_not_configured
        AiError.SIGN_IN_REQUIRED -> R.string.ai_error_sign_in
        AiError.LIMIT_REACHED -> R.string.ai_error_limit
        AiError.NO_MATERIAL -> R.string.ai_error_no_material
        AiError.NETWORK -> R.string.auth_error_network
        AiError.REJECTED -> R.string.ai_error_rejected
        AiError.UNKNOWN -> R.string.auth_error_unknown
    }

private val AnswerStyle.labelRes: Int
    get() = when (this) {
        AnswerStyle.SIMPLE -> R.string.ai_style_simple
        AnswerStyle.EXAMPLE -> R.string.ai_style_example
        AnswerStyle.STEPS -> R.string.ai_style_steps
    }

@Composable
internal fun ChapterPicker(chapters: List<ChapterItem>, selected: String?, onSelect: (String) -> Unit) {
    SectionCard(stringResource(R.string.ai_choose_chapter)) {
        ChipGroup(
            options = chapters,
            selected = chapters.firstOrNull { it.id == selected },
            label = { it.title.localized() },
            tag = { "chapter_chip_${it.id}" },
            onSelect = { onSelect(it.id) },
        )
    }
}

/** Questions about one chapter, answered from its approved material. */
@Composable
fun AiAssistantScreen(
    chapters: List<ChapterItem>,
    chapterId: String,
    state: AssistantState,
    onSelectChapter: (String) -> Unit,
    onDraftChanged: (String) -> Unit,
    onStyleSelected: (AnswerStyle) -> Unit,
    onSend: () -> Unit,
    onSignIn: () -> Unit,
    onBack: () -> Unit,
) {
    ScreenColumn(stringResource(R.string.ai_title), "screen_ai", onBack = onBack) {
        Text(stringResource(R.string.ai_note))
        ChapterPicker(chapters, chapterId, onSelectChapter)
        state.exchanges.forEach { exchange ->
            SectionCard(exchange.question) {
                if (!exchange.answer.supported) {
                    Text(stringResource(R.string.ai_not_supported))
                } else {
                    if (exchange.answer.isSample) SampleNotice()
                    Text(exchange.answer.answer, style = MaterialTheme.typography.bodyLarge)
                    exchange.answer.sources.forEach {
                        Text(
                            stringResource(R.string.ai_source, it.title, it.edition, it.sourceRef),
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    Text(stringResource(R.string.ai_disclaimer), style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        if (chapterId.isEmpty()) {
            EmptyState(stringResource(R.string.ai_pick_first))
        } else {
            ChipGroup(
                options = AnswerStyle.entries,
                selected = state.style,
                label = { stringResource(it.labelRes) },
                tag = { "ai_style_${it.name}" },
                onSelect = onStyleSelected,
            )
            OutlinedTextField(
                value = state.draft,
                onValueChange = onDraftChanged,
                label = {
                    Text(
                        stringResource(
                            if (state.exchanges.isEmpty()) R.string.ai_question_label else R.string.ai_follow_up_label,
                        ),
                    )
                },
                isError = state.emptyQuestion,
                supportingText = if (state.emptyQuestion) {
                    { Text(stringResource(R.string.ai_empty_question)) }
                } else {
                    null
                },
                minLines = 3,
                modifier = Modifier.fillMaxWidth().testTag("ai_question"),
            )
            state.error?.let { error ->
                Text(
                    stringResource(error.messageRes),
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.testTag("ai_error"),
                )
                if (error == AiError.SIGN_IN_REQUIRED) {
                    SecondaryButton(text = stringResource(R.string.auth_login_title), onClick = onSignIn)
                }
            }
            if (state.sending) {
                LoadingState()
            } else {
                PrimaryButton(
                    text = stringResource(R.string.ai_send),
                    onClick = onSend,
                    modifier = Modifier.testTag("ai_send"),
                )
            }
        }
    }
}

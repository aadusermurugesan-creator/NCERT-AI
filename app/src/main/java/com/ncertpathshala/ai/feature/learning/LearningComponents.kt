package com.ncertpathshala.ai.feature.learning

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.ncertpathshala.ai.R
import com.ncertpathshala.ai.core.common.ErrorState
import com.ncertpathshala.ai.core.common.LoadingState
import com.ncertpathshala.ai.core.common.SecondaryButton
import com.ncertpathshala.ai.core.common.SectionCard
import com.ncertpathshala.ai.domain.model.ContentSection
import com.ncertpathshala.ai.domain.model.LocalizedText
import com.ncertpathshala.ai.domain.usecase.MAX_NOTE_LENGTH

/** The text in the language the app is showing. */
@Composable
fun LocalizedText.localized(): String = forLanguage(LocalConfiguration.current.locales[0].language)

@get:StringRes
internal val ContentSection.labelRes: Int
    get() = when (this) {
        ContentSection.SUMMARY -> R.string.section_summary
        ContentSection.ONE_LINE -> R.string.section_one_line
        ContentSection.SHORT -> R.string.section_short
        ContentSection.DETAILED -> R.string.section_detailed
        ContentSection.FACT -> R.string.section_fact
        ContentSection.DEFINITION -> R.string.section_definition
        ContentSection.FORMULA -> R.string.section_formula
        ContentSection.DATE_EVENT -> R.string.section_date_event
        ContentSection.EXAM_POINT -> R.string.section_exam_point
        ContentSection.REVISION -> R.string.section_revision
    }

@Composable
fun <T> LoadContent(state: LoadState<T>, onRetry: () -> Unit, content: @Composable (T) -> Unit) {
    when (state) {
        LoadState.Loading -> LoadingState()
        LoadState.Failed -> ErrorState(
            message = stringResource(R.string.error_load),
            actionLabel = stringResource(R.string.action_retry),
            onAction = onRetry,
        )

        is LoadState.Ready -> content(state.value)
    }
}

@Composable
fun SaveError(failed: Boolean) {
    if (failed) {
        Text(
            stringResource(R.string.error_save),
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.testTag("save_error"),
        )
    }
}

/**
 * A lesson page as a list, so that the reading position is an item number. That stays
 * valid when the language or screen size changes. Compose this only once the content
 * is loaded, so that [startIndex] can be applied.
 */
@Composable
fun ReadingColumn(
    title: String,
    screenTag: String,
    startIndex: Int,
    onPositionChanged: (Int) -> Unit,
    onBack: () -> Unit,
    content: LazyListScope.() -> Unit,
) {
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = startIndex)
    val report by rememberUpdatedState(onPositionChanged)
    LaunchedEffect(listState) {
        // The first value marks this screen as the one read most recently.
        snapshotFlow { listState.firstVisibleItemIndex }.collect { report(it) }
    }
    Box(
        modifier = Modifier.fillMaxSize().imePadding().testTag(screenTag),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier.widthIn(max = 640.dp).fillMaxSize().testTag("reading_list"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "header") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("action_back")) {
                        Icon(
                            painterResource(R.drawable.ic_back),
                            contentDescription = stringResource(R.string.action_back),
                        )
                    }
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineSmall,
                        modifier = Modifier.semantics { heading() },
                    )
                }
            }
            content()
        }
    }
}

/** The student's own note. The button appears only when there is a change to save. */
@Composable
fun NoteEditor(stored: String, onSave: (String) -> Unit) {
    var draft by rememberSaveable(stored) { mutableStateOf(stored) }
    SectionCard(stringResource(R.string.note_title)) {
        OutlinedTextField(
            value = draft,
            onValueChange = { draft = it.take(MAX_NOTE_LENGTH) },
            label = { Text(stringResource(R.string.note_label)) },
            minLines = 3,
            modifier = Modifier.fillMaxWidth().testTag("note_field"),
        )
        if (draft.trim() != stored) {
            SecondaryButton(
                text = stringResource(R.string.action_save),
                onClick = { onSave(draft) },
                modifier = Modifier.testTag("note_save"),
            )
        } else if (stored.isNotEmpty()) {
            Text(stringResource(R.string.profile_saved), modifier = Modifier.testTag("note_saved"))
        }
    }
}

package com.ncertpathshala.ai.feature.learning

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import com.ncertpathshala.ai.R
import com.ncertpathshala.ai.core.common.ChipGroup
import com.ncertpathshala.ai.core.common.EmptyState
import com.ncertpathshala.ai.core.common.SampleNotice
import com.ncertpathshala.ai.core.common.ScreenColumn
import com.ncertpathshala.ai.core.common.SecondaryButton
import com.ncertpathshala.ai.core.common.SectionCard
import com.ncertpathshala.ai.domain.model.ContentLink
import com.ncertpathshala.ai.domain.model.ItemKind
import com.ncertpathshala.ai.domain.model.ProfileLimits
import com.ncertpathshala.ai.domain.model.SearchFilter
import com.ncertpathshala.ai.domain.model.Subject
import com.ncertpathshala.ai.feature.home.labelRes

@get:StringRes
private val ItemKind.labelRes: Int
    get() = when (this) {
        ItemKind.CHAPTER -> R.string.kind_chapter
        ItemKind.TOPIC -> R.string.kind_topic
        ItemKind.NOTE -> R.string.kind_note
        ItemKind.QUESTION -> R.string.kind_question
    }

/** The kind of item, or for notes and questions the section it is listed in. */
@Composable
private fun ContentLink.kindLabel(): String = stringResource(section?.labelRes ?: kind.labelRes)

@Composable
fun SearchScreen(
    query: String,
    filter: SearchFilter,
    results: LoadState<List<ContentLink>>,
    onQueryChanged: (String) -> Unit,
    onFilterChanged: (SearchFilter) -> Unit,
    onRetry: () -> Unit,
    onOpen: (ContentLink) -> Unit,
    onBack: () -> Unit,
) {
    ScreenColumn(stringResource(R.string.search_title), "screen_search", onBack = onBack) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChanged,
            label = { Text(stringResource(R.string.search_label)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("search_field"),
        )
        SectionCard(stringResource(R.string.search_class_filter)) {
            // 0 stands for "any class".
            ChipGroup(
                options = listOf(0) + ProfileLimits.CLASS_LEVELS,
                selected = filter.classLevel ?: 0,
                label = {
                    if (it == 0) stringResource(R.string.search_any) else stringResource(R.string.class_label, it)
                },
                tag = { "search_class_$it" },
                onSelect = { onFilterChanged(filter.copy(classLevel = it.takeIf { level -> level > 0 })) },
            )
        }
        SectionCard(stringResource(R.string.search_subject_filter)) {
            ChipGroup(
                options = listOf<Subject?>(null) + Subject.entries,
                selected = filter.subject,
                label = { stringResource(it?.labelRes ?: R.string.search_any) },
                tag = { "search_subject_${it?.name ?: "ANY"}" },
                onSelect = { onFilterChanged(filter.copy(subject = it)) },
            )
        }
        if (query.isNotBlank()) {
            LoadContent(results, onRetry) { links ->
                if (links.isEmpty()) {
                    EmptyState(stringResource(R.string.search_empty))
                } else {
                    if (links.any { it.isSample }) SampleNotice()
                    links.forEach { link ->
                        SecondaryButton(
                            text = link.kindLabel() + ": " + link.title.localized(),
                            onClick = { onOpen(link) },
                            modifier = Modifier.testTag("result_${link.id}"),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun BookmarksScreen(
    state: LoadState<List<ContentLink>>,
    saveFailed: Boolean,
    onRetry: () -> Unit,
    onOpen: (ContentLink) -> Unit,
    onRemove: (ContentLink) -> Unit,
    onBack: () -> Unit,
) {
    ScreenColumn(stringResource(R.string.bookmarks_title), "screen_bookmarks", onBack = onBack) {
        SaveError(saveFailed)
        LoadContent(state, onRetry) { links ->
            if (links.isEmpty()) EmptyState(message = stringResource(R.string.bookmarks_empty))
            if (links.any { it.isSample }) SampleNotice()
            links.forEach { link ->
                SectionCard(link.title.localized()) {
                    Text(link.kindLabel())
                    SecondaryButton(
                        text = stringResource(R.string.action_open),
                        onClick = { onOpen(link) },
                        modifier = Modifier.testTag("bookmark_open_${link.id}"),
                    )
                    SecondaryButton(
                        text = stringResource(R.string.content_bookmark_remove),
                        onClick = { onRemove(link) },
                        modifier = Modifier.testTag("bookmark_remove_${link.id}"),
                    )
                }
            }
        }
    }
}

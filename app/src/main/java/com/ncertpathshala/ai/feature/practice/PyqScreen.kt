package com.ncertpathshala.ai.feature.practice

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import com.ncertpathshala.ai.R
import com.ncertpathshala.ai.core.common.ChipGroup
import com.ncertpathshala.ai.core.common.EmptyState
import com.ncertpathshala.ai.core.common.LoadingState
import com.ncertpathshala.ai.core.common.ScreenColumn
import com.ncertpathshala.ai.core.common.SecondaryButton
import com.ncertpathshala.ai.core.common.SectionCard
import com.ncertpathshala.ai.domain.exam.Exam
import com.ncertpathshala.ai.domain.pyq.AnswerKey
import com.ncertpathshala.ai.domain.pyq.LinkCheck
import com.ncertpathshala.ai.domain.pyq.PyqLink

/**
 * Links to official previous-year papers. No question is copied into the app, and a
 * link opens in the browser. [links] is null while the catalogue is being read.
 */
@Composable
fun PreviousYearQuestionsScreen(links: List<PyqLink>?, onBack: () -> Unit) {
    var exam by rememberSaveable { mutableStateOf(Exam.UPSC) }
    var year by rememberSaveable { mutableStateOf<String?>(null) }
    var openFailed by rememberSaveable { mutableStateOf(false) }
    val uriHandler = LocalUriHandler.current

    ScreenColumn(stringResource(R.string.pyq_title), "screen_pyq", onBack = onBack) {
        Text(stringResource(R.string.pyq_note))
        ExamPicker(exam) {
            exam = it
            year = null
        }
        if (openFailed) Text(stringResource(R.string.pyq_open_failed), color = MaterialTheme.colorScheme.error)
        if (links == null) {
            LoadingState()
            return@ScreenColumn
        }
        val mine = links.filter { it.category == exam }
        if (mine.isEmpty()) {
            EmptyState(stringResource(R.string.pyq_none_for, stringResource(exam.labelRes)))
            return@ScreenColumn
        }
        // Long lists are shown one year at a time; undated pages are always included.
        val years = mine.map { it.year }.filter { it.isNotBlank() }.distinct().sortedDescending()
        val chosen = year ?: years.firstOrNull()
        if (years.size > 1) {
            ChipGroup(
                options = years,
                selected = chosen,
                label = { it },
                tag = { "pyq_year_$it" },
                onSelect = { year = it },
            )
        }
        mine.filter { it.year == chosen || it.year.isBlank() }.forEach { link ->
            SectionCard(link.exam) {
                Text(listOf(link.body, link.year, link.paper).filter { it.isNotBlank() }.joinToString(" · "))
                Text(stringResource(documentLabel(link.docType)))
                Text(stringResource(R.string.pyq_key, stringResource(keyLabel(link.answerKey))))
                Text(
                    stringResource(checkLabel(link.check), link.checkedOn),
                    style = MaterialTheme.typography.bodySmall,
                )
                if (link.onSharedDrive) {
                    Text(stringResource(R.string.pyq_drive), style = MaterialTheme.typography.bodySmall)
                }
                SecondaryButton(
                    text = stringResource(R.string.pyq_open),
                    onClick = { openFailed = runCatching { uriHandler.openUri(link.url) }.isFailure },
                    modifier = Modifier.testTag("pyq_open_${link.id}"),
                )
            }
        }
    }
}

private fun documentLabel(type: String) = when (type) {
    "question_paper" -> R.string.pyq_doc_paper
    "answer_key" -> R.string.pyq_doc_key
    "answer_key_notice" -> R.string.pyq_doc_key_notice
    "index_page", "exam_page" -> R.string.pyq_doc_page
    else -> R.string.pyq_doc_other
}

private fun keyLabel(key: AnswerKey) = when (key) {
    AnswerKey.FINAL -> R.string.pyq_key_final
    AnswerKey.PROVISIONAL -> R.string.pyq_key_provisional
    AnswerKey.TIME_LIMITED -> R.string.pyq_key_limited
    AnswerKey.ACCESS_UNVERIFIED -> R.string.pyq_key_unverified
    AnswerKey.NOT_CONFIRMED -> R.string.pyq_key_unknown
}

private fun checkLabel(check: LinkCheck) = when (check) {
    LinkCheck.CONTENT_READ -> R.string.pyq_check_read
    LinkCheck.LINK_ON_OFFICIAL_PAGE -> R.string.pyq_check_listed
    LinkCheck.SEARCH_RESULT_ONLY -> R.string.pyq_check_search
}

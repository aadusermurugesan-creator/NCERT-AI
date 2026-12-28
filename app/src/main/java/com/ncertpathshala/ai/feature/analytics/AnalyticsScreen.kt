package com.ncertpathshala.ai.feature.analytics

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import com.ncertpathshala.ai.R
import com.ncertpathshala.ai.core.common.EmptyState
import com.ncertpathshala.ai.core.common.ErrorState
import com.ncertpathshala.ai.core.common.LoadingState
import com.ncertpathshala.ai.core.common.ScreenColumn
import com.ncertpathshala.ai.core.common.SecondaryButton
import com.ncertpathshala.ai.core.common.SectionCard
import com.ncertpathshala.ai.domain.analytics.MIN_ANSWERS_TO_JUDGE
import com.ncertpathshala.ai.domain.analytics.Performance
import com.ncertpathshala.ai.domain.analytics.REVISIT_AFTER_DAYS
import com.ncertpathshala.ai.domain.analytics.STRONG_FROM_PERCENT
import com.ncertpathshala.ai.domain.analytics.WEAK_BELOW_PERCENT
import com.ncertpathshala.ai.domain.analytics.recommend
import com.ncertpathshala.ai.domain.model.ChapterItem
import com.ncertpathshala.ai.domain.model.Subject
import com.ncertpathshala.ai.feature.home.labelRes
import com.ncertpathshala.ai.feature.learning.localized
import com.ncertpathshala.ai.feature.practice.numberText

/** The student's own recorded activity; nothing is estimated. */
@Composable
fun AnalyticsScreen(
    ui: AnalyticsUi,
    action: AnalyticsAction,
    targetMinutes: Int,
    onPractise: () -> Unit,
    onPractiseChapter: (String) -> Unit,
    onReviseChapter: (String) -> Unit,
    onCreatePlaylist: (String, List<String>, String) -> Unit,
    onOpenLibrary: () -> Unit,
    onBack: () -> Unit,
) {
    ScreenColumn(stringResource(R.string.analytics_title), "screen_analytics", onBack = onBack) {
        when (ui) {
            AnalyticsUi.Loading -> LoadingState()
            AnalyticsUi.Failed -> ErrorState(stringResource(R.string.error_page))
            is AnalyticsUi.Ready -> Dashboard(
                ui, action, targetMinutes, onPractiseChapter, onReviseChapter, onCreatePlaylist, onOpenLibrary,
            )
        }
        SecondaryButton(
            text = stringResource(R.string.practice_quiz),
            onClick = onPractise,
            modifier = Modifier.testTag("analytics_practise"),
        )
    }
}

@Composable
private fun Dashboard(
    ui: AnalyticsUi.Ready,
    action: AnalyticsAction,
    targetMinutes: Int,
    onPractiseChapter: (String) -> Unit,
    onReviseChapter: (String) -> Unit,
    onCreatePlaylist: (String, List<String>, String) -> Unit,
    onOpenLibrary: () -> Unit,
) {
    val summary = ui.summary
    if (summary.isEmpty) {
        EmptyState(stringResource(R.string.analytics_empty))
        return
    }
    SectionCard(stringResource(R.string.analytics_overall)) {
        Text(stringResource(R.string.analytics_lessons, summary.lessonsCompleted))
        Text(stringResource(R.string.analytics_attempted, summary.attempted))
        Text(stringResource(R.string.result_correct, summary.correct))
        Text(stringResource(R.string.result_incorrect, summary.incorrect))
        summary.accuracy?.let {
            Text(stringResource(R.string.analytics_accuracy, it), Modifier.testTag("analytics_accuracy"))
        }
    }

    SectionCard(stringResource(R.string.analytics_week)) {
        Text(stringResource(R.string.analytics_time_note))
        summary.week.forEach { day ->
            Text(
                stringResource(R.string.analytics_day, day.day, day.seconds / 60, day.questions, day.lessons),
            )
            LinearProgressIndicator(
                progress = { (day.seconds / (targetMinutes * 60f)).coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }

    if (summary.subjects.isNotEmpty()) {
        SectionCard(stringResource(R.string.analytics_subjects)) {
            summary.subjects.forEach { row ->
                val subject = Subject.entries.firstOrNull { it.name == row.id }
                Score(subject?.let { stringResource(it.labelRes) } ?: row.id, row)
            }
        }
    }
    val unknown = stringResource(R.string.analytics_removed_chapter)

    @Composable
    fun nameOf(chapterId: String) = ui.chapters.titleOf(chapterId) ?: unknown

    if (summary.chapters.isNotEmpty()) {
        SectionCard(stringResource(R.string.analytics_chapters)) {
            summary.chapters.forEach { Score(nameOf(it.id), it) }
        }
        SectionCard(stringResource(R.string.analytics_weak)) {
            Text(stringResource(R.string.analytics_weak_rule, WEAK_BELOW_PERCENT, MIN_ANSWERS_TO_JUDGE))
            if (summary.weak.isEmpty()) Text(stringResource(R.string.analytics_none))
            summary.weak.forEach { Score(nameOf(it.id), it) }
        }
        SectionCard(stringResource(R.string.analytics_strong)) {
            Text(stringResource(R.string.analytics_strong_rule, STRONG_FROM_PERCENT, MIN_ANSWERS_TO_JUDGE))
            if (summary.strong.isEmpty()) Text(stringResource(R.string.analytics_none))
            summary.strong.forEach { Score(nameOf(it.id), it) }
        }
    }

    if (summary.mockTests.isNotEmpty()) {
        SectionCard(stringResource(R.string.analytics_mocks)) {
            summary.mockTests.take(10).forEach { test ->
                Text(
                    stringResource(
                        R.string.analytics_mock_row,
                        test.label.localized(),
                        numberText(test.score),
                        numberText(test.maxScore),
                    ),
                )
            }
        }
    }

    val advice = recommend(summary, ui.completions, System.currentTimeMillis(), targetMinutes)
    SectionCard(stringResource(R.string.analytics_advice)) {
        Text(stringResource(R.string.analytics_advice_note))
        Text(
            if (advice.minutesLeft > 0) {
                stringResource(R.string.advice_time_left, advice.minutesLeft)
            } else {
                stringResource(R.string.advice_target_met)
            },
        )
        advice.practise.forEach { row ->
            val name = nameOf(row.id)
            SecondaryButton(
                text = stringResource(R.string.advice_practise, name, row.accuracy),
                onClick = { onPractiseChapter(row.id) },
                modifier = Modifier.testTag("advice_practise_${row.id}"),
            )
            SecondaryButton(
                text = stringResource(R.string.advice_revise, name),
                onClick = { onReviseChapter(row.id) },
                modifier = Modifier.testTag("advice_revise_${row.id}"),
            )
        }
        advice.revisit.forEach { id ->
            SecondaryButton(
                text = stringResource(R.string.advice_revisit, nameOf(id), REVISIT_AFTER_DAYS),
                onClick = { onReviseChapter(id) },
                modifier = Modifier.testTag("advice_revisit_$id"),
            )
        }
        val chapters = advice.playlistChapters.filter { id -> ui.chapters.any { it.id == id } }
        if (chapters.isNotEmpty()) {
            val name = stringResource(R.string.advice_playlist_name)
            val language = if (LocalConfiguration.current.locales[0].language == "ta") "ta" else "en"
            SecondaryButton(
                text = stringResource(R.string.advice_playlist),
                onClick = { onCreatePlaylist(name, chapters, language) },
                modifier = Modifier.testTag("advice_playlist"),
            )
        }
        if (action.playlistCreated) {
            Text(stringResource(R.string.advice_playlist_done))
            SecondaryButton(stringResource(R.string.advice_open_library), onOpenLibrary)
        }
        if (action.noQuestions) Text(stringResource(R.string.pattern_no_questions))
        if (action.failed) Text(stringResource(R.string.error_save), color = MaterialTheme.colorScheme.error)
    }
}

@Composable
private fun List<ChapterItem>.titleOf(id: String): String? = firstOrNull { it.id == id }?.title?.localized()

@Composable
private fun Score(name: String, row: Performance) {
    Text(stringResource(R.string.analytics_score_row, name, row.accuracy, row.correct, row.answered))
}

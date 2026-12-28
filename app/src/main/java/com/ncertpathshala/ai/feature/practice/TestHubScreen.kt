package com.ncertpathshala.ai.feature.practice

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import com.ncertpathshala.ai.R
import com.ncertpathshala.ai.core.common.ChipGroup
import com.ncertpathshala.ai.core.common.LoadingState
import com.ncertpathshala.ai.core.common.PrimaryButton
import com.ncertpathshala.ai.core.common.ScreenColumn
import com.ncertpathshala.ai.core.common.SecondaryButton
import com.ncertpathshala.ai.core.common.SectionCard
import com.ncertpathshala.ai.domain.exam.DEFAULT_SECONDS_PER_QUESTION
import com.ncertpathshala.ai.domain.exam.EXAM_PAPERS
import com.ncertpathshala.ai.domain.exam.Exam
import com.ncertpathshala.ai.domain.exam.ExamPaper
import com.ncertpathshala.ai.domain.exam.MarkingScheme
import com.ncertpathshala.ai.domain.exam.PATTERNS_CHECKED_ON
import com.ncertpathshala.ai.domain.exam.TestConfig
import com.ncertpathshala.ai.domain.exam.TestKind
import com.ncertpathshala.ai.domain.exam.chapterQuestions
import com.ncertpathshala.ai.domain.exam.fullSyllabusQuestions
import com.ncertpathshala.ai.domain.exam.label
import com.ncertpathshala.ai.domain.exam.subjectQuestions
import com.ncertpathshala.ai.domain.model.McqQuestion
import com.ncertpathshala.ai.domain.model.Subject
import com.ncertpathshala.ai.feature.home.labelRes
import com.ncertpathshala.ai.feature.learning.localized

/** Penalties offered for a custom test, as fractions of a question's marks. */
private val CUSTOM_PENALTIES = listOf(0 to 1, 1 to 4, 1 to 3, 1 to 2)
private val CUSTOM_MARKS = listOf(1, 2, 4)

/** Every timed test: examination patterns, and chapter, subject and full syllabus tests. */
@Composable
fun TestHubScreen(
    ui: TestHubUi?,
    failed: Boolean,
    onStart: (TestConfig, List<McqQuestion>) -> Unit,
    onResume: (String) -> Unit,
    onDiscard: (String) -> Unit,
    onDailyQuiz: () -> Unit,
    onPreviousPapers: () -> Unit,
    onBack: () -> Unit,
) {
    var exam by rememberSaveable { mutableStateOf(Exam.UPSC) }
    var marks by rememberSaveable { mutableIntStateOf(1) }
    var penalty by rememberSaveable { mutableIntStateOf(0) }

    ScreenColumn(stringResource(R.string.mock_title), "screen_mock", onBack = onBack) {
        if (failed) Text(stringResource(R.string.error_save), color = MaterialTheme.colorScheme.error)
        if (ui == null) {
            LoadingState()
            return@ScreenColumn
        }
        val running = ui.running
        if (running != null) {
            SectionCard(stringResource(R.string.exam_running_title)) {
                Text(testTitle(running.config))
                PrimaryButton(
                    text = stringResource(R.string.exam_resume),
                    onClick = { onResume(running.id) },
                    modifier = Modifier.testTag("exam_resume"),
                )
                SecondaryButton(
                    text = stringResource(R.string.exam_discard),
                    onClick = { onDiscard(running.id) },
                    modifier = Modifier.testTag("exam_discard"),
                )
            }
            return@ScreenColumn
        }

        Text(stringResource(R.string.mock_note))
        ExamPicker(exam) { exam = it }
        val papers = EXAM_PAPERS.filter { it.exam == exam }
        if (papers.isEmpty()) {
            Text(stringResource(R.string.pattern_unverified, stringResource(exam.labelRes)))
        }
        // The first paper that can be started carries the plain tag used by tests.
        val firstStartable = papers.firstOrNull { subjectQuestions(ui.bank, it.subjects).isNotEmpty() }
        papers.forEach { paper ->
            PaperCard(
                paper = paper,
                questions = subjectQuestions(ui.bank, paper.subjects),
                tag = if (paper == firstStartable) "mock_start" else "mock_start_${paper.id}",
                onStart = onStart,
            )
        }

        SectionCard(stringResource(R.string.custom_title)) {
            Text(stringResource(R.string.custom_note, DEFAULT_SECONDS_PER_QUESTION))
            Text(stringResource(R.string.custom_marks))
            ChipGroup(
                options = CUSTOM_MARKS,
                selected = marks,
                label = { it.toString() },
                tag = { "custom_marks_$it" },
                onSelect = { marks = it },
            )
            Text(stringResource(R.string.custom_penalty))
            val none = stringResource(R.string.penalty_none)
            ChipGroup(
                options = CUSTOM_PENALTIES.indices.toList(),
                selected = penalty,
                label = { index ->
                    val (top, bottom) = CUSTOM_PENALTIES[index]
                    if (top == 0) none else "$top/$bottom"
                },
                tag = { "custom_penalty_$it" },
                onSelect = { penalty = it },
            )
            val (top, bottom) = CUSTOM_PENALTIES[penalty]
            val marking = MarkingScheme(marks, 1, top, bottom)

            fun config(kind: TestKind, count: Int, subject: Subject? = null) = TestConfig(
                kind = kind,
                durationSeconds = count * DEFAULT_SECONDS_PER_QUESTION,
                marking = marking,
                subject = subject,
            )

            val everything = fullSyllabusQuestions(ui.bank, System.currentTimeMillis())
            if (everything.isEmpty()) {
                Text(stringResource(R.string.section_empty))
            } else {
                PrimaryButton(
                    text = stringResource(R.string.test_full, everything.size),
                    onClick = { onStart(config(TestKind.FULL, everything.size), everything) },
                    modifier = Modifier.testTag("test_full"),
                )
            }
            Subject.entries.forEach { subject ->
                val questions = subjectQuestions(ui.bank, setOf(subject))
                if (questions.isNotEmpty()) {
                    SecondaryButton(
                        text = stringResource(
                            R.string.test_subject,
                            stringResource(subject.labelRes),
                            questions.size,
                        ),
                        onClick = { onStart(config(TestKind.SUBJECT, questions.size, subject), questions) },
                        modifier = Modifier.testTag("test_subject_${subject.name}"),
                    )
                }
            }
            ui.chapters.forEach { chapter ->
                val questions = chapterQuestions(ui.bank, chapter.id)
                if (questions.isNotEmpty()) {
                    val title = chapter.title.localized()
                    SecondaryButton(
                        text = stringResource(R.string.test_chapter, title, questions.size),
                        onClick = {
                            val chosen = config(TestKind.CHAPTER, questions.size)
                            onStart(chosen.copy(label = chapter.title), questions)
                        },
                        modifier = Modifier.testTag("test_chapter_${chapter.id}"),
                    )
                }
            }
        }

        SecondaryButton(
            text = stringResource(R.string.practice_quiz),
            onClick = onDailyQuiz,
            modifier = Modifier.testTag("test_daily"),
        )
        SectionCard(stringResource(R.string.pyq_title)) {
            Text(stringResource(R.string.pyq_practice_none))
            SecondaryButton(
                text = stringResource(R.string.pyq_links),
                onClick = onPreviousPapers,
                modifier = Modifier.testTag("test_pyq"),
            )
        }
    }
}

@Composable
private fun PaperCard(
    paper: ExamPaper,
    questions: List<McqQuestion>,
    tag: String,
    onStart: (TestConfig, List<McqQuestion>) -> Unit,
) {
    val uriHandler = LocalUriHandler.current
    var openFailed by rememberSaveable(paper.id) { mutableStateOf(false) }
    SectionCard(paper.name) {
        Text(stringResource(R.string.pattern_facts, paper.cycle, paper.marks, paper.durationMinutes))
        Text(
            paper.questions?.let { stringResource(R.string.pattern_questions, it) }
                ?: stringResource(R.string.pattern_questions_unknown),
        )
        Text(
            if (paper.penaltyNumerator == 0) {
                stringResource(R.string.pattern_no_penalty)
            } else {
                stringResource(R.string.pattern_penalty, paper.penaltyNumerator, paper.penaltyDenominator)
            },
        )
        Text(
            stringResource(R.string.pattern_source, PATTERNS_CHECKED_ON),
            style = MaterialTheme.typography.bodySmall,
        )
        if (openFailed) Text(stringResource(R.string.pyq_open_failed))
        SecondaryButton(
            text = stringResource(R.string.pattern_open),
            onClick = { openFailed = runCatching { uriHandler.openUri(paper.sourceUrl) }.isFailure },
        )
        if (questions.isEmpty()) {
            Text(stringResource(R.string.pattern_no_questions))
        } else {
            val config = paper.practiceConfig(questions.size.coerceAtMost(paper.questions ?: questions.size))
            val used = questions.take(paper.questions ?: questions.size)
            PrimaryButton(
                text = stringResource(R.string.mock_start, used.size),
                onClick = { onStart(config, used) },
                modifier = Modifier.testTag(tag),
            )
        }
    }
}

/** The name of a test: its paper, chapter or subject, else its kind. */
@Composable
internal fun testTitle(config: TestConfig): String {
    val name = config.label?.localized()?.takeIf { it.isNotBlank() }
    val subject = config.subject
    return name ?: if (subject != null) {
        stringResource(subject.labelRes)
    } else {
        stringResource(kindLabel(config.kind))
    }
}

internal fun kindLabel(kind: TestKind) = when (kind) {
    TestKind.CHAPTER -> R.string.test_kind_chapter
    TestKind.SUBJECT -> R.string.test_kind_subject
    TestKind.FULL -> R.string.test_kind_full
    TestKind.DAILY -> R.string.test_kind_daily
    TestKind.MOCK -> R.string.test_kind_mock
    TestKind.QUIZ -> R.string.test_kind_daily
    TestKind.AI_PRACTICE -> R.string.ai_practice_title
    TestKind.AUDIO_QUIZ -> R.string.audio_type_7
}

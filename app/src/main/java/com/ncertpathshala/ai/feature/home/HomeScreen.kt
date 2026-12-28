package com.ncertpathshala.ai.feature.home

import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ncertpathshala.ai.R
import com.ncertpathshala.ai.core.common.ChipGroup
import com.ncertpathshala.ai.core.common.PrimaryButton
import com.ncertpathshala.ai.core.common.ScreenColumn
import com.ncertpathshala.ai.core.common.SecondaryButton
import com.ncertpathshala.ai.core.common.SectionCard
import com.ncertpathshala.ai.core.navigation.Routes
import com.ncertpathshala.ai.core.navigation.TopLevelDestination
import com.ncertpathshala.ai.domain.model.AppSettings
import com.ncertpathshala.ai.domain.model.Curriculum
import com.ncertpathshala.ai.domain.model.LastRead
import com.ncertpathshala.ai.domain.model.LessonProgress
import com.ncertpathshala.ai.domain.model.ProfileLimits
import com.ncertpathshala.ai.domain.model.SubjectArea
import com.ncertpathshala.ai.feature.learning.LoadState
import com.ncertpathshala.ai.feature.learning.StudyOverviewViewModel
import com.ncertpathshala.ai.feature.learning.localized

/** Where the dashboard can lead. */
class HomeActions(
    val open: (String) -> Unit,
    val openTab: (TopLevelDestination) -> Unit,
)

@Composable
fun HomeRoute(
    settings: AppSettings,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    actions: HomeActions,
) {
    val title = if (settings.studentName.isBlank()) {
        stringResource(R.string.home_welcome)
    } else {
        stringResource(R.string.home_welcome_name, settings.studentName)
    }
    ScreenColumn(title = title, screenTag = "screen_home") {
        Text(stringResource(R.string.tagline))
        TextButton(
            onClick = { actions.open(Routes.SETTINGS) },
            modifier = Modifier.testTag("home_open_settings"),
        ) {
            Text(stringResource(R.string.settings_title))
        }
        val today: TodayViewModel = hiltViewModel()
        val todaySeconds by today.seconds.collectAsStateWithLifecycle()
        DailyTarget(settings.dailyTargetMinutes, todaySeconds) { minutes ->
            onUpdateSettings { it.copy(dailyTargetMinutes = minutes) }
        }
        val overview: StudyOverviewViewModel = hiltViewModel()
        val study by overview.state.collectAsStateWithLifecycle()
        val overviewValue = (study as? LoadState.Ready)?.value
        ContinueLearning(settings, overviewValue?.lastRead, actions)
        CurriculumContent { curriculum -> CurriculumSections(curriculum, settings, actions) }
        ActivitySections(overviewValue?.progress, actions)
    }
}

@Composable
private fun DailyTarget(selected: Int, todaySeconds: Int?, onSelect: (Int) -> Unit) {
    SectionCard(stringResource(R.string.home_target_title)) {
        ChipGroup(
            options = ProfileLimits.DAILY_TARGETS,
            selected = selected,
            label = { stringResource(R.string.home_target_minutes, it) },
            tag = { "target_$it" },
            onSelect = onSelect,
        )
        if (todaySeconds != null) {
            Text(stringResource(R.string.home_target_note, todaySeconds / 60, selected))
        }
    }
}

@Composable
private fun ContinueLearning(settings: AppSettings, lastRead: LastRead?, actions: HomeActions) {
    SectionCard(stringResource(R.string.home_continue_title)) {
        val position = settings.lastPosition
        if (lastRead != null) {
            Text(lastRead.chapterTitle.localized())
            Text(
                stringResource(
                    R.string.home_continue_value,
                    lastRead.classLevel,
                    stringResource(lastRead.subject.labelRes),
                ),
            )
            PrimaryButton(
                text = stringResource(R.string.home_continue_open),
                onClick = { actions.open(Routes.resume(lastRead)) },
                modifier = Modifier.testTag("home_resume"),
            )
        } else if (position == null) {
            Text(stringResource(R.string.home_continue_empty))
        } else {
            Text(
                stringResource(
                    R.string.home_continue_value,
                    position.classLevel,
                    stringResource(position.subject.labelRes),
                ),
            )
            PrimaryButton(
                text = stringResource(R.string.home_continue_open),
                onClick = { actions.open(Routes.chapters(position.classLevel, position.subject)) },
                modifier = Modifier.testTag("home_resume"),
            )
        }
        SecondaryButton(
            text = stringResource(R.string.search_title),
            onClick = { actions.open(Routes.SEARCH) },
            modifier = Modifier.testTag("home_search"),
        )
        SecondaryButton(
            text = stringResource(R.string.home_open_learn),
            onClick = { actions.openTab(TopLevelDestination.LEARN) },
            modifier = Modifier.testTag("home_open_learn"),
        )
    }
}

@Composable
private fun CurriculumSections(curriculum: Curriculum, settings: AppSettings, actions: HomeActions) {
    SectionCard(stringResource(R.string.home_classes_title)) {
        ChipGroup(
            options = curriculum.classLevels,
            selected = settings.preferredClass,
            label = { stringResource(R.string.class_label, it) },
            tag = { "home_class_$it" },
            onSelect = { actions.open(Routes.subjects(it)) },
        )
    }
    SectionCard(stringResource(R.string.home_subjects_title)) {
        SubjectArea.entries.forEach { area ->
            SecondaryButton(
                text = stringResource(area.labelRes),
                onClick = {
                    val classLevel = settings.preferredClass
                    actions.open(
                        if (classLevel == null) Routes.areaClasses(area) else Routes.subjects(classLevel, area),
                    )
                },
                modifier = Modifier.testTag("home_area_${area.name}"),
            )
        }
    }
}

@Composable
private fun ActivitySections(progress: LessonProgress?, actions: HomeActions) {
    SectionCard(stringResource(R.string.home_listen_title)) {
        SecondaryButton(
            text = stringResource(R.string.listen_title),
            onClick = { actions.openTab(TopLevelDestination.LISTEN) },
            modifier = Modifier.testTag("home_listen"),
        )
    }
    SectionCard(stringResource(R.string.home_quiz_title)) {
        Text(stringResource(R.string.home_quiz_note))
        SecondaryButton(
            text = stringResource(R.string.practice_quiz),
            onClick = { actions.open(Routes.QUIZ) },
            modifier = Modifier.testTag("home_quiz"),
        )
    }
    SectionCard(stringResource(R.string.practice_title)) {
        SecondaryButton(
            text = stringResource(R.string.practice_pyq),
            onClick = { actions.open(Routes.PYQ) },
            modifier = Modifier.testTag("home_pyq"),
        )
        SecondaryButton(
            text = stringResource(R.string.practice_mock),
            onClick = { actions.open(Routes.MOCK) },
            modifier = Modifier.testTag("home_mock"),
        )
        SecondaryButton(
            text = stringResource(R.string.practice_ai),
            onClick = { actions.open(Routes.AI_ASSISTANT) },
            modifier = Modifier.testTag("home_ai"),
        )
    }
    SectionCard(stringResource(R.string.home_progress_title)) {
        if (progress != null) {
            Text(
                stringResource(R.string.home_progress_value, progress.completed, progress.total),
                modifier = Modifier.testTag("home_progress"),
            )
        }
        SecondaryButton(
            text = stringResource(R.string.practice_analytics),
            onClick = { actions.open(Routes.ANALYTICS) },
            modifier = Modifier.testTag("home_analytics"),
        )
    }
}

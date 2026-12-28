package com.ncertpathshala.ai.feature.subjects

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import com.ncertpathshala.ai.R
import com.ncertpathshala.ai.core.common.ScreenColumn
import com.ncertpathshala.ai.core.common.SecondaryButton
import com.ncertpathshala.ai.domain.model.Subject
import com.ncertpathshala.ai.domain.model.SubjectArea
import com.ncertpathshala.ai.feature.home.CurriculumContent
import com.ncertpathshala.ai.feature.home.labelRes

/** Lists the subjects of one class, optionally limited to one [area]. */
@Composable
fun SubjectSelectionScreen(
    classLevel: Int,
    area: SubjectArea?,
    onSubjectSelected: (Subject) -> Unit,
    onBack: () -> Unit,
) {
    ScreenColumn(stringResource(R.string.subjects_title), "screen_subjects", onBack = onBack) {
        Text(stringResource(R.string.class_label, classLevel))
        CurriculumContent { curriculum ->
            curriculum.subjectsByArea
                .filterKeys { area == null || it == area }
                .forEach { (subjectArea, subjects) ->
                    Text(stringResource(subjectArea.labelRes), style = MaterialTheme.typography.titleMedium)
                    subjects.forEach { subject ->
                        SecondaryButton(
                            text = stringResource(subject.labelRes),
                            onClick = { onSubjectSelected(subject) },
                            modifier = Modifier.testTag("subject_${subject.name}"),
                        )
                    }
                }
        }
    }
}

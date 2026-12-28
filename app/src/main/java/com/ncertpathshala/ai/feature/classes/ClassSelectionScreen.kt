package com.ncertpathshala.ai.feature.classes

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import com.ncertpathshala.ai.R
import com.ncertpathshala.ai.core.common.ScreenColumn
import com.ncertpathshala.ai.core.common.SecondaryButton
import com.ncertpathshala.ai.feature.home.CurriculumContent

@Composable
fun ClassSelectionScreen(
    screenTag: String,
    onClassSelected: (Int) -> Unit,
    onBack: (() -> Unit)? = null,
    onSearch: (() -> Unit)? = null,
) {
    ScreenColumn(stringResource(R.string.classes_title), screenTag, onBack = onBack) {
        if (onSearch != null) {
            SecondaryButton(
                text = stringResource(R.string.search_title),
                onClick = onSearch,
                modifier = Modifier.testTag("learn_search"),
            )
        }
        CurriculumContent { curriculum ->
            curriculum.classLevels.forEach { level ->
                SecondaryButton(
                    text = stringResource(R.string.class_label, level),
                    onClick = { onClassSelected(level) },
                    modifier = Modifier.testTag("class_$level"),
                )
            }
        }
    }
}

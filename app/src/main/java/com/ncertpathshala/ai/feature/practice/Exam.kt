package com.ncertpathshala.ai.feature.practice

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.ncertpathshala.ai.R
import com.ncertpathshala.ai.core.common.ChipGroup
import com.ncertpathshala.ai.core.common.SectionCard

/** Target examinations from the product brief. Their patterns arrive in Phase 8. */
enum class Exam(@StringRes val labelRes: Int) {
    UPSC(R.string.exam_upsc),
    TNPSC(R.string.exam_tnpsc),
    STATE_PSC(R.string.exam_state_psc),
    SSC(R.string.exam_ssc),
    RAILWAY(R.string.exam_railway),
    BANKING(R.string.exam_banking),
    DEFENCE(R.string.exam_defence),
    POLICE(R.string.exam_police),
    TEACHING(R.string.exam_teaching),
}

@Composable
internal fun ExamPicker(selected: Exam, onSelect: (Exam) -> Unit) {
    SectionCard(stringResource(R.string.exam_choose)) {
        ChipGroup(
            options = Exam.entries,
            selected = selected,
            label = { stringResource(it.labelRes) },
            tag = { "exam_${it.name}" },
            onSelect = onSelect,
        )
    }
}

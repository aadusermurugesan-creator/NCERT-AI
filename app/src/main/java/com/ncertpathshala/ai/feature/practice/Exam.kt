package com.ncertpathshala.ai.feature.practice

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.ncertpathshala.ai.R
import com.ncertpathshala.ai.core.common.ChipGroup
import com.ncertpathshala.ai.core.common.SectionCard
import com.ncertpathshala.ai.domain.exam.Exam

@get:StringRes
internal val Exam.labelRes: Int
    get() = when (this) {
        Exam.UPSC -> R.string.exam_upsc
        Exam.TNPSC -> R.string.exam_tnpsc
        Exam.STATE_PSC -> R.string.exam_state_psc
        Exam.SSC -> R.string.exam_ssc
        Exam.RAILWAY -> R.string.exam_railway
        Exam.BANKING -> R.string.exam_banking
        Exam.DEFENCE -> R.string.exam_defence
        Exam.POLICE -> R.string.exam_police
        Exam.TEACHING -> R.string.exam_teaching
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

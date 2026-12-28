package com.ncertpathshala.ai.feature.visuals

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.ncertpathshala.ai.R
import com.ncertpathshala.ai.core.common.EmptyState
import com.ncertpathshala.ai.core.common.SampleNotice
import com.ncertpathshala.ai.core.common.ScreenColumn
import com.ncertpathshala.ai.feature.learning.VisualsUi
import com.ncertpathshala.ai.feature.learning.localized

/** All timelines and diagrams of one chapter. */
@Composable
fun VisualsScreen(ui: VisualsUi, onBack: () -> Unit) {
    ScreenColumn(stringResource(R.string.visuals_title), "screen_visuals", onBack = onBack) {
        val chapter = ui.chapter
        if (chapter == null) {
            EmptyState(stringResource(R.string.error_page))
            return@ScreenColumn
        }
        if (chapter.source.isSample) SampleNotice()
        Text(chapter.title.localized())
        if (ui.visuals.isEmpty()) EmptyState(stringResource(R.string.section_empty))
        ui.visuals.forEach { VisualDiagram(it) }
    }
}

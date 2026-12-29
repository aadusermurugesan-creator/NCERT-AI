package com.ncertpathshala.ai.feature.reader

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import com.ncertpathshala.ai.R
import com.ncertpathshala.ai.core.common.ChipGroup
import com.ncertpathshala.ai.core.common.LoadingState
import com.ncertpathshala.ai.core.common.PrimaryButton
import com.ncertpathshala.ai.core.common.ScreenColumn
import com.ncertpathshala.ai.core.common.SecondaryButton

private val SPEEDS = listOf(0.75f, 1f, 1.25f, 1.5f)

@Composable
fun PdfReaderScreen(
    state: PdfReaderState,
    onOpen: (Uri) -> Unit,
    onPlay: () -> Unit,
    onPause: () -> Unit,
    onPage: (Int) -> Unit,
    onSpeed: (Float) -> Unit,
    onBack: () -> Unit,
) {
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onOpen(uri)
    }
    // Reading stops if Android suspends the app, so keep the screen awake meanwhile.
    val view = LocalView.current
    DisposableEffect(state.playing) {
        view.keepScreenOn = state.playing
        onDispose { view.keepScreenOn = false }
    }
    ScreenColumn(stringResource(R.string.pdf_title), "screen_pdf_reader", onBack = onBack) {
        Text(stringResource(R.string.pdf_hint), style = MaterialTheme.typography.bodySmall)
        SecondaryButton(
            text = stringResource(R.string.pdf_choose),
            onClick = { picker.launch(arrayOf("application/pdf")) },
            modifier = Modifier.testTag("pdf_choose"),
        )
        if (state.loading) LoadingState()
        state.problem?.let { Text(stringResource(it), color = MaterialTheme.colorScheme.error) }
        if (state.pages.isNotEmpty()) {
            Text(stringResource(R.string.pdf_page, state.page + 1, state.pages.size))
            PrimaryButton(
                text = stringResource(if (state.playing) R.string.pdf_pause else R.string.player_play),
                onClick = if (state.playing) onPause else onPlay,
                modifier = Modifier.testTag("pdf_play"),
            )
            SecondaryButton(stringResource(R.string.pdf_previous), { onPage(state.page - 1) })
            SecondaryButton(stringResource(R.string.pdf_next), { onPage(state.page + 1) })
            ChipGroup(
                options = SPEEDS,
                selected = state.speed,
                label = { "${it}x" },
                tag = { "pdf_speed_$it" },
                onSelect = onSpeed,
            )
            Text(state.pages[state.page].trim().ifEmpty { stringResource(R.string.pdf_blank_page) })
        }
    }
}

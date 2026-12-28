package com.ncertpathshala.ai.feature.audio

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.ncertpathshala.ai.R
import com.ncertpathshala.ai.core.common.ChipGroup
import com.ncertpathshala.ai.core.common.EmptyState
import com.ncertpathshala.ai.core.common.ScreenColumn
import com.ncertpathshala.ai.core.common.SecondaryButton
import com.ncertpathshala.ai.core.common.SectionCard
import com.ncertpathshala.ai.domain.model.ProfileLimits

private val audioTypes = listOf(
    R.string.audio_type_1,
    R.string.audio_type_2,
    R.string.audio_type_3,
    R.string.audio_type_4,
    R.string.audio_type_5,
    R.string.audio_type_6,
    R.string.audio_type_7,
    R.string.audio_type_8,
    R.string.audio_type_9,
)

@Composable
fun ListenScreen(onOpenPlayer: () -> Unit, onOpenDownloads: () -> Unit) {
    ScreenColumn(stringResource(R.string.listen_title), "screen_listen") {
        SectionCard(stringResource(R.string.coming_soon)) {
            Text(stringResource(R.string.listen_note))
            audioTypes.forEach { Text("• " + stringResource(it)) }
        }
        SecondaryButton(
            text = stringResource(R.string.listen_open_player),
            onClick = onOpenPlayer,
            modifier = Modifier.testTag("listen_player"),
        )
        SecondaryButton(
            text = stringResource(R.string.listen_open_downloads),
            onClick = onOpenDownloads,
            modifier = Modifier.testTag("listen_downloads"),
        )
    }
}

/** Player layout. Transport buttons are disabled because there is no audio. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PlayerScreen(speed: Float, onSpeedSelected: (Float) -> Unit, onBack: () -> Unit) {
    ScreenColumn(stringResource(R.string.player_title), "screen_player", onBack = onBack) {
        EmptyState(
            title = stringResource(R.string.coming_soon),
            message = stringResource(R.string.player_empty),
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(R.string.player_back, R.string.player_play, R.string.player_forward).forEach { label ->
                Button(onClick = {}, enabled = false) { Text(stringResource(label)) }
            }
        }
        SectionCard(stringResource(R.string.player_speed)) {
            ChipGroup(
                options = ProfileLimits.PLAYBACK_SPEEDS,
                selected = speed,
                label = { stringResource(R.string.player_speed_value, it.toString().removeSuffix(".0")) },
                tag = { "speed_$it" },
                onSelect = onSpeedSelected,
            )
        }
    }
}

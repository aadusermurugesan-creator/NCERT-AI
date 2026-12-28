package com.ncertpathshala.ai.feature.audio

import android.content.ActivityNotFoundException
import android.content.Intent
import android.speech.tts.TextToSpeech
import androidx.annotation.StringRes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import com.ncertpathshala.ai.R
import com.ncertpathshala.ai.core.common.SecondaryButton
import com.ncertpathshala.ai.data.audio.AudioProblem
import com.ncertpathshala.ai.domain.audio.AudioCategory
import com.ncertpathshala.ai.domain.audio.LessonId
import com.ncertpathshala.ai.domain.model.ChapterItem
import com.ncertpathshala.ai.feature.learning.localized

@get:StringRes
internal val AudioCategory.labelRes: Int
    get() = when (this) {
        AudioCategory.CHAPTER -> R.string.audio_type_1
        AudioCategory.TOPICS -> R.string.audio_type_2
        AudioCategory.NOTES -> R.string.audio_type_3
        AudioCategory.FACTS -> R.string.audio_type_4
        AudioCategory.QA -> R.string.audio_type_5
        AudioCategory.FORMULAS -> R.string.audio_type_6
        AudioCategory.REVISION -> R.string.audio_type_9
    }

@StringRes
internal fun languageLabel(language: String): Int =
    if (language == "ta") R.string.language_tamil else R.string.language_english

/** "Chapter · kind · language", in the language of the screen. */
@Composable
internal fun lessonLabel(id: LessonId?, chapters: List<ChapterItem>): String {
    if (id == null) return stringResource(R.string.audio_unknown_lesson)
    val chapter = chapters.firstOrNull { it.id == id.chapterId }?.title?.localized()
        ?: stringResource(R.string.audio_unknown_lesson)
    return listOf(chapter, stringResource(id.category.labelRes), stringResource(languageLabel(id.language)))
        .joinToString(" · ")
}

/** What went wrong, with a way to install a missing voice. */
@Composable
internal fun AudioProblemMessage(problem: AudioProblem?) {
    if (problem == null) return
    val context = LocalContext.current
    Text(
        text = stringResource(
            when (problem) {
                AudioProblem.VOICE_MISSING -> R.string.audio_error_voice
                AudioProblem.ENGINE_UNAVAILABLE -> R.string.audio_error_engine
                AudioProblem.NO_CONTENT -> R.string.audio_error_no_content
                AudioProblem.FAILED -> R.string.audio_error_failed
            },
        ),
        color = MaterialTheme.colorScheme.error,
        modifier = Modifier.testTag("audio_error"),
    )
    if (problem == AudioProblem.VOICE_MISSING) {
        SecondaryButton(
            text = stringResource(R.string.audio_install_voice),
            onClick = {
                try {
                    context.startActivity(Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA))
                } catch (_: ActivityNotFoundException) {
                    // The message already says where to add the voice by hand.
                }
            },
        )
    }
}

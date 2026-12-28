package com.ncertpathshala.ai.di

import android.content.Context
import android.os.SystemClock
import com.ncertpathshala.ai.data.audio.AudioLibrary
import com.ncertpathshala.ai.data.audio.ContentLessonScripts
import com.ncertpathshala.ai.data.audio.LessonRecords
import com.ncertpathshala.ai.data.audio.LessonScripts
import com.ncertpathshala.ai.data.audio.RoomLessonRecords
import com.ncertpathshala.ai.data.audio.SpeechSynthesizer
import com.ncertpathshala.ai.data.audio.TtsEngine
import com.ncertpathshala.ai.domain.audio.SleepTimer
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.io.File
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AudioModule {
    @Provides
    fun synthesizer(engine: TtsEngine): SpeechSynthesizer = engine

    @Provides
    fun scripts(scripts: ContentLessonScripts): LessonScripts = scripts

    @Provides
    fun records(records: RoomLessonRecords): LessonRecords = records

    /** Single, because its lock keeps generation and deletion apart. */
    @Provides
    @Singleton
    fun library(
        @ApplicationContext context: Context,
        synthesizer: SpeechSynthesizer,
        records: LessonRecords,
        scripts: LessonScripts,
    ): AudioLibrary = AudioLibrary(File(context.filesDir, "audio"), synthesizer, records, scripts)

    @Provides
    @Singleton
    fun sleepTimer(): SleepTimer = SleepTimer(SystemClock::elapsedRealtime)
}

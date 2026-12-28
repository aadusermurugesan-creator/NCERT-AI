package com.ncertpathshala.ai.di

import android.content.Context
import com.ncertpathshala.ai.core.database.AudioDao
import com.ncertpathshala.ai.core.database.ContentDao
import com.ncertpathshala.ai.core.database.PathshalaDatabase
import com.ncertpathshala.ai.core.database.RecordsDao
import com.ncertpathshala.ai.core.database.StudyDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides
    @Singleton
    fun database(@ApplicationContext context: Context): PathshalaDatabase = PathshalaDatabase.build(context)

    @Provides
    fun contentDao(database: PathshalaDatabase): ContentDao = database.contentDao()

    @Provides
    fun studyDao(database: PathshalaDatabase): StudyDao = database.studyDao()

    @Provides
    fun audioDao(database: PathshalaDatabase): AudioDao = database.audioDao()

    @Provides
    fun recordsDao(database: PathshalaDatabase): RecordsDao = database.recordsDao()
}

package com.ncertpathshala.ai.di

import com.ncertpathshala.ai.data.repository.DataStoreSettingsRepository
import com.ncertpathshala.ai.data.repository.RoomContentRepository
import com.ncertpathshala.ai.data.repository.RoomCurriculumRepository
import com.ncertpathshala.ai.data.repository.RoomStudyRepository
import com.ncertpathshala.ai.domain.repository.ContentRepository
import com.ncertpathshala.ai.domain.repository.CurriculumRepository
import com.ncertpathshala.ai.domain.repository.PersonalDataStore
import com.ncertpathshala.ai.domain.repository.SettingsRepository
import com.ncertpathshala.ai.domain.repository.StudyRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
    @Binds
    abstract fun bindCurriculumRepository(implementation: RoomCurriculumRepository): CurriculumRepository

    @Binds
    abstract fun bindContentRepository(implementation: RoomContentRepository): ContentRepository

    @Binds
    abstract fun bindStudyRepository(implementation: RoomStudyRepository): StudyRepository

    @Binds
    abstract fun bindPersonalDataStore(implementation: RoomStudyRepository): PersonalDataStore

    @Binds
    abstract fun bindSettingsRepository(implementation: DataStoreSettingsRepository): SettingsRepository
}

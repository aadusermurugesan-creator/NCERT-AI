package com.ncertpathshala.ai.di

import com.ncertpathshala.ai.data.repository.DataStoreSettingsRepository
import com.ncertpathshala.ai.data.repository.StaticCurriculumRepository
import com.ncertpathshala.ai.domain.repository.CurriculumRepository
import com.ncertpathshala.ai.domain.repository.SettingsRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
    @Binds
    abstract fun bindCurriculumRepository(
        implementation: StaticCurriculumRepository,
    ): CurriculumRepository

    @Binds
    abstract fun bindSettingsRepository(
        implementation: DataStoreSettingsRepository,
    ): SettingsRepository
}

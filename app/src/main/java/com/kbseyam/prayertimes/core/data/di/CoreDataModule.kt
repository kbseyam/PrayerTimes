package com.kbseyam.prayertimes.core.data.di

import com.kbseyam.prayertimes.core.data.repository.SavedCitiesRepository
import com.kbseyam.prayertimes.core.data.repository.SavedCitiesRepositoryImpl
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class CoreDataModule {
    @Binds
    @Singleton
    abstract fun bindSavedCitiesRepository(
        impl: SavedCitiesRepositoryImpl,
    ): SavedCitiesRepository
}

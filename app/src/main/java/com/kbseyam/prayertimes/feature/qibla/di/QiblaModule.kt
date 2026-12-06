package com.kbseyam.prayertimes.feature.qibla.di

import com.kbseyam.prayertimes.feature.qibla.data.repository.QiblaRepositoryImpl
import com.kbseyam.prayertimes.feature.qibla.domain.repository.QiblaRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class QiblaModule {

    @Binds
    @Singleton
    abstract fun bindQiblaRepository(
        impl: QiblaRepositoryImpl,
    ): QiblaRepository
}

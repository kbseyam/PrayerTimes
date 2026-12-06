package com.kbseyam.prayertimes.feature.savedcities.domain.usecase

import com.kbseyam.prayertimes.core.data.repository.SavedCitiesRepository
import com.kbseyam.prayertimes.core.database.entity.CityEntity
import com.kbseyam.prayertimes.core.di.IoDispatcher
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import javax.inject.Inject

class RemoveSavedCityUseCase @Inject constructor(
    private val savedCitiesRepository: SavedCitiesRepository,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) {
    suspend operator fun invoke(cityId: Int) = withContext(ioDispatcher) {
        savedCitiesRepository.removeSavedCity(cityId)
    }
}

class MoveSavedCityUseCase @Inject constructor(
    private val savedCitiesRepository: SavedCitiesRepository,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) {
    suspend operator fun invoke(cityId: Int, moveUp: Boolean) = withContext(ioDispatcher) {
        savedCitiesRepository.moveSavedCity(cityId = cityId, moveUp = moveUp)
    }
}

class SetPrimaryCityUseCase @Inject constructor(
    private val savedCitiesRepository: SavedCitiesRepository,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) {
    suspend operator fun invoke(city: CityEntity) = withContext(ioDispatcher) {
        savedCitiesRepository.selectPrimaryManualCity(city)
    }
}

package com.kbseyam.prayertimes.feature.citysearch.domain.usecase

import com.kbseyam.prayertimes.core.database.entity.CityEntity
import com.kbseyam.prayertimes.core.di.IoDispatcher
import com.kbseyam.prayertimes.feature.citysearch.domain.repository.CitySearchRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import javax.inject.Inject

class SelectManualCityUseCase @Inject constructor(
    private val citySearchRepository: CitySearchRepository,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) {
    suspend operator fun invoke(city: CityEntity) = withContext(ioDispatcher) {
        citySearchRepository.selectManualCity(city)
    }
}

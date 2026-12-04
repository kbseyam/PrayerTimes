package com.kbseyam.prayertimes.feature.citysearch.domain.usecase

import com.kbseyam.prayertimes.core.di.IoDispatcher
import com.kbseyam.prayertimes.core.model.SavedManualCity
import com.kbseyam.prayertimes.feature.citysearch.domain.repository.CitySearchRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import javax.inject.Inject

class ObserveSavedManualCityUseCase @Inject constructor(
    private val citySearchRepository: CitySearchRepository,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) {
    operator fun invoke(): Flow<SavedManualCity?> {
        return citySearchRepository.observeSavedManualCity().flowOn(ioDispatcher)
    }
}

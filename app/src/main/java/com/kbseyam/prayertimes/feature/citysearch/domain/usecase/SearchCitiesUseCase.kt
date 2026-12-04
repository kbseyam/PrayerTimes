package com.kbseyam.prayertimes.feature.citysearch.domain.usecase

import com.kbseyam.prayertimes.core.database.entity.CityEntity
import com.kbseyam.prayertimes.core.di.IoDispatcher
import com.kbseyam.prayertimes.feature.citysearch.domain.repository.CitySearchRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import javax.inject.Inject

class SearchCitiesUseCase @Inject constructor(
    private val citySearchRepository: CitySearchRepository,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) {
    operator fun invoke(ftsQuery: String): Flow<List<CityEntity>> {
        return citySearchRepository.searchCitiesFast(ftsQuery).flowOn(ioDispatcher)
    }
}

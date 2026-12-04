package com.kbseyam.prayertimes.feature.citysearch.domain.usecase

import com.kbseyam.prayertimes.core.database.entity.CityEntity
import com.kbseyam.prayertimes.core.di.IoDispatcher
import com.kbseyam.prayertimes.feature.citysearch.domain.repository.CitySearchRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import javax.inject.Inject

data class PopularCities(
    val localCities: List<CityEntity>,
    val popularCities: List<CityEntity>,
)

class GetTopCitiesUseCase @Inject constructor(
    private val citySearchRepository: CitySearchRepository,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) {
    operator fun invoke(): Flow<PopularCities> {
        return combine(
            citySearchRepository.getLocalCities(),
            citySearchRepository.getTopCities(),
        ) { localCities, topCities ->
            val localIds = localCities.mapTo(HashSet()) { it.id }
            PopularCities(
                localCities = localCities,
                popularCities = topCities.filterNot { it.id in localIds },
            )
        }.flowOn(ioDispatcher)
    }
}

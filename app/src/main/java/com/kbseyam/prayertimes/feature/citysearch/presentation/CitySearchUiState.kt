package com.kbseyam.prayertimes.feature.citysearch.presentation

import androidx.compose.runtime.Immutable
import com.kbseyam.prayertimes.core.database.entity.CityEntity
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

@Immutable
data class CitySearchUiState(
    val localCities: ImmutableList<CityEntity> = persistentListOf(),
    val cities: ImmutableList<CityEntity> = persistentListOf(),
    val isSearchMode: Boolean = false,
    val debouncedQuery: String = "",
    val savedManualCityId: Int? = null,
    val isLoading: Boolean = true,
)

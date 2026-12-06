package com.kbseyam.prayertimes.feature.savedcities.presentation

import androidx.compose.runtime.Immutable
import com.kbseyam.prayertimes.feature.savedcities.domain.model.SavedCitySchedule
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

@Immutable
data class SavedCitiesUiState(
    val cities: ImmutableList<SavedCitySchedule> = persistentListOf(),
    val dayOffset: Long = 0L,
    val isEditMode: Boolean = false,
    val expandedCityId: Int? = null,
    val selectedCityId: Int? = null,
    val isLoading: Boolean = true,
) {
    val selectedCity: SavedCitySchedule?
        get() = cities.firstOrNull { it.city.id == selectedCityId } ?: cities.firstOrNull()
}

package com.kbseyam.prayertimes.core.model

import androidx.annotation.Keep
import kotlinx.serialization.Serializable

@Keep
@Serializable
enum class CitySearchPurpose {
    SELECT_PRIMARY_CITY,
    ADD_SAVED_CITY,
}

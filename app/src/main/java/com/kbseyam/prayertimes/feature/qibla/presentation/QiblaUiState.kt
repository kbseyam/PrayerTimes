package com.kbseyam.prayertimes.feature.qibla.presentation

import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import com.kbseyam.prayertimes.core.model.LocationData
import com.kbseyam.prayertimes.core.model.PermissionStatus
import com.kbseyam.prayertimes.feature.qibla.domain.model.CompassAccuracy
import com.kbseyam.prayertimes.feature.qibla.domain.model.QiblaInfo

@Immutable
data class QiblaUiState(
    val locationData: LocationData,
    val qiblaInfo: QiblaInfo,
    val sensorAccuracy: CompassAccuracy = CompassAccuracy.HIGH,
    val hasCompassSensor: Boolean = true,
    val isLoadingLocation: Boolean = false,
    val hasGpsLocation: Boolean = true,
    val hasCheckedLocationPermission: Boolean = true,
    val locationPermissionStatus: PermissionStatus = PermissionStatus.DENIED,
    val userErrorMessage: String? = null,
    @StringRes val userErrorResId: Int? = null,
)

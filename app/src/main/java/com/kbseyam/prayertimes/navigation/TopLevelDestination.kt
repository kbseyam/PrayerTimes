package com.kbseyam.prayertimes.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation3.runtime.NavKey
import com.kbseyam.prayertimes.R

enum class TopLevelDestination(
    val route: NavKey,
    val icon: ImageVector,
    val selectedIcon: ImageVector,
    @StringRes val titleTextId: Int,
) {
    PRAYER_TIMES(
        route = PrayerTimesDestination,
        icon = Icons.Rounded.Schedule,
        selectedIcon = Icons.Filled.Schedule,
        titleTextId = R.string.nav_prayer_times,
    ),
    SAVED_CITIES(
        route = SavedCitiesDestination,
        icon = Icons.Rounded.Public,
        selectedIcon = Icons.Filled.Public,
        titleTextId = R.string.nav_saved_cities,
    ),
    QIBLA(
        route = QiblaDestination,
        icon = Icons.Rounded.Explore,
        selectedIcon = Icons.Filled.Explore,
        titleTextId = R.string.nav_qibla,
    ),
    SETTINGS(
        route = SettingsDestination,
        icon = Icons.Rounded.Settings,
        selectedIcon = Icons.Filled.Settings,
        titleTextId = R.string.nav_settings,
    ),
}

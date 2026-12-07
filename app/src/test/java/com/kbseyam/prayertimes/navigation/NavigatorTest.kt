package com.kbseyam.prayertimes.navigation

import androidx.compose.runtime.mutableStateOf
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import com.kbseyam.prayertimes.core.model.CitySearchPurpose
import org.junit.Assert.assertEquals
import org.junit.Test

class NavigatorTest {

    private val topLevelRoutes: Set<NavKey> = linkedSetOf(
        PrayerTimesDestination,
        SavedCitiesDestination,
        QiblaDestination,
        SettingsDestination,
    )

    private fun createNavigator(
        startRoute: NavKey = PrayerTimesDestination,
    ): Pair<NavigationState, Navigator> {
        val state = NavigationState(
            startRoute = startRoute,
            topLevelRoute = mutableStateOf(startRoute),
            backStacks = topLevelRoutes.associateWith { NavBackStack(it) },
        )
        return state to Navigator(state)
    }

    @Test
    fun navigate_switchesTopLevelTabsAndPreservesStacksInUse() {
        val (state, navigator) = createNavigator()

        navigator.navigate(SettingsDestination)
        assertEquals(SettingsDestination, state.topLevelRoute)
        assertEquals(listOf(PrayerTimesDestination, SettingsDestination), state.stacksInUse)

        navigator.navigate(QiblaDestination)
        assertEquals(QiblaDestination, state.topLevelRoute)
        assertEquals(listOf(PrayerTimesDestination, QiblaDestination), state.stacksInUse)
    }

    @Test
    fun navigate_pushesSubRouteOntoActiveStackWithoutDuplicates() {
        val (state, navigator) = createNavigator()

        navigator.navigate(SettingsDestination)
        navigator.navigate(AlarmSettingsDestination)
        navigator.navigate(AlarmSettingsDestination)

        assertEquals(
            listOf<NavKey>(SettingsDestination, AlarmSettingsDestination),
            state.backStacks[SettingsDestination],
        )
        assertEquals(AlarmSettingsDestination, state.currentRoute)
    }

    @Test
    fun goBack_popsSubRouteFirstThenReturnsToStartRoute() {
        val (state, navigator) = createNavigator()

        navigator.navigate(SavedCitiesDestination)
        navigator.navigate(CitySearchDestination(CitySearchPurpose.ADD_SAVED_CITY))
        assertEquals(
            CitySearchDestination(CitySearchPurpose.ADD_SAVED_CITY),
            state.currentRoute,
        )

        navigator.goBack()
        assertEquals(SavedCitiesDestination, state.currentRoute)
        assertEquals(SavedCitiesDestination, state.topLevelRoute)

        navigator.goBack()
        assertEquals(PrayerTimesDestination, state.topLevelRoute)
        assertEquals(PrayerTimesDestination, state.currentRoute)
    }

    @Test
    fun resetToStart_clearsSubRoutesAcrossAllTabsAndSelectsStartRoute() {
        val (state, navigator) = createNavigator()

        navigator.navigate(SettingsDestination)
        navigator.navigate(AlarmSettingsDestination)
        navigator.navigate(QiblaDestination)
        navigator.resetToStart()

        assertEquals(PrayerTimesDestination, state.topLevelRoute)
        assertEquals(PrayerTimesDestination, state.currentRoute)
        assertEquals(
            listOf<NavKey>(SettingsDestination),
            state.backStacks[SettingsDestination],
        )
        assertEquals(
            listOf<NavKey>(QiblaDestination),
            state.backStacks[QiblaDestination],
        )
    }

    @Test
    fun navigate_reselectingActiveTopLevelRoutePopsSubRoutes() {
        val (state, navigator) = createNavigator()

        navigator.navigate(SettingsDestination)
        navigator.navigate(AlarmSettingsDestination)
        assertEquals(AlarmSettingsDestination, state.currentRoute)

        navigator.navigate(SettingsDestination)

        assertEquals(SettingsDestination, state.topLevelRoute)
        assertEquals(SettingsDestination, state.currentRoute)
        assertEquals(
            listOf<NavKey>(SettingsDestination),
            state.backStacks[SettingsDestination],
        )
    }

    @Test
    fun openSavedCityDetail_pushesAndReplacesActiveDetailWithoutStacking() {
        val (state, navigator) = createNavigator()

        navigator.navigate(SavedCitiesDestination)
        navigator.openSavedCityDetail(101)
        assertEquals(
            listOf<NavKey>(SavedCitiesDestination, SavedCityDetailDestination(101)),
            state.backStacks[SavedCitiesDestination],
        )
        assertEquals(SavedCityDetailDestination(101), state.currentRoute)

        navigator.openSavedCityDetail(202)
        assertEquals(
            listOf<NavKey>(SavedCitiesDestination, SavedCityDetailDestination(202)),
            state.backStacks[SavedCitiesDestination],
        )
        assertEquals(SavedCityDetailDestination(202), state.currentRoute)

        navigator.goBack()
        assertEquals(SavedCitiesDestination, state.currentRoute)
    }
}

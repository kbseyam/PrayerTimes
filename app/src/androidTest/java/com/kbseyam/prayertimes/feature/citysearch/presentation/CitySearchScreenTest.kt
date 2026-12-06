package com.kbseyam.prayertimes.feature.citysearch.presentation

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kbseyam.prayertimes.R
import com.kbseyam.prayertimes.core.database.entity.CityEntity
import com.kbseyam.prayertimes.core.model.CitySearchPurpose
import com.kbseyam.prayertimes.core.ui.theme.PrayerTimesTheme
import kotlinx.collections.immutable.persistentListOf
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CitySearchScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val context: Context
        get() = ApplicationProvider.getApplicationContext()

    private val riyadh = CityEntity(
        id = 108410,
        nameAr = "الرياض",
        nameEn = "Riyadh",
        searchAliases = "Riyadh",
        country = "SA",
        latitude = 24.68773,
        longitude = 46.72185,
        elevation = 612,
        timezone = "Asia/Riyadh",
        population = 4205961,
    )

    private val cairo = CityEntity(
        id = 360630,
        nameAr = "القاهرة",
        nameEn = "Cairo",
        searchAliases = "Cairo",
        country = "EG",
        latitude = 30.06263,
        longitude = 31.24967,
        elevation = 23,
        timezone = "Africa/Cairo",
        population = 7734614,
    )

    @Test
    fun browseMode_showsLocalAndPopularSectionsAndInvokesCallbacks() {
        var clickedCity: CityEntity? = null
        var backClicks = 0

        composeRule.setContent {
            PrayerTimesTheme(dynamicColor = false) {
                CitySearchScreen(
                    searchQuery = "",
                    uiState = CitySearchUiState(
                        localCities = persistentListOf(riyadh),
                        cities = persistentListOf(cairo),
                        isSearchMode = false,
                        savedManualCityId = riyadh.id,
                        isLoading = false,
                    ),
                    onSearchQueryChange = {},
                    onClearSearch = {},
                    onCityClick = { clickedCity = it },
                    onNavigateBack = { backClicks++ },
                    purpose = CitySearchPurpose.SELECT_PRIMARY_CITY,
                )
            }
        }

        composeRule.onNodeWithText(context.getString(R.string.city_search_local_header))
            .assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.city_search_popular_header))
            .assertIsDisplayed()

        val activeLocale = context.resources.configuration.locales[0]
        composeRule.onNodeWithText(cairo.getLocalizedName(activeLocale)).performClick()
        assertEquals(cairo.id, clickedCity?.id)

        composeRule.onNodeWithContentDescription(context.getString(R.string.city_search_back))
            .performClick()
        assertEquals(1, backClicks)
    }

    @Test
    fun searchQuery_invokesOnSearchQueryChangeAndClearButtonInvokesOnClearSearch() {
        var updatedQuery = ""
        var clearCount = 0

        composeRule.setContent {
            PrayerTimesTheme(dynamicColor = false) {
                CitySearchScreen(
                    searchQuery = "Riy",
                    uiState = CitySearchUiState(
                        cities = persistentListOf(riyadh),
                        isSearchMode = true,
                        debouncedQuery = "Riy",
                        isLoading = false,
                    ),
                    onSearchQueryChange = { updatedQuery = it },
                    onClearSearch = { clearCount++ },
                    onCityClick = {},
                    onNavigateBack = {},
                )
            }
        }

        composeRule.onNodeWithText(context.getString(R.string.city_search_results_header))
            .assertIsDisplayed()
        composeRule.onNodeWithText("Riy").performTextInput("a")
        assertEquals(4, updatedQuery.length)

        composeRule.onNodeWithContentDescription(context.getString(R.string.city_search_clear))
            .performClick()
        assertEquals(1, clearCount)
    }

    @Test
    fun emptySearchResults_displaysEmptyStateMessage() {
        composeRule.setContent {
            PrayerTimesTheme(dynamicColor = false) {
                CitySearchScreen(
                    searchQuery = "Atlantis",
                    uiState = CitySearchUiState(
                        localCities = persistentListOf(),
                        cities = persistentListOf(),
                        isSearchMode = true,
                        debouncedQuery = "Atlantis",
                        isLoading = false,
                    ),
                    onSearchQueryChange = {},
                    onClearSearch = {},
                    onCityClick = {},
                    onNavigateBack = {},
                )
            }
        }

        composeRule.onNodeWithText(context.getString(R.string.city_search_empty, "Atlantis"))
            .assertIsDisplayed()
    }
}

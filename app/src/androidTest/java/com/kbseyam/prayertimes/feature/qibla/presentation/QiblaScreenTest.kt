package com.kbseyam.prayertimes.feature.qibla.presentation

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kbseyam.prayertimes.R
import com.kbseyam.prayertimes.core.model.LocationData
import com.kbseyam.prayertimes.core.ui.theme.PrayerTimesTheme
import com.kbseyam.prayertimes.feature.qibla.domain.model.CompassAccuracy
import com.kbseyam.prayertimes.feature.qibla.domain.model.QiblaInfo
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class QiblaScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val context: Context
        get() = ApplicationProvider.getApplicationContext()

    private val riyadhLocation = LocationData(
        latitude = 24.7136,
        longitude = 46.6753,
        cityName = "Riyadh",
        countryName = "Saudi Arabia",
        timeZoneId = "Asia/Riyadh",
        cityNameAr = "الرياض",
        countryCode = "SA",
    )

    private val riyadhQibla = QiblaInfo(
        bearingDegrees = 244.6,
        declinationDegrees = 3.4f,
        isAtKaaba = false,
    )

    @Test
    fun lowAccuracy_displaysBannerAndOpensAndDismissesCalibrationSheet() {
        composeRule.setContent {
            PrayerTimesTheme {
                QiblaScreen(
                    uiState = QiblaUiState(
                        locationData = riyadhLocation,
                        qiblaInfo = riyadhQibla,
                        sensorAccuracy = CompassAccuracy.LOW,
                        hasCompassSensor = true,
                    ),
                    azimuthDegrees = MutableStateFlow(200f),
                    onRefreshLocation = {},
                    onClearError = {},
                )
            }
        }

        composeRule.onNodeWithContentDescription(context.getString(R.string.qibla_compass_dial_a11y))
            .assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.qibla_low_accuracy_banner))
            .assertIsDisplayed()

        composeRule.onNodeWithText(context.getString(R.string.qibla_calibrate_button))
            .performClick()

        composeRule.onNodeWithText(context.getString(R.string.qibla_calibration_sheet_title))
            .assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.qibla_calibration_done))
            .performClick()

        composeRule.onNodeWithText(context.getString(R.string.qibla_calibration_sheet_title))
            .assertDoesNotExist()
    }

    @Test
    fun highAccuracy_hidesLowAccuracyBannerAndShowsAlignedWhenWithinThreshold() {
        composeRule.setContent {
            PrayerTimesTheme {
                QiblaScreen(
                    uiState = QiblaUiState(
                        locationData = riyadhLocation,
                        qiblaInfo = riyadhQibla,
                        sensorAccuracy = CompassAccuracy.HIGH,
                        hasCompassSensor = true,
                    ),
                    azimuthDegrees = MutableStateFlow(244.6f),
                    onRefreshLocation = {},
                    onClearError = {},
                )
            }
        }

        composeRule.onNodeWithText(context.getString(R.string.qibla_low_accuracy_banner))
            .assertDoesNotExist()
        composeRule.onNodeWithText(context.getString(R.string.qibla_aligned_status))
            .assertIsDisplayed()
    }

    @Test
    fun noCompassSensor_hidesCalibrationActionAndShowsStaticNotice() {
        composeRule.setContent {
            PrayerTimesTheme {
                QiblaScreen(
                    uiState = QiblaUiState(
                        locationData = riyadhLocation,
                        qiblaInfo = riyadhQibla,
                        sensorAccuracy = CompassAccuracy.UNAVAILABLE,
                        hasCompassSensor = false,
                    ),
                    azimuthDegrees = MutableStateFlow(0f),
                    onRefreshLocation = {},
                    onClearError = {},
                )
            }
        }

        composeRule.onNodeWithText(context.getString(R.string.qibla_calibrate_button))
            .assertDoesNotExist()
        composeRule.onNodeWithText(context.getString(R.string.qibla_accuracy_unavailable))
            .assertIsNotEnabled()
        composeRule.onNodeWithText(context.getString(R.string.qibla_no_sensor_desc))
            .assertIsDisplayed()
    }

    @Test
    fun atKaaba_displaysAtKaabaCardAndHidesLowAccuracyBanner() {
        composeRule.setContent {
            PrayerTimesTheme {
                QiblaScreen(
                    uiState = QiblaUiState(
                        locationData = LocationData.MAKKAH_DEFAULT,
                        qiblaInfo = QiblaInfo(bearingDegrees = 0.0, declinationDegrees = 3.2f, isAtKaaba = true),
                        sensorAccuracy = CompassAccuracy.LOW,
                        hasCompassSensor = true,
                    ),
                    azimuthDegrees = MutableStateFlow(0f),
                    onRefreshLocation = {},
                    onClearError = {},
                )
            }
        }

        composeRule.onNodeWithText(context.getString(R.string.qibla_at_kaaba_desc))
            .assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.qibla_low_accuracy_banner))
            .assertDoesNotExist()
    }
}

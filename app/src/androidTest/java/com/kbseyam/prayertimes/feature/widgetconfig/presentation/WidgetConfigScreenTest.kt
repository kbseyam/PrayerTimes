package com.kbseyam.prayertimes.feature.widgetconfig.presentation

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kbseyam.prayertimes.R
import com.kbseyam.prayertimes.core.ui.components.AdaptivePlainTooltip
import com.kbseyam.prayertimes.core.ui.theme.PrayerTimesTheme
import com.kbseyam.prayertimes.widget.WidgetThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.math.abs

@RunWith(AndroidJUnit4::class)
class WidgetConfigScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val context: Context
        get() = ApplicationProvider.getApplicationContext()

    @Test
    fun whileSaving_topCloseAndBottomCancelButtonsAreDisabled() {
        var cancelCount = 0

        composeRule.setContent {
            PrayerTimesTheme(dynamicColor = false) {
                WidgetConfigScreen(
                    selectedMode = WidgetThemeMode.SYSTEM,
                    onSelectMode = {},
                    onSave = {},
                    onCancel = { cancelCount++ },
                    isSaving = true,
                )
            }
        }

        val cancelLabel = context.getString(R.string.widget_config_cancel)
        composeRule.onNodeWithContentDescription(cancelLabel)
            .assertIsDisplayed()
            .assertIsNotEnabled()
            .performClick()

        composeRule.onNodeWithText(cancelLabel)
            .assertIsDisplayed()
            .assertIsNotEnabled()
            .performClick()

        assertEquals(0, cancelCount)
    }

    @Test
    fun bottomBar_cancelAndSaveButtonsAreBothDisplayedWithEqualWidth() {
        val cancelLabel = context.getString(R.string.widget_config_cancel)
        val saveLabel = context.getString(R.string.widget_config_save)

        composeRule.setContent {
            PrayerTimesTheme(dynamicColor = false) {
                WidgetConfigScreen(
                    selectedMode = WidgetThemeMode.SYSTEM,
                    onSelectMode = {},
                    onSave = {},
                    onCancel = {},
                    isSaving = false,
                )
            }
        }

        val cancelNode = composeRule.onNode(hasText(cancelLabel) and hasClickAction())
            .assertIsDisplayed()
            .assertIsEnabled()
        val saveNode = composeRule.onNode(hasText(saveLabel) and hasClickAction())
            .assertIsDisplayed()
            .assertIsEnabled()

        val cancelBounds = cancelNode.getUnclippedBoundsInRoot()
        val saveBounds = saveNode.getUnclippedBoundsInRoot()
        val cancelWidth = cancelBounds.right - cancelBounds.left
        val saveWidth = saveBounds.right - saveBounds.left

        assertTrue("Expected positive button widths", cancelWidth > 0.dp && saveWidth > 0.dp)
        assertTrue(
            "Expected Cancel ($cancelWidth) and Save ($saveWidth) to share equal width",
            abs(cancelWidth.value - saveWidth.value) <= 1f,
        )
    }

    @Test
    fun adaptivePlainTooltip_preservesRowWeightAndShowsBothButtons() {
        val cancelLabel = context.getString(R.string.widget_config_cancel)
        val saveLabel = context.getString(R.string.widget_config_save)

        composeRule.setContent {
            PrayerTimesTheme(dynamicColor = false) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    AdaptivePlainTooltip(
                        tooltipText = cancelLabel,
                        modifier = Modifier.weight(1f),
                    ) {
                        OutlinedButton(
                            onClick = {},
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(text = cancelLabel)
                        }
                    }
                    AdaptivePlainTooltip(
                        tooltipText = saveLabel,
                        modifier = Modifier.weight(1f),
                    ) {
                        Button(
                            onClick = {},
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(text = saveLabel)
                        }
                    }
                }
            }
        }

        val cancelBounds = composeRule.onNode(hasText(cancelLabel) and hasClickAction())
            .assertIsDisplayed()
            .getUnclippedBoundsInRoot()
        val saveBounds = composeRule.onNode(hasText(saveLabel) and hasClickAction())
            .assertIsDisplayed()
            .getUnclippedBoundsInRoot()

        val cancelWidth = cancelBounds.right - cancelBounds.left
        val saveWidth = saveBounds.right - saveBounds.left
        assertTrue("Expected positive button widths", cancelWidth > 0.dp && saveWidth > 0.dp)
        assertTrue(
            "Expected weighted tooltip buttons to share equal width ($cancelWidth vs $saveWidth)",
            abs(cancelWidth.value - saveWidth.value) <= 1f,
        )
    }

    @Test
    fun displayOptions_defaultOffAndToggleIndependently() {
        val showCityLabel = context.getString(R.string.widget_config_show_city_title)
        val showRefreshLabel = context.getString(R.string.widget_config_show_refresh_title)
        var showCity by mutableStateOf(false)
        var showRefresh by mutableStateOf(false)

        composeRule.setContent {
            PrayerTimesTheme(dynamicColor = false) {
                WidgetConfigScreen(
                    selectedMode = WidgetThemeMode.SYSTEM,
                    onSelectMode = {},
                    showCityName = showCity,
                    onToggleShowCityName = { showCity = it },
                    showRefreshButton = showRefresh,
                    onToggleShowRefreshButton = { showRefresh = it },
                    onSave = {},
                    onCancel = {},
                )
            }
        }

        val cityNode = composeRule.onNodeWithText(showCityLabel).performScrollTo()
        val refreshNode = composeRule.onNodeWithText(showRefreshLabel).performScrollTo()

        cityNode.assertIsOff()
        refreshNode.assertIsOff()

        cityNode.performClick()
        cityNode.assertIsOn()
        refreshNode.assertIsOff()

        refreshNode.performClick()
        cityNode.assertIsOn()
        refreshNode.assertIsOn()

        cityNode.performClick()
        cityNode.assertIsOff()
        refreshNode.assertIsOn()
    }
}

package com.kbseyam.prayertimes.widget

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
import com.kbseyam.prayertimes.core.ui.theme.PrayerTimesTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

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
}

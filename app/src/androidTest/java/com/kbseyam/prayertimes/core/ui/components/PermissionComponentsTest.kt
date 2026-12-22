package com.kbseyam.prayertimes.core.ui.components

import android.content.Context
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kbseyam.prayertimes.R
import com.kbseyam.prayertimes.core.model.PermissionStatus
import com.kbseyam.prayertimes.core.ui.theme.PrayerTimesTheme
import com.kbseyam.prayertimes.feature.settings.presentation.alarms.AlarmSettingsScreen
import com.kbseyam.prayertimes.feature.settings.presentation.alarms.AlarmSettingsUiState
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PermissionComponentsTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val context: Context
        get() = ApplicationProvider.getApplicationContext()

    @Test
    fun permissionRationaleDialog_rendersLocalizedCopyAndTriggersCallbacks() {
        var confirmed = false
        var dismissed = false

        composeRule.setContent {
            PrayerTimesTheme(dynamicColor = false) {
                PermissionRationaleDialog(
                    title = context.getString(R.string.location_permission_rationale_title),
                    description = context.getString(R.string.location_permission_rationale_desc),
                    confirmLabel = context.getString(R.string.location_permission_rationale_confirm),
                    dismissLabel = context.getString(R.string.location_permission_rationale_dismiss),
                    icon = Icons.Rounded.LocationOn,
                    onConfirm = { confirmed = true },
                    onDismiss = { dismissed = true },
                )
            }
        }

        composeRule.onNodeWithText(context.getString(R.string.location_permission_rationale_title))
            .assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.location_permission_rationale_desc))
            .assertIsDisplayed()

        composeRule.onNodeWithText(context.getString(R.string.location_permission_rationale_confirm))
            .performClick()
        assertTrue(confirmed)

        composeRule.onNodeWithText(context.getString(R.string.location_permission_rationale_dismiss))
            .performClick()
        assertTrue(dismissed)
    }

    @Test
    fun alarmSettingsScreen_rendersPermissionCardsWhenRevoked() {
        composeRule.setContent {
            PrayerTimesTheme(dynamicColor = false) {
                AlarmSettingsScreen(
                    uiState = AlarmSettingsUiState(
                        notificationPermissionStatus = PermissionStatus.DENIED,
                        isLoading = false,
                    ),
                    onToggleMasterNotification = {},
                    onTogglePrayerNotification = { _, _ -> },
                    onNavigateBack = {},
                )
            }
        }

        composeRule.onNodeWithText(context.getString(R.string.notification_permission_title))
            .assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.notification_permission_button))
            .assertIsDisplayed()
    }
}

package com.kbseyam.prayertimes.feature.settings.presentation.alarms

import android.app.NotificationManager
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AlarmSettingsChannelCheckTest {

    @Test
    fun `isChannelImportanceBlocked returns true only for IMPORTANCE_NONE`() {
        assertTrue(AlarmSettingsViewModel.isChannelImportanceBlocked(NotificationManager.IMPORTANCE_NONE))
        assertFalse(AlarmSettingsViewModel.isChannelImportanceBlocked(NotificationManager.IMPORTANCE_HIGH))
        assertFalse(AlarmSettingsViewModel.isChannelImportanceBlocked(NotificationManager.IMPORTANCE_DEFAULT))
        assertFalse(AlarmSettingsViewModel.isChannelImportanceBlocked(NotificationManager.IMPORTANCE_LOW))
        assertFalse(AlarmSettingsViewModel.isChannelImportanceBlocked(NotificationManager.IMPORTANCE_MIN))
    }
}

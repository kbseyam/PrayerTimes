package com.kbseyam.prayertimes.feature.settings.presentation.alarms

import android.app.NotificationManager
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AlarmSettingsChannelCheckTest {

    @Test
    fun `isChannelImportanceBlocked returns true only for IMPORTANCE_NONE`() {
        assertTrue(isChannelImportanceBlocked(NotificationManager.IMPORTANCE_NONE))
        assertFalse(isChannelImportanceBlocked(NotificationManager.IMPORTANCE_HIGH))
        assertFalse(isChannelImportanceBlocked(NotificationManager.IMPORTANCE_DEFAULT))
        assertFalse(isChannelImportanceBlocked(NotificationManager.IMPORTANCE_LOW))
        assertFalse(isChannelImportanceBlocked(NotificationManager.IMPORTANCE_MIN))
    }
}

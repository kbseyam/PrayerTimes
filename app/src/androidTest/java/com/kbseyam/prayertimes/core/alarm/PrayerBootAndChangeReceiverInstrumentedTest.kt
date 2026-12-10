package com.kbseyam.prayertimes.core.alarm

import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PrayerBootAndChangeReceiverInstrumentedTest {

    private val context: Context
        get() = ApplicationProvider.getApplicationContext()

    @Test
    fun isSupportedAction_supportsApplicationLocaleChangedOnApi33Plus() {
        val supported = PrayerBootAndChangeReceiver.isSupportedAction(Intent.ACTION_APPLICATION_LOCALE_CHANGED)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            assertTrue(supported)
        } else {
            assertEquals(false, supported)
        }
    }

    @Test
    fun resolveTargetLocale_usesSystemOrAppLocaleWithoutIntentExtras() {
        val receiver = PrayerBootAndChangeReceiver()

        assertNull(receiver.resolveTargetLocale(context, isApplicationLocaleChanged = false))

        val resolved = receiver.resolveTargetLocale(context, isApplicationLocaleChanged = true)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            assertNotNull(resolved)
        } else {
            assertNull(resolved)
        }
    }
}

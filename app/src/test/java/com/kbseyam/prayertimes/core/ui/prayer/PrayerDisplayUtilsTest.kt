package com.kbseyam.prayertimes.core.ui.prayer

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Locale

class PrayerDisplayUtilsTest {

    @Test
    fun `formatTwoDigits pads single digits with locale zero digit`() {
        assertEquals("05", formatTwoDigits(5L, Locale.US))
        assertEquals("12", formatTwoDigits(12L, Locale.US))
        assertEquals("00", formatTwoDigits(-3L, Locale.US))
    }

    @Test
    fun `formatTwoDigits matches DecimalStyle of Arabic-Indic locale`() {
        val arabicIndicLocale = Locale.forLanguageTag("ar-EG-u-nu-arab")
        assertEquals("٠٧", formatTwoDigits(7L, arabicIndicLocale))
        assertEquals("٢٤", formatTwoDigits(24L, arabicIndicLocale))
    }
}

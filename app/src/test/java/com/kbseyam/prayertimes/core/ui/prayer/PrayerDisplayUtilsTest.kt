package com.kbseyam.prayertimes.core.ui.prayer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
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

    @Test
    fun `formatCompactDate returns consistent compact date across repeated calls`() {
        val date = LocalDate.of(2026, 12, 6)
        val first = formatCompactDate(date, Locale.US)
        val second = formatCompactDate(date, Locale.US)
        assertEquals(first, second)
        assertTrue(first.contains("Dec"))
        assertTrue(first.contains("6"))
    }

    @Test
    fun `getDateFormatterBundle detects day-first order for Arabic-Indic locale`() {
        val arabicIndicLocale = Locale.forLanguageTag("ar-EG-u-nu-arab")
        assertFalse(getDateFormatterBundle(arabicIndicLocale).isMonthFirst)
        assertTrue(getDateFormatterBundle(Locale.US).isMonthFirst)
    }
}

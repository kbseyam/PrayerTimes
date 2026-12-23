package com.kbseyam.prayertimes.core.ui.prayer

import com.kbseyam.prayertimes.R
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.util.Locale

class PrayerRelativeTimeTest {

    private val baseNow = Instant.parse("2026-12-12T09:00:00Z")

    @Test
    fun `resolvePrayerRelativeTime returns Now at exact instant and sub-second delta`() {
        assertEquals(PrayerRelativeTime.Now, resolvePrayerRelativeTime(baseNow, baseNow))
        assertEquals(
            PrayerRelativeTime.Now,
            resolvePrayerRelativeTime(baseNow.plusMillis(450L), baseNow),
        )
        assertEquals(
            PrayerRelativeTime.Now,
            resolvePrayerRelativeTime(baseNow.minusMillis(450L), baseNow),
        )
    }

    @Test
    fun `resolvePrayerRelativeTime distinguishes upcoming hours, minutes, and seconds`() {
        assertEquals(
            PrayerRelativeTime.HoursMinutes(isUpcoming = true, hours = 2L, minutes = 15L),
            resolvePrayerRelativeTime(baseNow.plusSeconds(2 * 3600L + 15 * 60L + 40L), baseNow),
        )
        assertEquals(
            PrayerRelativeTime.Hours(isUpcoming = true, hours = 2L),
            resolvePrayerRelativeTime(baseNow.plusSeconds(2 * 3600L + 35L), baseNow),
        )
        assertEquals(
            PrayerRelativeTime.Minutes(isUpcoming = true, minutes = 45L),
            resolvePrayerRelativeTime(baseNow.plusSeconds(45 * 60L + 12L), baseNow),
        )
        assertEquals(
            PrayerRelativeTime.Seconds(isUpcoming = true, seconds = 30L),
            resolvePrayerRelativeTime(baseNow.plusSeconds(30L), baseNow),
        )
    }

    @Test
    fun `resolvePrayerRelativeTime distinguishes passed hours, minutes, and seconds`() {
        assertEquals(
            PrayerRelativeTime.HoursMinutes(isUpcoming = false, hours = 3L, minutes = 10L),
            resolvePrayerRelativeTime(baseNow.minusSeconds(3 * 3600L + 10 * 60L + 5L), baseNow),
        )
        assertEquals(
            PrayerRelativeTime.Hours(isUpcoming = false, hours = 1L),
            resolvePrayerRelativeTime(baseNow.minusSeconds(3600L + 20L), baseNow),
        )
        assertEquals(
            PrayerRelativeTime.Minutes(isUpcoming = false, minutes = 12L),
            resolvePrayerRelativeTime(baseNow.minusSeconds(12 * 60L), baseNow),
        )
        assertEquals(
            PrayerRelativeTime.Seconds(isUpcoming = false, seconds = 42L),
            resolvePrayerRelativeTime(baseNow.minusSeconds(42L), baseNow),
        )
    }

    @Test
    fun `formatPrayerRelativeTime formats English and Arabic-Indic numerals cleanly`() {
        val englishResolver: (Int, Array<out Any>) -> String = { resId, args ->
            when (resId) {
                R.string.prayer_relative_now -> "Now"
                R.string.prayer_relative_in_hours_minutes -> "in ${args[0]}h ${args[1]}m"
                R.string.prayer_relative_in_hours -> "in ${args[0]}h"
                R.string.prayer_relative_in_minutes -> "in ${args[0]}m"
                R.string.prayer_relative_in_seconds -> "in ${args[0]}s"
                R.string.prayer_relative_ago_hours_minutes -> "${args[0]}h ${args[1]}m ago"
                R.string.prayer_relative_ago_hours -> "${args[0]}h ago"
                R.string.prayer_relative_ago_minutes -> "${args[0]}m ago"
                R.string.prayer_relative_ago_seconds -> "${args[0]}s ago"
                else -> ""
            }
        }

        assertEquals(
            "Now",
            formatPrayerRelativeTime(PrayerRelativeTime.Now, Locale.US, englishResolver),
        )
        assertEquals(
            "in \u20662\u2069h \u206615\u2069m",
            formatPrayerRelativeTime(
                PrayerRelativeTime.HoursMinutes(isUpcoming = true, hours = 2L, minutes = 15L),
                Locale.US,
                englishResolver,
            ),
        )
        assertEquals(
            "\u206645\u2069m ago",
            formatPrayerRelativeTime(
                PrayerRelativeTime.Minutes(isUpcoming = false, minutes = 45L),
                Locale.US,
                englishResolver,
            ),
        )
        assertEquals(
            "in \u206630\u2069s",
            formatPrayerRelativeTime(
                PrayerRelativeTime.Seconds(isUpcoming = true, seconds = 30L),
                Locale.US,
                englishResolver,
            ),
        )

        val arabicIndicLocale = Locale.forLanguageTag("ar-EG-u-nu-arab")
        val arabicResolver: (Int, Array<out Any>) -> String = { resId, args ->
            when (resId) {
                R.string.prayer_relative_in_hours_minutes -> "بعد ${args[0]} س ${args[1]} د"
                R.string.prayer_relative_ago_minutes -> "منذ ${args[0]} د"
                else -> ""
            }
        }
        assertEquals(
            "بعد \u2066٢\u2069 س \u2066١٥\u2069 د",
            formatPrayerRelativeTime(
                PrayerRelativeTime.HoursMinutes(isUpcoming = true, hours = 2L, minutes = 15L),
                arabicIndicLocale,
                arabicResolver,
            ),
        )
        assertEquals(
            "منذ \u2066٤٥\u2069 د",
            formatPrayerRelativeTime(
                PrayerRelativeTime.Minutes(isUpcoming = false, minutes = 45L),
                arabicIndicLocale,
                arabicResolver,
            ),
        )
    }
}

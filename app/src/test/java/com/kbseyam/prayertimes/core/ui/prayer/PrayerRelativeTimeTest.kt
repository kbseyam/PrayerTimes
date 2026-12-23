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
        val englishStringResolver: (Int, Array<out Any>) -> String = { resId, args ->
            when (resId) {
                R.string.prayer_relative_now -> "Now"
                R.string.prayer_relative_in -> "in ${args[0]}"
                R.string.prayer_relative_ago -> "${args[0]} ago"
                R.string.prayer_relative_hours_minutes_pair -> "${args[0]} ${args[1]}"
                else -> ""
            }
        }
        val englishPluralResolver: (Int, Int, Array<out Any>) -> String = { resId, quantity, args ->
            when (resId) {
                R.plurals.prayer_relative_hours -> if (quantity == 1) "${args[0]} hour" else "${args[0]} hours"
                R.plurals.prayer_relative_minutes -> if (quantity == 1) "${args[0]} minute" else "${args[0]} minutes"
                R.plurals.prayer_relative_seconds -> if (quantity == 1) "${args[0]} second" else "${args[0]} seconds"
                else -> ""
            }
        }

        assertEquals(
            "Now",
            formatPrayerRelativeTime(
                PrayerRelativeTime.Now,
                Locale.US,
                englishStringResolver,
                englishPluralResolver,
            ),
        )
        assertEquals(
            "in \u20662\u2069 hours \u206615\u2069 minutes",
            formatPrayerRelativeTime(
                PrayerRelativeTime.HoursMinutes(isUpcoming = true, hours = 2L, minutes = 15L),
                Locale.US,
                englishStringResolver,
                englishPluralResolver,
            ),
        )
        assertEquals(
            "\u20661\u2069 hour ago",
            formatPrayerRelativeTime(
                PrayerRelativeTime.Hours(isUpcoming = false, hours = 1L),
                Locale.US,
                englishStringResolver,
                englishPluralResolver,
            ),
        )
        assertEquals(
            "\u206645\u2069 minutes ago",
            formatPrayerRelativeTime(
                PrayerRelativeTime.Minutes(isUpcoming = false, minutes = 45L),
                Locale.US,
                englishStringResolver,
                englishPluralResolver,
            ),
        )
        assertEquals(
            "in \u206630\u2069 seconds",
            formatPrayerRelativeTime(
                PrayerRelativeTime.Seconds(isUpcoming = true, seconds = 30L),
                Locale.US,
                englishStringResolver,
                englishPluralResolver,
            ),
        )

        val arabicIndicLocale = Locale.forLanguageTag("ar-EG-u-nu-arab")
        val arabicStringResolver: (Int, Array<out Any>) -> String = { resId, args ->
            when (resId) {
                R.string.prayer_relative_in -> "بعد ${args[0]}"
                R.string.prayer_relative_ago -> "منذ ${args[0]}"
                R.string.prayer_relative_hours_minutes_pair -> "${args[0]} و${args[1]}"
                else -> ""
            }
        }
        val arabicPluralResolver: (Int, Int, Array<out Any>) -> String = { resId, quantity, args ->
            when (resId) {
                R.plurals.prayer_relative_hours -> when (quantity) {
                    1 -> "ساعة"
                    2 -> "ساعتين"
                    in 3..10 -> "${args[0]} ساعات"
                    else -> "${args[0]} ساعة"
                }
                R.plurals.prayer_relative_minutes -> when (quantity) {
                    1 -> "دقيقة"
                    2 -> "دقيقتين"
                    in 3..10 -> "${args[0]} دقائق"
                    else -> "${args[0]} دقيقة"
                }
                else -> ""
            }
        }
        assertEquals(
            "بعد ساعتين و\u2066١٥\u2069 دقيقة",
            formatPrayerRelativeTime(
                PrayerRelativeTime.HoursMinutes(isUpcoming = true, hours = 2L, minutes = 15L),
                arabicIndicLocale,
                arabicStringResolver,
                arabicPluralResolver,
            ),
        )
        assertEquals(
            "منذ \u2066٤٥\u2069 دقيقة",
            formatPrayerRelativeTime(
                PrayerRelativeTime.Minutes(isUpcoming = false, minutes = 45L),
                arabicIndicLocale,
                arabicStringResolver,
                arabicPluralResolver,
            ),
        )
    }
}

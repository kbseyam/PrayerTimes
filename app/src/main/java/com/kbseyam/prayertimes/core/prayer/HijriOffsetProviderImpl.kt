package com.kbseyam.prayertimes.core.prayer

import android.content.Context
import com.kbseyam.prayertimes.R
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.LocalDate
import java.time.chrono.HijrahChronology
import java.time.chrono.HijrahDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoField
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class HijriOffsetProviderImpl @Inject constructor(
    @ApplicationContext private val context: Context,
) : HijriOffsetProvider {

    override fun getHijrahDate(localDate: LocalDate, offsetDays: Int): HijrahDate {
        val adjustedDate = localDate.plusDays(offsetDays.toLong())
        return HijrahChronology.INSTANCE.date(adjustedDate)
    }

    override fun getFormattedHijriDate(localDate: LocalDate, offsetDays: Int): String {
        return try {
            val hijrahDate = getHijrahDate(localDate, offsetDays)
            val formatter = DateTimeFormatter.ofPattern("dd MMMM yyyy", Locale.getDefault())
            val formattedDate = formatter.format(hijrahDate)
            context.getString(R.string.hijri_date_suffix, formattedDate)
        } catch (_: Exception) {
            val hijrahDate = getHijrahDate(localDate, offsetDays)
            val day = hijrahDate[ChronoField.DAY_OF_MONTH]
            val year = hijrahDate[ChronoField.YEAR]
            context.getString(R.string.hijri_date_fallback, day, year)
        }
    }
}

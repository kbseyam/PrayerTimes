package com.kbseyam.prayertimes.core.prayer

import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import com.kbseyam.prayertimes.R
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.LocalDate
import java.time.chrono.HijrahChronology
import java.time.chrono.HijrahDate
import java.time.format.DateTimeFormatter
import java.time.format.DecimalStyle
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
        val activeLocale = getActiveLocale(context)
        val localizedContext = getLocalizedContext(context, activeLocale)
        return try {
            val hijrahDate = getHijrahDate(localDate, offsetDays)
            val formatter = DateTimeFormatter.ofPattern("d MMMM yyyy", activeLocale)
                .withDecimalStyle(DecimalStyle.of(activeLocale))
            val formattedDate = formatter.format(hijrahDate)
            localizedContext.getString(R.string.hijri_date_suffix, formattedDate)
        } catch (_: Exception) {
            val hijrahDate = getHijrahDate(localDate, offsetDays)
            val day = hijrahDate[ChronoField.DAY_OF_MONTH]
            val year = hijrahDate[ChronoField.YEAR]
            localizedContext.getString(R.string.hijri_date_fallback, day, year)
        }
    }

    private fun getActiveLocale(context: Context): Locale {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val localeManager = context.getSystemService(LocaleManager::class.java)
            localeManager?.applicationLocales?.get(0)
                ?: context.resources.configuration.locales[0]
        } else {
            context.resources.configuration.locales[0]
        }
    }

    private fun getLocalizedContext(context: Context, locale: Locale): Context {
        val config = Configuration(context.resources.configuration)
        config.setLocale(locale)
        return context.createConfigurationContext(config)
    }
}

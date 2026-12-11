package com.kbseyam.prayertimes.feature.prayertimes.presentation.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import com.kbseyam.prayertimes.core.model.DailyPrayerSchedule
import com.kbseyam.prayertimes.core.ui.prayer.GregorianDatePartsRow as CoreGregorianDatePartsRow
import com.kbseyam.prayertimes.core.ui.prayer.HijriDatePartsRow as CoreHijriDatePartsRow
import java.time.LocalDate
import java.util.Locale

@Composable
fun GregorianDatePartsRow(
    date: LocalDate,
    modifier: Modifier = Modifier,
    locale: Locale = LocalConfiguration.current.locales[0],
) {
    CoreGregorianDatePartsRow(
        date = date,
        modifier = modifier,
        locale = locale,
    )
}

@Composable
fun HijriDatePartsRow(
    schedule: DailyPrayerSchedule,
    modifier: Modifier = Modifier,
    locale: Locale = LocalConfiguration.current.locales[0],
) {
    CoreHijriDatePartsRow(
        schedule = schedule,
        modifier = modifier,
        locale = locale,
    )
}

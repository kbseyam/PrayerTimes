package com.kbseyam.prayertimes.feature.prayertimes.presentation.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.kbseyam.prayertimes.core.model.DailyPrayerSchedule
import com.kbseyam.prayertimes.core.ui.prayer.GregorianDatePartsRow as CoreGregorianDatePartsRow
import com.kbseyam.prayertimes.core.ui.prayer.HijriDatePartsRow as CoreHijriDatePartsRow
import java.time.LocalDate

@Composable
fun GregorianDatePartsRow(
    date: LocalDate,
    modifier: Modifier = Modifier,
) {
    CoreGregorianDatePartsRow(
        date = date,
        modifier = modifier,
    )
}

@Composable
fun HijriDatePartsRow(
    schedule: DailyPrayerSchedule,
    modifier: Modifier = Modifier,
) {
    CoreHijriDatePartsRow(
        schedule = schedule,
        modifier = modifier,
    )
}

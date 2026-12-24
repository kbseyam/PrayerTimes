package com.kbseyam.prayertimes.feature.prayertimes.presentation.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kbseyam.prayertimes.core.model.DailyPrayerSchedule
import com.kbseyam.prayertimes.core.ui.prayer.PrayerCountdownHeroCard
import com.kbseyam.prayertimes.core.ui.prayer.resolvePrayerWindowStart
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.time.Duration
import java.time.Instant
import java.util.Locale

private class ScheduleCacheHolder(
    var value: DailyPrayerSchedule,
)

@Composable
fun NextPrayerHeroCard(
    schedule: DailyPrayerSchedule,
    use24HourFormat: Boolean,
    modifier: Modifier = Modifier,
    countdownRemaining: StateFlow<Duration> = MutableStateFlow(schedule.timeRemainingToNext ?: Duration.ZERO),
    currentInstant: StateFlow<Instant> = MutableStateFlow(Instant.now()),
    locale: Locale = LocalConfiguration.current.locales[0],
) {
    val cachedScheduleHolder = remember { ScheduleCacheHolder(schedule) }
    SideEffect(schedule) {
        if (schedule.nextPrayer != null) {
            cachedScheduleHolder.value = schedule
        }
    }
    val currentSchedule = if (schedule.nextPrayer != null) schedule else cachedScheduleHolder.value
    val nextPrayerItem = currentSchedule.nextPrayer ?: return

    val remainingState = countdownRemaining.collectAsStateWithLifecycle()
    val nowState = currentInstant.collectAsStateWithLifecycle()
    val countdownRemainingProvider = remember(remainingState) { { remainingState.value } }
    val nowProvider = remember(nowState) { { nowState.value } }
    val windowStartInstant = remember(currentSchedule, nextPrayerItem) {
        resolvePrayerWindowStart(schedule = currentSchedule, nextPrayer = nextPrayerItem)
    }

    PrayerCountdownHeroCard(
        nextPrayer = nextPrayerItem,
        scheduleDate = currentSchedule.date,
        use24HourFormat = use24HourFormat,
        countdownRemainingProvider = countdownRemainingProvider,
        windowStartInstant = windowStartInstant,
        nowProvider = nowProvider,
        locale = locale,
        modifier = modifier,
    )
}

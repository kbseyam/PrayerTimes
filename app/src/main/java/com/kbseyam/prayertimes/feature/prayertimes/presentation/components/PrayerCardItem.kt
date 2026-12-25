package com.kbseyam.prayertimes.feature.prayertimes.presentation.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import com.kbseyam.prayertimes.core.model.PrayerItem
import com.kbseyam.prayertimes.core.ui.prayer.ExpandablePrayerTimeRow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.time.Instant
import java.time.LocalDate
import java.util.Locale

@Composable
fun PrayerCardItem(
    prayerItem: PrayerItem,
    date: LocalDate,
    use24HourFormat: Boolean,
    modifier: Modifier = Modifier,
    locale: Locale = LocalConfiguration.current.locales[0],
    segmentIndex: Int = 0,
    segmentCount: Int = 1,
    isExpanded: Boolean = false,
    isExpandable: Boolean = false,
    onToggleExpand: () -> Unit = {},
    currentInstant: StateFlow<Instant> = MutableStateFlow(prayerItem.instant),
) {
    ExpandablePrayerTimeRow(
        prayerItem = prayerItem,
        date = date,
        use24HourFormat = use24HourFormat,
        locale = locale,
        isExpanded = isExpanded,
        isExpandable = isExpandable,
        onToggleExpand = onToggleExpand,
        currentInstant = currentInstant,
        segmentIndex = segmentIndex,
        segmentCount = segmentCount,
        animateNameChanges = true,
        modifier = modifier,
    )
}

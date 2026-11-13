package com.kbseyam.prayertimes.feature.prayertimes.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kbseyam.prayertimes.R
import com.kbseyam.prayertimes.core.model.DailyPrayerSchedule
import com.kbseyam.prayertimes.core.model.PrayerItem
import com.kbseyam.prayertimes.core.model.PrayerType
import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun PrayerTimesRoute(
    viewModel: PrayerTimesViewModel,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> viewModel.startTicker()
                Lifecycle.Event.ON_STOP -> viewModel.stopTicker()
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    PrayerTimesScreen(
        uiState = uiState,
        onRefreshLocation = viewModel::onRefreshLocation,
        onToggleNotification = viewModel::onTogglePrayerNotification,
        onClearError = viewModel::clearErrorMessage,
        modifier = modifier,
    )
}

@Composable
fun PrayerTimesScreen(
    uiState: PrayerTimesUiState,
    onRefreshLocation: () -> Unit,
    onToggleNotification: (PrayerType) -> Unit,
    onClearError: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val snackbarHostState = remember { SnackbarHostState() }

    uiState.userErrorMessage?.let { message ->
        LaunchedEffect(message) {
            snackbarHostState.showSnackbar(message)
            onClearError()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            val schedule = uiState.schedule
            if (schedule != null) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    item {
                        LocationHeaderCard(
                            schedule = schedule,
                            isLoadingLocation = uiState.isLoadingLocation,
                            onRefreshLocation = onRefreshLocation,
                        )
                    }

                    item {
                        NextPrayerHeroCard(
                            schedule = schedule,
                            use24HourFormat = uiState.use24HourFormat,
                        )
                    }

                    items(
                        items = schedule.prayers,
                        key = { (type) -> type.name },
                    ) { prayerItem ->
                        PrayerCardItem(
                            prayerItem = prayerItem,
                            date = schedule.date,
                            use24HourFormat = uiState.use24HourFormat,
                            onToggleNotification = { onToggleNotification(prayerItem.type) },
                        )
                    }
                }
            } else {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator()
                }
            }
        }
    }
}

@Composable
private fun LocationHeaderCard(
    schedule: DailyPrayerSchedule,
    isLoadingLocation: Boolean,
    onRefreshLocation: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ElevatedCard(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.LocationOn,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "${schedule.locationData.cityName}, ${schedule.locationData.countryName}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                val formattedGregorianDate = remember(schedule.date) {
                    val formatter = DateTimeFormatter.ofPattern("EEEE, dd MMMM yyyy", Locale.getDefault())
                    schedule.date.format(formatter)
                }
                Text(
                    text = formattedGregorianDate,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = schedule.hijriDateFormatted,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                )
            }

            IconButton(
                onClick = onRefreshLocation,
                enabled = !isLoadingLocation,
            ) {
                if (isLoadingLocation) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        strokeWidth = 2.dp,
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = stringResource(R.string.refresh_location),
                    )
                }
            }
        }
    }
}

@Composable
private fun NextPrayerHeroCard(
    schedule: DailyPrayerSchedule,
    use24HourFormat: Boolean,
    modifier: Modifier = Modifier,
) {
    val nextPrayerItem = schedule.nextPrayer ?: return
    val prayerNameResId = getPrayerDisplayNameResId(nextPrayerItem.type, schedule.date)
    val formattedNextTime = remember(nextPrayerItem.localTime, use24HourFormat) {
        formatLocalTime(nextPrayerItem.localTime, use24HourFormat)
    }

    ElevatedCard(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = stringResource(R.string.next_prayer),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f),
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(prayerNameResId),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = formattedNextTime,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium,
            )
            Spacer(modifier = Modifier.height(16.dp))

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.3f),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Default.Schedule,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = formatDuration(schedule.timeRemainingToNext),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        fontSize = 24.sp,
                    )
                }
            }
        }
    }
}

@Composable
private fun PrayerCardItem(
    prayerItem: PrayerItem,
    date: LocalDate,
    use24HourFormat: Boolean,
    onToggleNotification: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isHighlighted = prayerItem.isNext || prayerItem.isCurrent
    val containerColor = if (isHighlighted) {
        MaterialTheme.colorScheme.secondaryContainer
    } else {
        MaterialTheme.colorScheme.surface
    }

    val contentColor = if (isHighlighted) {
        MaterialTheme.colorScheme.onSecondaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    }

    val nameResId = getPrayerDisplayNameResId(prayerItem.type, date)
    val formattedTime = remember(prayerItem.localTime, use24HourFormat) {
        formatLocalTime(prayerItem.localTime, use24HourFormat)
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = containerColor,
            contentColor = contentColor,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                Text(
                    text = stringResource(nameResId),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = if (isHighlighted) FontWeight.Bold else FontWeight.SemiBold,
                )
                if (prayerItem.isNext) {
                    Text(
                        text = stringResource(R.string.next_prayer),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = formattedTime,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.End,
                )
                Spacer(modifier = Modifier.width(8.dp))

                IconButton(onClick = onToggleNotification) {
                    val icon = if (prayerItem.isNotificationEnabled) {
                        Icons.Default.Notifications
                    } else {
                        Icons.Default.NotificationsOff
                    }
                    val description = if (prayerItem.isNotificationEnabled) {
                        stringResource(R.string.notification_enabled)
                    } else {
                        stringResource(R.string.notification_disabled)
                    }
                    Icon(
                        imageVector = icon,
                        contentDescription = description,
                        tint = if (prayerItem.isNotificationEnabled) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                        },
                    )
                }
            }
        }
    }
}

private fun getPrayerDisplayNameResId(type: PrayerType, date: LocalDate): Int {
    return if ((type == PrayerType.DHUHR) && (date.dayOfWeek == DayOfWeek.FRIDAY)) {
        R.string.prayer_jumuah
    } else {
        type.nameResId
    }
}

private fun formatLocalTime(localTime: LocalTime, use24HourFormat: Boolean): String {
    val pattern = if (use24HourFormat) "HH:mm" else "hh:mm a"
    val formatter = DateTimeFormatter.ofPattern(pattern, Locale.getDefault())
    return localTime.format(formatter)
}

private fun formatDuration(duration: Duration?): String {
    if ((duration == null) || duration.isNegative) return "00:00:00"
    val seconds = duration.seconds
    val hours = seconds / 3600
    val minutes = (seconds % 3600) / 60
    val secs = seconds % 60
    return String.format(Locale.getDefault(), "%02d:%02d:%02d", hours, minutes, secs)
}

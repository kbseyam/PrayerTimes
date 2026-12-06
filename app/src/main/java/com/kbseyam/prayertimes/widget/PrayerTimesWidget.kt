package com.kbseyam.prayertimes.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.text.format.DateFormat
import android.util.Log
import android.widget.RemoteViews
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import androidx.datastore.preferences.core.Preferences
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.ImageProvider
import androidx.glance.LocalGlanceId
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.state.getAppWidgetState
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.state.GlanceStateDefinition
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.kbseyam.prayertimes.MainActivity
import com.kbseyam.prayertimes.R
import com.kbseyam.prayertimes.core.data.repository.SavedCitiesRepository
import com.kbseyam.prayertimes.core.datastore.DataStoreManager
import com.kbseyam.prayertimes.core.model.DailyPrayerSchedule
import com.kbseyam.prayertimes.core.model.PrayerItem
import com.kbseyam.prayertimes.core.prayer.PrayerCalculator
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import java.time.Clock
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.DecimalStyle
import java.util.Locale

class PrayerTimesWidget : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Exact

    override val stateDefinition: GlanceStateDefinition<*> = PreferencesGlanceStateDefinition

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface WidgetEntryPoint {
        fun dataStoreManager(): DataStoreManager
        fun savedCitiesRepository(): SavedCitiesRepository
        fun prayerCalculator(): PrayerCalculator
        fun clock(): Clock
    }

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val entryPoint = EntryPointAccessors.fromApplication(
            context.applicationContext,
            WidgetEntryPoint::class.java,
        )

        val initialPrefs = try {
            entryPoint.dataStoreManager().userPreferencesFlow.first()
        } catch (_: Exception) {
            null
        }
        val initialSavedCities = try {
            entryPoint.savedCitiesRepository().observeSavedCities().first()
        } catch (_: Exception) {
            emptyList()
        }
        val initialSelectedCityId = try {
            val prefs = getAppWidgetState(
                context = context,
                definition = PreferencesGlanceStateDefinition,
                glanceId = id,
            )
            WidgetThemeState.readSelectedCityId(prefs)
        } catch (_: Exception) {
            null
        }
        val initialSchedule = initialPrefs?.let { prefs ->
            calculateWidgetSchedule(
                prayerCalculator = entryPoint.prayerCalculator(),
                userPreferences = prefs,
                savedCities = initialSavedCities,
                selectedCityId = initialSelectedCityId,
                referenceInstant = entryPoint.clock().instant(),
            )
        }

        provideContent {
            val widgetPrefs = currentState<Preferences>()
            val themeMode = WidgetThemeState.readThemeMode(widgetPrefs)
            val selectedCityId = WidgetThemeState.readSelectedCityId(widgetPrefs)
            val colorProviders = WidgetThemeState.resolveColorProviders(
                context = context,
                mode = themeMode,
            )
            val activeLocale = getActiveWidgetLocale(context)
            val localizedContext = remember(activeLocale) {
                getLocalizedContext(context, activeLocale)
            }
            val use24HourFormat = DateFormat.is24HourFormat(context)
            val currentStatePair by remember {
                combine(
                    entryPoint.dataStoreManager().userPreferencesFlow,
                    entryPoint.savedCitiesRepository().observeSavedCities(),
                ) { prefs, cities -> prefs to cities }
            }.collectAsState(initial = initialPrefs to initialSavedCities)
            val (currentPrefs, savedCities) = currentStatePair
            val schedule = remember(currentPrefs, savedCities, selectedCityId) {
                currentPrefs?.let { prefs ->
                    calculateWidgetSchedule(
                        prayerCalculator = entryPoint.prayerCalculator(),
                        userPreferences = prefs,
                        savedCities = savedCities,
                        selectedCityId = selectedCityId,
                        referenceInstant = entryPoint.clock().instant(),
                    )
                } ?: initialSchedule
            }

            GlanceTheme(colors = colorProviders) {
                WidgetContent(
                    context = context,
                    localizedContext = localizedContext,
                    activeLocale = activeLocale,
                    use24HourFormat = use24HourFormat,
                    schedule = schedule,
                )
            }
        }
    }

    override suspend fun onDelete(context: Context, glanceId: GlanceId) {
        super.onDelete(context, glanceId)
        // GlanceAppWidget.deleted automatically removes the per-widget DataStore in its finally block.
    }

    override fun onCompositionError(
        context: Context,
        glanceId: GlanceId,
        appWidgetId: Int,
        throwable: Throwable,
    ) {
        Log.e(TAG, "Failed to compose widget $appWidgetId", throwable)
        val fallbackView = RemoteViews(context.packageName, R.layout.widget_initial_layout)
        AppWidgetManager.getInstance(context).updateAppWidget(appWidgetId, fallbackView)
    }

    @Composable
    private fun WidgetContent(
        context: Context,
        localizedContext: Context,
        activeLocale: Locale,
        use24HourFormat: Boolean,
        schedule: DailyPrayerSchedule?,
    ) {
        val size = LocalSize.current
        val glanceId = LocalGlanceId.current
        val widgetIdHash = glanceId.hashCode()

        // Cell dimensions classification on real launchers:
        // 1-cell width is width < 150.dp (e.g. 1x1, 1x2, 1x3)
        // 1-cell height is height < 105.dp
        // At least 3 cells width is width >= 220.dp
        val isOneCellWide = size.width < 150.dp
        val isOneCellHeight = size.height < 105.dp
        val isAtLeastThreeCellsWide = size.width >= 220.dp

        // Disallowed sizes:
        // - Any 1-cell wide widget (1x1, 1x2, 1x3) -> width < 150.dp
        // - Any 1-cell height widget that is less than 3 cells wide (1x1, 2x1) -> height < 105.dp && width < 220.dp
        val isTooSmall = isOneCellWide || (isOneCellHeight && !isAtLeastThreeCellsWide)

        // Horizontal layout is used ONLY when height is 1 cell AND width is at least 3 cells (3x1, 4x1)
        val isHorizontal = isOneCellHeight && isAtLeastThreeCellsWide

        val widgetTypeExtra = if (isHorizontal) {
            MainActivity.WIDGET_TYPE_HORIZONTAL
        } else {
            MainActivity.WIDGET_TYPE_VERTICAL
        }

        val widgetUriType = if (isHorizontal) "horizontal" else "vertical"

        val intent = Intent(context, MainActivity::class.java).apply {
            action = "${MainActivity.ACTION_SHOW_PRAYER_TIMES}.${if (isHorizontal) "HORIZONTAL" else "VERTICAL"}"
            putExtra(MainActivity.EXTRA_WIDGET_TYPE, widgetTypeExtra)
            data = "widget://prayertimes/$widgetUriType/$widgetIdHash".toUri()
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }

        if (isTooSmall) {
            Box(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .appWidgetBackground()
                    .background(GlanceTheme.colors.widgetBackground)
                    .cornerRadius(android.R.dimen.system_app_widget_background_radius)
                    .padding(8.dp)
                    .clickable(actionStartActivity(intent)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = localizedContext.getString(R.string.widget_size_too_small),
                    style = TextStyle(
                        color = GlanceTheme.colors.onSurfaceVariant,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                )
            }
        } else if (isHorizontal) {
            val outerPadding = if (size.width < 220.dp) 4.dp else 8.dp
            Box(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .appWidgetBackground()
                    .background(GlanceTheme.colors.widgetBackground)
                    .cornerRadius(android.R.dimen.system_app_widget_background_radius)
                    .padding(outerPadding)
                    .clickable(actionStartActivity(intent)),
                contentAlignment = Alignment.TopStart,
            ) {
                if (schedule == null) {
                    Box(
                        modifier = GlanceModifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = localizedContext.getString(R.string.widget_location_loading),
                            style = TextStyle(
                                color = GlanceTheme.colors.onSurfaceVariant,
                                fontSize = 14.sp,
                            ),
                        )
                    }
                } else {
                    WidgetHorizontalScheduleContent(
                        context = localizedContext,
                        activeLocale = activeLocale,
                        use24HourFormat = use24HourFormat,
                        schedule = schedule,
                        size = size,
                    )
                }
            }
        } else {
            val (outerPaddingStartEnd, outerPaddingTopBottom) = when {
                size.height < 150.dp -> Pair(8.dp, 6.dp)
                else -> Pair(12.dp, 10.dp)
            }

            Box(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .appWidgetBackground()
                    .background(GlanceTheme.colors.widgetBackground)
                    .cornerRadius(android.R.dimen.system_app_widget_background_radius)
                    .padding(
                        start = outerPaddingStartEnd,
                        end = outerPaddingStartEnd,
                        top = outerPaddingTopBottom,
                        bottom = outerPaddingTopBottom,
                    )
                    .clickable(actionStartActivity(intent)),
                contentAlignment = Alignment.TopStart,
            ) {
                if (schedule == null) {
                    Box(
                        modifier = GlanceModifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = localizedContext.getString(R.string.widget_location_loading),
                            style = TextStyle(
                                color = GlanceTheme.colors.onSurfaceVariant,
                                fontSize = 14.sp,
                            ),
                        )
                    }
                } else {
                    WidgetVerticalScheduleContent(
                        context = localizedContext,
                        activeLocale = activeLocale,
                        use24HourFormat = use24HourFormat,
                        schedule = schedule,
                        size = size,
                    )
                }
            }
        }
    }

    @Composable
    private fun WidgetHorizontalScheduleContent(
        context: Context,
        activeLocale: Locale,
        use24HourFormat: Boolean,
        schedule: DailyPrayerSchedule,
        size: DpSize,
    ) {
        val lastIndex = schedule.prayers.lastIndex
        val nameFontSize = if (size.width < 220.dp) 10.sp else 12.sp
        val timeFontSize = if (size.width < 220.dp) 9.sp else 11.sp
        val cardSpacing = if (size.width < 220.dp) 1.dp else 2.dp
        val cardPadding = if (size.width < 220.dp) 3.dp else 4.dp

        Row(
            modifier = GlanceModifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            schedule.prayers.forEachIndexed { index, prayer ->
                val shapeResId = when (index) {
                    0 -> R.drawable.widget_shape_horizontal_start
                    lastIndex -> R.drawable.widget_shape_horizontal_end
                    else -> R.drawable.widget_shape_middle
                }
                PrayerGlanceCardHorizontal(
                    context = context,
                    activeLocale = activeLocale,
                    use24HourFormat = use24HourFormat,
                    scheduleDate = schedule.date,
                    prayer = prayer,
                    shapeResId = shapeResId,
                    nameFontSize = nameFontSize,
                    timeFontSize = timeFontSize,
                    cardPadding = cardPadding,
                    cardSpacing = cardSpacing,
                    modifier = GlanceModifier.defaultWeight().fillMaxHeight(),
                )
            }
        }
    }

    @Composable
    private fun PrayerGlanceCardHorizontal(
        context: Context,
        activeLocale: Locale,
        use24HourFormat: Boolean,
        scheduleDate: LocalDate,
        prayer: PrayerItem,
        shapeResId: Int,
        nameFontSize: TextUnit,
        timeFontSize: TextUnit,
        cardPadding: Dp,
        cardSpacing: Dp,
        modifier: GlanceModifier = GlanceModifier,
    ) {
        val timePattern = resolveWidgetTimePattern(
            isHorizontal = true,
            use24HourFormat = use24HourFormat,
        )
        val timeFormatter = DateTimeFormatter.ofPattern(timePattern, activeLocale)
            .withDecimalStyle(DecimalStyle.of(activeLocale))
        val rawName = context.getString(resolveWidgetPrayerNameResId(prayer.type, scheduleDate))
        val prayerName = if (prayer.isNext) {
            context.getString(R.string.widget_next_prayer_bullet, rawName)
        } else {
            rawName
        }
        val prayerTime = prayer.localTime.format(timeFormatter)

        val containerColor = if (prayer.isNext) {
            GlanceTheme.colors.primaryContainer
        } else {
            GlanceTheme.colors.surfaceVariant
        }
        val textColor = if (prayer.isNext) {
            GlanceTheme.colors.onPrimaryContainer
        } else {
            GlanceTheme.colors.onSurface
        }

        Box(
            modifier = modifier.padding(horizontal = cardSpacing),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .background(
                        imageProvider = ImageProvider(shapeResId),
                        colorFilter = ColorFilter.tint(containerColor),
                    )
                    .padding(vertical = cardPadding, horizontal = 2.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = prayerName,
                    style = TextStyle(
                        color = textColor,
                        fontWeight = FontWeight.Bold,
                        fontSize = nameFontSize,
                    ),
                    maxLines = 1,
                )
                Spacer(modifier = GlanceModifier.height(1.dp))
                Text(
                    text = prayerTime,
                    style = TextStyle(
                        color = textColor,
                        fontWeight = if (prayer.isNext) FontWeight.Bold else FontWeight.Normal,
                        fontSize = timeFontSize,
                    ),
                    maxLines = 1,
                )
            }
        }
    }

    @Composable
    private fun WidgetVerticalScheduleContent(
        context: Context,
        activeLocale: Locale,
        use24HourFormat: Boolean,
        schedule: DailyPrayerSchedule,
        size: DpSize,
    ) {
        val (fontSize, rowVerticalPadding, rowHorizontalPadding, itemSpacing) = when {
            size.height < 150.dp -> Quadruple(11.5.sp, 2.dp, 8.dp, 1.dp)
            else -> Quadruple(14.sp, 4.dp, 12.dp, 2.dp)
        }
        val lastIndex = schedule.prayers.lastIndex

        Column(
            modifier = GlanceModifier.fillMaxSize(),
        ) {
            schedule.prayers.forEachIndexed { index, prayer ->
                val shapeResId = when (index) {
                    0 -> R.drawable.widget_shape_vertical_top
                    lastIndex -> R.drawable.widget_shape_vertical_bottom
                    else -> R.drawable.widget_shape_middle
                }
                PrayerGlanceRowVertical(
                    context = context,
                    activeLocale = activeLocale,
                    use24HourFormat = use24HourFormat,
                    scheduleDate = schedule.date,
                    prayer = prayer,
                    shapeResId = shapeResId,
                    fontSize = fontSize,
                    rowVerticalPadding = rowVerticalPadding,
                    rowHorizontalPadding = rowHorizontalPadding,
                    itemSpacing = itemSpacing,
                    modifier = GlanceModifier.defaultWeight().fillMaxWidth(),
                )
            }
        }
    }

    private data class Quadruple<A, B, C, D>(
        val first: A,
        val second: B,
        val third: C,
        val fourth: D,
    )

    @Composable
    private fun PrayerGlanceRowVertical(
        context: Context,
        activeLocale: Locale,
        use24HourFormat: Boolean,
        scheduleDate: LocalDate,
        prayer: PrayerItem,
        shapeResId: Int,
        fontSize: TextUnit,
        rowVerticalPadding: Dp,
        rowHorizontalPadding: Dp,
        itemSpacing: Dp,
        modifier: GlanceModifier = GlanceModifier,
    ) {
        val timePattern = resolveWidgetTimePattern(
            isHorizontal = false,
            use24HourFormat = use24HourFormat,
        )
        val timeFormatter = DateTimeFormatter.ofPattern(timePattern, activeLocale)
            .withDecimalStyle(DecimalStyle.of(activeLocale))
        val rawName = context.getString(resolveWidgetPrayerNameResId(prayer.type, scheduleDate))
        val prayerName = if (prayer.isNext) {
            context.getString(R.string.widget_next_prayer_bullet, rawName)
        } else {
            rawName
        }
        val prayerTime = prayer.localTime.format(timeFormatter)

        val containerColor = if (prayer.isNext) {
            GlanceTheme.colors.primaryContainer
        } else {
            GlanceTheme.colors.surfaceVariant
        }
        val textColor = if (prayer.isNext) {
            GlanceTheme.colors.onPrimaryContainer
        } else {
            GlanceTheme.colors.onSurface
        }

        Box(
            modifier = modifier.padding(vertical = itemSpacing),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .background(
                        imageProvider = ImageProvider(shapeResId),
                        colorFilter = ColorFilter.tint(containerColor),
                    )
                    .padding(horizontal = rowHorizontalPadding, vertical = rowVerticalPadding),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = prayerName,
                    style = TextStyle(
                        color = textColor,
                        fontWeight = FontWeight.Bold,
                        fontSize = fontSize,
                    ),
                    maxLines = 1,
                )
                Spacer(modifier = GlanceModifier.defaultWeight())
                Text(
                    text = prayerTime,
                    style = TextStyle(
                        color = textColor,
                        fontWeight = FontWeight.Bold,
                        fontSize = fontSize,
                    ),
                    maxLines = 1,
                )
            }
        }
    }

    private fun getLocalizedContext(context: Context, locale: Locale): Context {
        val config = Configuration(context.resources.configuration)
        config.setLocale(locale)
        return context.createConfigurationContext(config)
    }

    companion object {
        private const val TAG = "PrayerTimesWidget"
    }
}

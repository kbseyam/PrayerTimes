package com.kbseyam.prayertimes.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.res.Configuration
import android.text.format.DateFormat
import android.util.Log
import android.widget.RemoteViews
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalGlanceId
import androidx.glance.LocalSize
import androidx.glance.action.ActionParameters
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.components.CircleIconButton
import androidx.glance.appwidget.components.Scaffold
import androidx.glance.appwidget.components.TitleBar
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.itemsIndexed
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
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.layout.wrapContentHeight
import androidx.glance.preview.ExperimentalGlancePreviewApi
import androidx.glance.preview.Preview
import androidx.glance.state.GlanceStateDefinition
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.kbseyam.prayertimes.R
import com.kbseyam.prayertimes.core.alarm.PrayerNotificationIntentFactory
import com.kbseyam.prayertimes.core.data.repository.SavedCitiesRepository
import com.kbseyam.prayertimes.core.database.entity.CityEntity
import com.kbseyam.prayertimes.core.datastore.DataStoreManager
import com.kbseyam.prayertimes.core.di.IoDispatcher
import com.kbseyam.prayertimes.core.model.DailyPrayerSchedule
import com.kbseyam.prayertimes.core.model.LocationData
import com.kbseyam.prayertimes.core.model.PrayerItem
import com.kbseyam.prayertimes.core.model.PrayerType
import com.kbseyam.prayertimes.core.model.UserPreferences
import com.kbseyam.prayertimes.core.prayer.PrayerCalculator
import com.kbseyam.prayertimes.core.ui.model.getLocalizedCityName
import com.kbseyam.prayertimes.core.ui.prayer.formatHijriDate
import com.kbseyam.prayertimes.core.ui.prayer.isolateLtr
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.DecimalStyle
import java.util.Locale

class RefreshWidgetAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters,
    ) {
        val entryPoint = EntryPointAccessors.fromApplication(
            context.applicationContext,
            WidgetUpdateWorker.WidgetWorkerEntryPoint::class.java,
        )
        updatePrayerTimesWidgets(
            context = context,
            ioDispatcher = entryPoint.ioDispatcher(),
        )
    }
}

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
        fun notificationIntentFactory(): PrayerNotificationIntentFactory
        @IoDispatcher
        fun ioDispatcher(): CoroutineDispatcher
    }

    private sealed interface WidgetSavedCitiesState {
        data object Unloaded : WidgetSavedCitiesState
        data class Loaded(val cities: List<CityEntity>) : WidgetSavedCitiesState
    }

    private data class ScheduleCacheKey(
        val prefs: UserPreferences?,
        val savedCities: List<CityEntity>,
        val selectedCityId: Int?,
        val revision: Long,
    )

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val entryPoint = EntryPointAccessors.fromApplication(
            context.applicationContext,
            WidgetEntryPoint::class.java,
        )
        val appWidgetId = runCatching {
            GlanceAppWidgetManager(context).getAppWidgetId(id)
        }.getOrDefault(AppWidgetManager.INVALID_APPWIDGET_ID)

        val initialPrefs: UserPreferences?
        val initialWidgetPrefs: Preferences?
        coroutineScope {
            val prefsDeferred = async {
                try {
                    entryPoint.dataStoreManager().userPreferencesFlow.first()
                } catch (_: Exception) {
                    runCatching { entryPoint.dataStoreManager().getInitialUserPreferences() }.getOrNull()
                }
            }
            val widgetPrefsDeferred = async {
                try {
                    getAppWidgetState(
                        context = context,
                        definition = PreferencesGlanceStateDefinition,
                        glanceId = id,
                    )
                } catch (_: Exception) {
                    null
                }
            }
            initialPrefs = prefsDeferred.await()
            initialWidgetPrefs = widgetPrefsDeferred.await()
        }
        val initialSelectedCityId = initialWidgetPrefs?.let(WidgetThemeState::readSelectedCityId)
        val initialSavedCitiesState: WidgetSavedCitiesState = if (initialSelectedCityId != null) {
            try {
                WidgetSavedCitiesState.Loaded(
                    entryPoint.savedCitiesRepository().observeSavedCities().first(),
                )
            } catch (_: Exception) {
                WidgetSavedCitiesState.Loaded(emptyList())
            }
        } else {
            WidgetSavedCitiesState.Unloaded
        }
        val initialSavedCities = (initialSavedCitiesState as? WidgetSavedCitiesState.Loaded)
            ?.cities
            .orEmpty()
        val initialRevision = initialWidgetPrefs?.let(WidgetThemeState::readRevision) ?: 0L
        val initialSchedule = initialPrefs?.let { prefs ->
            calculateWidgetSchedule(
                prayerCalculator = entryPoint.prayerCalculator(),
                userPreferences = prefs,
                savedCities = initialSavedCities,
                selectedCityId = initialSelectedCityId,
                referenceInstant = entryPoint.clock().instant(),
            )
        }

        // Hoist computed schedule across SizeMode.Exact passes for the same revision/data snapshot.
        var cachedKey = ScheduleCacheKey(
            prefs = initialPrefs,
            savedCities = initialSavedCities,
            selectedCityId = initialSelectedCityId,
            revision = initialRevision,
        )
        var cachedSchedule = initialSchedule

        provideContent {
            LaunchedEffect(Unit) {
                withContext(entryPoint.ioDispatcher()) {
                    WidgetUpdateWorker.ensureTransitionScheduledIfMissing(
                        context = context,
                        ioDispatcher = entryPoint.ioDispatcher(),
                    )
                }
            }

            val widgetPrefs = currentState<Preferences>()
            val themeMode = WidgetThemeState.readThemeMode(widgetPrefs)
            val selectedCityId = WidgetThemeState.readSelectedCityId(widgetPrefs)
            val showCityName = WidgetThemeState.readShowCityName(widgetPrefs)
            val showRefreshButton = WidgetThemeState.readShowRefreshButton(widgetPrefs)
            val revision = WidgetThemeState.readRevision(widgetPrefs)
            val activeLocale = getActiveWidgetLocale(context)
            val localizedContext = remember(activeLocale) {
                getLocalizedContext(context, activeLocale)
            }
            val use24HourFormat = remember(context, revision) {
                DateFormat.is24HourFormat(context)
            }
            val currentPrefs = remember {
                entryPoint.dataStoreManager().userPreferencesFlow
            }.collectAsState(initial = initialPrefs).value
            val savedCitiesState: WidgetSavedCitiesState = if (selectedCityId != null) {
                remember {
                    entryPoint.savedCitiesRepository().observeSavedCities()
                        .map<List<CityEntity>, WidgetSavedCitiesState> { WidgetSavedCitiesState.Loaded(it) }
                }.collectAsState(initial = initialSavedCitiesState).value
            } else {
                WidgetSavedCitiesState.Loaded(emptyList())
            }
            val isSavedCitiesReady = (selectedCityId == null) ||
                (savedCitiesState is WidgetSavedCitiesState.Loaded)
            val savedCities = (savedCitiesState as? WidgetSavedCitiesState.Loaded)
                ?.cities
                .orEmpty()

            val currentKey = ScheduleCacheKey(
                prefs = currentPrefs,
                savedCities = savedCities,
                selectedCityId = selectedCityId,
                revision = revision,
            )
            val now = entryPoint.clock().instant()
            val schedule = if (!isSavedCitiesReady) {
                cachedSchedule ?: initialSchedule
            } else if ((currentKey == cachedKey) && isCachedWidgetScheduleValid(cachedSchedule, now)) {
                cachedSchedule
            } else {
                (currentPrefs?.let { prefs ->
                    calculateWidgetSchedule(
                        prayerCalculator = entryPoint.prayerCalculator(),
                        userPreferences = prefs,
                        savedCities = savedCities,
                        selectedCityId = selectedCityId,
                        referenceInstant = now,
                    )
                } ?: initialSchedule).also { computed ->
                    cachedKey = currentKey
                    cachedSchedule = computed
                }
            }

            if (isSavedCitiesReady) {
                SideEffect {
                    WidgetCompositionTracker.markComposed(
                        appWidgetId = appWidgetId,
                        revision = revision,
                    )
                }
            }

            PrayerTimesWidgetTheme(
                context = context,
                mode = themeMode,
            ) {
                WidgetContent(
                    context = context,
                    localizedContext = localizedContext,
                    activeLocale = activeLocale,
                    use24HourFormat = use24HourFormat,
                    schedule = schedule,
                    showCityName = showCityName,
                    showRefreshButton = showRefreshButton,
                    intentFactory = entryPoint.notificationIntentFactory(),
                )
            }
        }
    }

    override suspend fun onDelete(context: Context, glanceId: GlanceId) {
        val appWidgetId = runCatching {
            GlanceAppWidgetManager(context).getAppWidgetId(glanceId)
        }.getOrDefault(AppWidgetManager.INVALID_APPWIDGET_ID)
        WidgetCompositionTracker.clear(appWidgetId)
        super.onDelete(context, glanceId)
        WidgetUpdateWorker.syncScheduleWithWidgetPresence(context)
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
        showCityName: Boolean,
        showRefreshButton: Boolean,
        intentFactory: PrayerNotificationIntentFactory,
    ) {
        val size = LocalSize.current
        val glanceId = LocalGlanceId.current
        val widgetIdHash = glanceId.hashCode()
        val tier = resolveWidgetLayoutTier(size)
        val isHorizontal = (tier == WidgetLayoutTier.HORIZONTAL_STRIP)

        val intent = intentFactory.createOpenPrayerTimesFromWidgetIntent(
            context = context,
            isHorizontal = isHorizontal,
            widgetIdHash = widgetIdHash,
        )

        PrayerTimesWidgetScaffoldContent(
            localizedContext = localizedContext,
            activeLocale = activeLocale,
            use24HourFormat = use24HourFormat,
            schedule = schedule,
            showCityName = showCityName,
            showRefreshButton = showRefreshButton,
            size = size,
            scaffoldModifier = GlanceModifier.clickable(actionStartActivity(intent)),
        )
    }

    companion object {
        private const val TAG = "PrayerTimesWidget"
    }
}

@Composable
private fun PrayerTimesWidgetScaffoldContent(
    localizedContext: Context,
    activeLocale: Locale,
    use24HourFormat: Boolean,
    schedule: DailyPrayerSchedule?,
    showCityName: Boolean = false,
    showRefreshButton: Boolean = false,
    size: DpSize = LocalSize.current,
    scaffoldModifier: GlanceModifier = GlanceModifier,
) {
    val tier = resolveWidgetLayoutTier(size)
    val headerMode = resolveWidgetHeaderMode(
        tier = tier,
        height = size.height,
        hasSchedule = schedule != null,
        showCityName = showCityName,
        showRefreshButton = showRefreshButton,
    )
    val hasTitleBar = headerMode == WidgetHeaderMode.TITLE_BAR
    val hasCompactRefreshBar = headerMode == WidgetHeaderMode.COMPACT_REFRESH_ONLY

    val horizontalPadding = when (tier) {
        WidgetLayoutTier.TOO_SMALL -> 8.dp
        WidgetLayoutTier.COMPACT_VERTICAL -> if (size.width < 150.dp) 6.dp else 8.dp
        WidgetLayoutTier.HORIZONTAL_STRIP -> when {
            size.width < 270.dp -> 6.dp
            size.width >= 360.dp -> 10.dp
            else -> 8.dp
        }
        WidgetLayoutTier.STANDARD_VERTICAL,
        WidgetLayoutTier.WIDE_HERO_SPLIT,
        -> 12.dp
    }
    val verticalPadding = when {
        tier == WidgetLayoutTier.TOO_SMALL -> 8.dp
        tier == WidgetLayoutTier.HORIZONTAL_STRIP -> if (size.height < 74.dp) 6.dp else 8.dp
        hasTitleBar -> 12.dp
        hasCompactRefreshBar -> 10.dp
        size.height < 150.dp -> 6.dp
        else -> 10.dp
    }

    Scaffold(
        modifier = scaffoldModifier,
        backgroundColor = GlanceTheme.colors.widgetBackground,
        horizontalPadding = horizontalPadding,
        titleBar = if (hasTitleBar && (schedule != null)) {
            {
                TitleBar(
                    startIcon = ImageProvider(R.drawable.ic_widget_location),
                    title = schedule.locationData.getLocalizedCityName(localizedContext),
                    iconColor = GlanceTheme.colors.primary,
                    textColor = GlanceTheme.colors.onSurface,
                    actions = if (showRefreshButton) {
                        {
                            CircleIconButton(
                                imageProvider = ImageProvider(R.drawable.ic_widget_refresh),
                                contentDescription = localizedContext.getString(
                                    R.string.widget_refresh_content_description,
                                ),
                                contentColor = GlanceTheme.colors.onSurfaceVariant,
                                backgroundColor = null,
                                onClick = actionRunCallback<RefreshWidgetAction>(),
                            )
                        }
                    } else {
                        {}
                    },
                )
            }
        } else {
            null
        },
    ) {
        val contentModifier = when {
            hasTitleBar -> GlanceModifier
                .fillMaxSize()
                .padding(bottom = verticalPadding)
            hasCompactRefreshBar -> GlanceModifier
                .fillMaxSize()
                .padding(top = 6.dp, bottom = verticalPadding)
            else -> GlanceModifier
                .fillMaxSize()
                .padding(vertical = verticalPadding)
        }

        Box(
            modifier = contentModifier,
            contentAlignment = if ((tier == WidgetLayoutTier.TOO_SMALL) || (schedule == null)) {
                Alignment.Center
            } else {
                Alignment.TopStart
            },
        ) {
            when {
                tier == WidgetLayoutTier.TOO_SMALL -> {
                    Text(
                        text = localizedContext.getString(R.string.widget_size_too_small),
                        style = TextStyle(
                            color = GlanceTheme.colors.onSurfaceVariant,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                    )
                }
                schedule == null -> {
                    Text(
                        text = localizedContext.getString(R.string.widget_location_loading),
                        style = TextStyle(
                            color = GlanceTheme.colors.onSurfaceVariant,
                            fontSize = 14.sp,
                        ),
                    )
                }
                tier == WidgetLayoutTier.HORIZONTAL_STRIP -> {
                    WidgetHorizontalScheduleContent(
                        context = localizedContext,
                        activeLocale = activeLocale,
                        use24HourFormat = use24HourFormat,
                        schedule = schedule,
                        totalWidth = size.width,
                        totalHeight = size.height,
                        showCityName = showCityName,
                        showRefreshButton = showRefreshButton,
                    )
                }
                tier == WidgetLayoutTier.WIDE_HERO_SPLIT -> {
                    val contentHeight = when {
                        hasTitleBar -> size.height - 56.dp - verticalPadding
                        hasCompactRefreshBar -> size.height - COMPACT_REFRESH_HEADER_HEIGHT - 6.dp - verticalPadding
                        else -> size.height - (verticalPadding * 2)
                    }
                    val heroContent: @Composable () -> Unit = {
                        WidgetWideHeroSplitContent(
                            context = localizedContext,
                            activeLocale = activeLocale,
                            use24HourFormat = use24HourFormat,
                            schedule = schedule,
                            totalWidth = size.width - (horizontalPadding * 2),
                            availableHeight = contentHeight,
                            showCityInHero = showCityName && !hasTitleBar,
                        )
                    }
                    if (hasCompactRefreshBar) {
                        Column(modifier = GlanceModifier.fillMaxSize()) {
                            WidgetCompactRefreshHeaderRow(context = localizedContext)
                            Box(modifier = GlanceModifier.defaultWeight().fillMaxWidth()) {
                                heroContent()
                            }
                        }
                    } else {
                        heroContent()
                    }
                }
                else -> {
                    val showSummaryBanner = (tier == WidgetLayoutTier.STANDARD_VERTICAL) && (size.height >= 245.dp)
                    val bannerHeight = if (showSummaryBanner) 28.dp else 0.dp
                    val contentHeight = (
                        when {
                            hasTitleBar -> size.height - 56.dp - verticalPadding
                            hasCompactRefreshBar -> size.height - COMPACT_REFRESH_HEADER_HEIGHT - 6.dp - verticalPadding
                            else -> size.height - (verticalPadding * 2)
                        }
                    ) - bannerHeight
                    if (hasCompactRefreshBar) {
                        Column(modifier = GlanceModifier.fillMaxSize()) {
                            WidgetCompactRefreshHeaderRow(context = localizedContext)
                            Box(modifier = GlanceModifier.defaultWeight().fillMaxWidth()) {
                                WidgetStandardOrCompactVerticalContent(
                                    context = localizedContext,
                                    activeLocale = activeLocale,
                                    use24HourFormat = use24HourFormat,
                                    schedule = schedule,
                                    totalWidth = size.width - (horizontalPadding * 2),
                                    availableHeight = contentHeight,
                                    showSummaryBanner = showSummaryBanner,
                                )
                            }
                        }
                    } else {
                        WidgetStandardOrCompactVerticalContent(
                            context = localizedContext,
                            activeLocale = activeLocale,
                            use24HourFormat = use24HourFormat,
                            schedule = schedule,
                            totalWidth = size.width - (horizontalPadding * 2),
                            availableHeight = contentHeight,
                            showSummaryBanner = showSummaryBanner,
                        )
                    }
                }
            }
        }
    }
}

private val COMPACT_REFRESH_HEADER_HEIGHT = 36.dp

@Composable
private fun WidgetCompactRefreshHeaderRow(
    context: Context,
) {
    Row(
        modifier = GlanceModifier
            .fillMaxWidth()
            .padding(bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalAlignment = Alignment.End,
    ) {
        Box(
            modifier = GlanceModifier
                .width(48.dp)
                .height(32.dp)
                .cornerRadius(16.dp)
                .clickable(actionRunCallback<RefreshWidgetAction>()),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                provider = ImageProvider(R.drawable.ic_widget_refresh),
                contentDescription = context.getString(
                    R.string.widget_refresh_content_description,
                ),
                colorFilter = ColorFilter.tint(GlanceTheme.colors.onSurfaceVariant),
                modifier = GlanceModifier.size(16.dp),
            )
        }
    }
}

private data class WidgetRowStyleTokens(
    val containerColor: ColorProvider,
    val textColor: ColorProvider,
    val fontWeight: FontWeight,
)

@Composable
private fun resolveRowStyleTokens(visualState: WidgetPrayerVisualState): WidgetRowStyleTokens {
    return when (visualState) {
        WidgetPrayerVisualState.NEXT -> WidgetRowStyleTokens(
            containerColor = GlanceTheme.colors.primaryContainer,
            textColor = GlanceTheme.colors.onPrimaryContainer,
            fontWeight = FontWeight.Bold,
        )
        WidgetPrayerVisualState.UPCOMING -> WidgetRowStyleTokens(
            containerColor = GlanceTheme.colors.secondaryContainer,
            textColor = GlanceTheme.colors.onSecondaryContainer,
            fontWeight = FontWeight.Bold,
        )
        WidgetPrayerVisualState.PASSED -> WidgetRowStyleTokens(
            containerColor = GlanceTheme.colors.surfaceVariant,
            textColor = GlanceTheme.colors.onSurfaceVariant,
            fontWeight = FontWeight.Normal,
        )
    }
}

@Composable
internal fun WidgetHorizontalScheduleContent(
    context: Context,
    activeLocale: Locale,
    use24HourFormat: Boolean,
    schedule: DailyPrayerSchedule,
    totalWidth: Dp,
    totalHeight: Dp,
    showCityName: Boolean = false,
    showRefreshButton: Boolean = false,
) {
    val lastIndex = schedule.prayers.lastIndex
    val visualStates = remember(schedule.prayers) { resolveWidgetPrayerStates(schedule.prayers) }
    val nextTarget = remember(schedule) { resolveWidgetNextPrayerTarget(schedule) }
    val showHeader = shouldShowHorizontalHeader(
        totalHeight = totalHeight,
        showCityName = showCityName,
        showRefreshButton = showRefreshButton,
    )
    val showNextInHeader = showHeader && (totalWidth >= 300.dp)
    val cardSpacing = if (totalWidth < 270.dp) 1.dp else 2.dp
    val nameFontSize = when {
        totalWidth < 270.dp -> 10.sp
        totalWidth >= 360.dp -> 12.5.sp
        else -> 11.5.sp
    }
    val timeFontSize = when {
        totalWidth < 270.dp -> 10.sp
        totalWidth >= 360.dp -> 11.5.sp
        else -> 11.sp
    }

    val cellTimePattern = remember(use24HourFormat) {
        resolveWidgetTimePattern(
            isHorizontal = true,
            use24HourFormat = use24HourFormat,
        )
    }
    val cellTimeFormatter = remember(cellTimePattern, activeLocale) {
        DateTimeFormatter.ofPattern(cellTimePattern, activeLocale)
            .withDecimalStyle(DecimalStyle.of(activeLocale))
    }
    val headerTimePattern = remember(use24HourFormat) {
        resolveWidgetTimePattern(
            isHorizontal = false,
            use24HourFormat = use24HourFormat,
        )
    }
    val headerTimeFormatter = remember(headerTimePattern, activeLocale) {
        DateTimeFormatter.ofPattern(headerTimePattern, activeLocale)
            .withDecimalStyle(DecimalStyle.of(activeLocale))
    }

    Column(modifier = GlanceModifier.fillMaxSize()) {
        if (showHeader) {
            Row(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .padding(start = 4.dp, end = 2.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (showCityName) {
                    Image(
                        provider = ImageProvider(R.drawable.ic_widget_location),
                        contentDescription = null,
                        colorFilter = ColorFilter.tint(GlanceTheme.colors.primary),
                        modifier = GlanceModifier.size(13.dp),
                    )
                    Spacer(modifier = GlanceModifier.width(4.dp))
                    Text(
                        text = schedule.locationData.getLocalizedCityName(context),
                        style = TextStyle(
                            color = GlanceTheme.colors.onSurface,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        maxLines = 1,
                        modifier = GlanceModifier.defaultWeight(),
                    )
                } else {
                    Spacer(modifier = GlanceModifier.defaultWeight())
                }
                if (showNextInHeader && (nextTarget != null)) {
                    if (showCityName) {
                        Spacer(modifier = GlanceModifier.width(6.dp))
                    }
                    val nextName = context.getString(nextTarget.nameResId)
                    val nextTime = isolateLtr(nextTarget.localTime.format(headerTimeFormatter))
                    val badgeResId = resolveNextPrayerBannerTextResId(nextTarget.isTomorrow)
                    Box(
                        modifier = GlanceModifier
                            .background(GlanceTheme.colors.primaryContainer)
                            .cornerRadius(8.dp)
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = context.getString(badgeResId, nextName, nextTime),
                            style = TextStyle(
                                color = GlanceTheme.colors.onPrimaryContainer,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            maxLines = 1,
                        )
                    }
                }
                if (showRefreshButton) {
                    Spacer(modifier = GlanceModifier.width(4.dp))
                    val refreshTouchHeight = when {
                        totalHeight >= 92.dp -> 40.dp
                        totalHeight >= 88.dp -> 36.dp
                        else -> 32.dp
                    }
                    Box(
                        modifier = GlanceModifier
                            .width(48.dp)
                            .height(refreshTouchHeight)
                            .cornerRadius(16.dp)
                            .clickable(actionRunCallback<RefreshWidgetAction>()),
                        contentAlignment = Alignment.Center,
                    ) {
                        Image(
                            provider = ImageProvider(R.drawable.ic_widget_refresh),
                            contentDescription = context.getString(
                                R.string.widget_refresh_content_description,
                            ),
                            colorFilter = ColorFilter.tint(GlanceTheme.colors.onSurfaceVariant),
                            modifier = GlanceModifier.size(16.dp),
                        )
                    }
                }
            }
        }

        Row(
            modifier = GlanceModifier.defaultWeight().fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            schedule.prayers.forEachIndexed { index, prayer ->
                val visualState = visualStates[index]
                val shapeResId = when {
                    visualState == WidgetPrayerVisualState.NEXT -> R.drawable.widget_shape_pill
                    index == 0 -> R.drawable.widget_shape_horizontal_start
                    index == lastIndex -> R.drawable.widget_shape_horizontal_end
                    else -> R.drawable.widget_shape_middle
                }
                PrayerGlanceCardHorizontal(
                    context = context,
                    timeFormatter = cellTimeFormatter,
                    scheduleDate = schedule.date,
                    prayer = prayer,
                    visualState = visualState,
                    shapeResId = shapeResId,
                    cardSpacing = cardSpacing,
                    nameFontSize = nameFontSize,
                    timeFontSize = timeFontSize,
                    modifier = GlanceModifier.defaultWeight().fillMaxHeight(),
                )
            }
        }
    }
}

@Composable
private fun PrayerGlanceCardHorizontal(
    context: Context,
    timeFormatter: DateTimeFormatter,
    scheduleDate: LocalDate,
    prayer: PrayerItem,
    visualState: WidgetPrayerVisualState,
    shapeResId: Int,
    cardSpacing: Dp,
    nameFontSize: TextUnit,
    timeFontSize: TextUnit,
    modifier: GlanceModifier = GlanceModifier,
) {
    val prayerName = context.getString(resolveWidgetPrayerNameResId(prayer.type, scheduleDate))
    val prayerTime = isolateLtr(prayer.localTime.format(timeFormatter))
    val tokens = resolveRowStyleTokens(visualState)

    Box(
        modifier = modifier.padding(horizontal = cardSpacing),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(
                    imageProvider = ImageProvider(shapeResId),
                    colorFilter = ColorFilter.tint(tokens.containerColor),
                )
                .padding(vertical = 4.dp, horizontal = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = prayerName,
                style = TextStyle(
                    color = tokens.textColor,
                    fontWeight = if (visualState == WidgetPrayerVisualState.PASSED) FontWeight.Normal else FontWeight.Bold,
                    fontSize = nameFontSize,
                ),
                maxLines = 1,
            )
            Spacer(modifier = GlanceModifier.height(2.dp))
            Text(
                text = prayerTime,
                style = TextStyle(
                    color = tokens.textColor,
                    fontWeight = when (visualState) {
                        WidgetPrayerVisualState.NEXT -> FontWeight.Bold
                        WidgetPrayerVisualState.UPCOMING -> FontWeight.Medium
                        WidgetPrayerVisualState.PASSED -> FontWeight.Normal
                    },
                    fontSize = timeFontSize,
                ),
                maxLines = 1,
            )
        }
    }
}

@Composable
internal fun WidgetStandardOrCompactVerticalContent(
    context: Context,
    activeLocale: Locale,
    use24HourFormat: Boolean,
    schedule: DailyPrayerSchedule,
    totalWidth: Dp,
    availableHeight: Dp,
    showSummaryBanner: Boolean,
) {
    val nextTarget = remember(schedule) { resolveWidgetNextPrayerTarget(schedule) }
    val summaryTimePattern = remember(use24HourFormat) {
        resolveWidgetTimePattern(isHorizontal = false, use24HourFormat = use24HourFormat)
    }
    val summaryTimeFormatter = remember(summaryTimePattern, activeLocale) {
        DateTimeFormatter.ofPattern(summaryTimePattern, activeLocale)
            .withDecimalStyle(DecimalStyle.of(activeLocale))
    }

    Column(modifier = GlanceModifier.fillMaxSize()) {
        if (showSummaryBanner && (nextTarget != null)) {
            val nextPrayerName = context.getString(nextTarget.nameResId)
            val nextPrayerTime = isolateLtr(nextTarget.localTime.format(summaryTimeFormatter))
            val bannerResId = resolveNextPrayerBannerTextResId(nextTarget.isTomorrow)
            Row(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp, start = 4.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = context.getString(
                        bannerResId,
                        nextPrayerName,
                        nextPrayerTime,
                    ),
                    style = TextStyle(
                        color = GlanceTheme.colors.primary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    maxLines = 1,
                )
            }
        }
        WidgetVerticalScheduleContent(
            context = context,
            activeLocale = activeLocale,
            use24HourFormat = use24HourFormat,
            schedule = schedule,
            totalWidth = totalWidth,
            availableHeight = availableHeight,
            modifier = GlanceModifier.defaultWeight().fillMaxWidth(),
        )
    }
}

@Composable
internal fun WidgetWideHeroSplitContent(
    context: Context,
    activeLocale: Locale,
    use24HourFormat: Boolean,
    schedule: DailyPrayerSchedule,
    totalWidth: Dp,
    availableHeight: Dp,
    showCityInHero: Boolean,
) {
    val heroWidth = (totalWidth * 0.41f).coerceIn(108.dp, 184.dp)
    val listWidth = (totalWidth - heroWidth - 8.dp).coerceAtLeast(100.dp)
    val nextTarget = remember(schedule) { resolveWidgetNextPrayerTarget(schedule) }
    val timePattern = remember(use24HourFormat) {
        resolveWidgetTimePattern(
            isHorizontal = false,
            use24HourFormat = use24HourFormat,
        )
    }
    val timeFormatter = remember(timePattern, activeLocale) {
        DateTimeFormatter.ofPattern(timePattern, activeLocale)
            .withDecimalStyle(DecimalStyle.of(activeLocale))
    }

    Row(
        modifier = GlanceModifier.fillMaxSize(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = GlanceModifier
                .width(heroWidth)
                .fillMaxHeight()
                .background(GlanceTheme.colors.primaryContainer)
                .cornerRadius(20.dp)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalAlignment = Alignment.Start,
        ) {
            if (nextTarget != null) {
                val labelResId = if (nextTarget.isTomorrow) {
                    R.string.widget_next_prayer_tomorrow
                } else {
                    R.string.next_prayer
                }
                Text(
                    text = context.getString(labelResId),
                    style = TextStyle(
                        color = GlanceTheme.colors.onPrimaryContainer,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    maxLines = 1,
                )
                Spacer(modifier = GlanceModifier.height(4.dp))
                Text(
                    text = context.getString(nextTarget.nameResId),
                    style = TextStyle(
                        color = GlanceTheme.colors.onPrimaryContainer,
                        fontSize = if (availableHeight >= 180.dp) 20.sp else 17.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    maxLines = 1,
                )
                Spacer(modifier = GlanceModifier.height(2.dp))
                Text(
                    text = isolateLtr(nextTarget.localTime.format(timeFormatter)),
                    style = TextStyle(
                        color = GlanceTheme.colors.onPrimaryContainer,
                        fontSize = if (availableHeight >= 180.dp) 16.sp else 14.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    maxLines = 1,
                )
            }

            val formattedHijri = remember(context, schedule.hijrahDate) {
                formatHijriDate(context, schedule.hijrahDate)
            }
            if (showCityInHero || (formattedHijri.isNotBlank() && (availableHeight >= 165.dp))) {
                Spacer(modifier = GlanceModifier.defaultWeight())
                if (showCityInHero) {
                    Text(
                        text = schedule.locationData.getLocalizedCityName(context),
                        style = TextStyle(
                            color = GlanceTheme.colors.onPrimaryContainer,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        maxLines = 1,
                    )
                }
                if (formattedHijri.isNotBlank() && (availableHeight >= 165.dp)) {
                    Text(
                        text = formattedHijri,
                        style = TextStyle(
                            color = GlanceTheme.colors.onPrimaryContainer,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Normal,
                        ),
                        maxLines = 1,
                    )
                }
            }
        }

        Spacer(modifier = GlanceModifier.width(8.dp))

        WidgetVerticalScheduleContent(
            context = context,
            activeLocale = activeLocale,
            use24HourFormat = use24HourFormat,
            schedule = schedule,
            totalWidth = listWidth,
            availableHeight = availableHeight,
            modifier = GlanceModifier.defaultWeight().fillMaxHeight(),
        )
    }
}

@Composable
internal fun WidgetVerticalScheduleContent(
    context: Context,
    activeLocale: Locale,
    use24HourFormat: Boolean,
    schedule: DailyPrayerSchedule,
    totalWidth: Dp = 200.dp,
    availableHeight: Dp,
    modifier: GlanceModifier = GlanceModifier,
) {
    val isNarrowCompact = totalWidth < 138.dp
    val rowMetrics = when {
        isNarrowCompact -> VerticalRowMetrics(
            fontSize = 10.5.sp,
            rowVerticalPadding = 2.dp,
            rowHorizontalPadding = 6.dp,
            itemSpacing = 1.dp,
        )
        availableHeight < 165.dp -> VerticalRowMetrics(
            fontSize = 11.5.sp,
            rowVerticalPadding = 2.dp,
            rowHorizontalPadding = 8.dp,
            itemSpacing = 1.dp,
        )
        else -> VerticalRowMetrics(
            fontSize = 13.5.sp,
            rowVerticalPadding = 4.dp,
            rowHorizontalPadding = 12.dp,
            itemSpacing = 2.dp,
        )
    }
    val timePattern = resolveWidgetTimePattern(
        isHorizontal = isNarrowCompact,
        use24HourFormat = use24HourFormat,
    )
    val timeFormatter = remember(timePattern, activeLocale) {
        DateTimeFormatter.ofPattern(timePattern, activeLocale)
            .withDecimalStyle(DecimalStyle.of(activeLocale))
    }
    val lastIndex = schedule.prayers.lastIndex
    val visualStates = remember(schedule.prayers) { resolveWidgetPrayerStates(schedule.prayers) }

    if (availableHeight < 150.dp) {
        WidgetRoundedScrollingLazyColumn(modifier = modifier) {
            itemsIndexed(
                items = schedule.prayers,
                itemId = { _, item -> item.type.ordinal.toLong() },
            ) { index, prayer ->
                val visualState = visualStates[index]
                val shapeResId = resolveVerticalRowShape(
                    index = index,
                    lastIndex = lastIndex,
                    visualState = visualState,
                )
                PrayerGlanceRowVertical(
                    context = context,
                    timeFormatter = timeFormatter,
                    scheduleDate = schedule.date,
                    prayer = prayer,
                    visualState = visualState,
                    shapeResId = shapeResId,
                    fontSize = rowMetrics.fontSize,
                    rowVerticalPadding = rowMetrics.rowVerticalPadding.coerceAtLeast(4.dp),
                    rowHorizontalPadding = rowMetrics.rowHorizontalPadding,
                    itemSpacing = rowMetrics.itemSpacing,
                    fillHeight = false,
                    modifier = GlanceModifier.fillMaxWidth(),
                )
            }
        }
    } else {
        Column(
            modifier = modifier.fillMaxSize(),
        ) {
            schedule.prayers.forEachIndexed { index, prayer ->
                val visualState = visualStates[index]
                val shapeResId = resolveVerticalRowShape(
                    index = index,
                    lastIndex = lastIndex,
                    visualState = visualState,
                )
                PrayerGlanceRowVertical(
                    context = context,
                    timeFormatter = timeFormatter,
                    scheduleDate = schedule.date,
                    prayer = prayer,
                    visualState = visualState,
                    shapeResId = shapeResId,
                    fontSize = rowMetrics.fontSize,
                    rowVerticalPadding = rowMetrics.rowVerticalPadding,
                    rowHorizontalPadding = rowMetrics.rowHorizontalPadding,
                    itemSpacing = rowMetrics.itemSpacing,
                    fillHeight = true,
                    modifier = GlanceModifier.defaultWeight().fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun WidgetRoundedScrollingLazyColumn(
    modifier: GlanceModifier = GlanceModifier,
    content: androidx.glance.appwidget.lazy.LazyListScope.() -> Unit,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .cornerRadius(16.dp),
    ) {
        LazyColumn(
            modifier = GlanceModifier.fillMaxSize(),
            content = content,
        )
    }
}

@Composable
private fun PrayerTimesWidgetTheme(
    context: Context,
    mode: WidgetThemeMode,
    content: @Composable () -> Unit,
) {
    if (mode == WidgetThemeMode.SYSTEM) {
        GlanceTheme(content = content)
    } else {
        GlanceTheme(
            colors = WidgetThemeState.resolveColorProviders(
                context = context,
                mode = mode,
            ),
            content = content,
        )
    }
}

private fun resolveVerticalRowShape(
    index: Int,
    lastIndex: Int,
    visualState: WidgetPrayerVisualState,
): Int {
    return when {
        visualState == WidgetPrayerVisualState.NEXT -> R.drawable.widget_shape_pill
        index == 0 -> R.drawable.widget_shape_vertical_top
        index == lastIndex -> R.drawable.widget_shape_vertical_bottom
        else -> R.drawable.widget_shape_middle
    }
}

private data class VerticalRowMetrics(
    val fontSize: TextUnit,
    val rowVerticalPadding: Dp,
    val rowHorizontalPadding: Dp,
    val itemSpacing: Dp,
)

@Composable
private fun PrayerGlanceRowVertical(
    context: Context,
    timeFormatter: DateTimeFormatter,
    scheduleDate: LocalDate,
    prayer: PrayerItem,
    visualState: WidgetPrayerVisualState,
    shapeResId: Int,
    fontSize: TextUnit,
    rowVerticalPadding: Dp,
    rowHorizontalPadding: Dp,
    itemSpacing: Dp,
    fillHeight: Boolean = true,
    modifier: GlanceModifier = GlanceModifier,
) {
    val prayerName = context.getString(resolveWidgetPrayerNameResId(prayer.type, scheduleDate))
    val prayerTime = isolateLtr(prayer.localTime.format(timeFormatter))
    val tokens = resolveRowStyleTokens(visualState)
    val rowModifier = if (fillHeight) {
        GlanceModifier.fillMaxSize()
    } else {
        GlanceModifier.fillMaxWidth().wrapContentHeight()
    }

    Box(
        modifier = modifier.padding(vertical = itemSpacing),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = rowModifier
                .background(
                    imageProvider = ImageProvider(shapeResId),
                    colorFilter = ColorFilter.tint(tokens.containerColor),
                )
                .padding(horizontal = rowHorizontalPadding, vertical = rowVerticalPadding),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = prayerName,
                style = TextStyle(
                    color = tokens.textColor,
                    fontWeight = tokens.fontWeight,
                    fontSize = fontSize,
                ),
                maxLines = 1,
            )
            Spacer(modifier = GlanceModifier.defaultWeight())
            Text(
                text = prayerTime,
                style = TextStyle(
                    color = tokens.textColor,
                    fontWeight = tokens.fontWeight,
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

private fun previewSampleSchedule(): DailyPrayerSchedule {
    val date = LocalDate.of(2026, 12, 4)
    val baseInstant = Instant.parse("2026-12-04T09:00:00Z")
    val prayers = listOf(
        PrayerItem(PrayerType.FAJR, baseInstant, LocalTime.of(5, 6)),
        PrayerItem(PrayerType.SUNRISE, baseInstant, LocalTime.of(6, 26)),
        PrayerItem(PrayerType.DHUHR, baseInstant, LocalTime.of(12, 11), isNext = true),
        PrayerItem(PrayerType.ASR, baseInstant, LocalTime.of(15, 29)),
        PrayerItem(PrayerType.MAGHRIB, baseInstant, LocalTime.of(17, 51)),
        PrayerItem(PrayerType.ISHA, baseInstant, LocalTime.of(19, 10)),
    )
    return DailyPrayerSchedule(
        date = date,
        hijrahDate = null,
        locationData = LocationData.MAKKAH_DEFAULT,
        prayers = prayers,
        currentPrayer = prayers[1],
        nextPrayer = prayers[2],
        timeRemainingToNext = null,
    )
}

@Suppress("unused")
@OptIn(ExperimentalGlancePreviewApi::class)
@Preview(widthDp = 110, heightDp = 110)
@Preview(widthDp = 140, heightDp = 180)
@Preview(widthDp = 180, heightDp = 175)
@Composable
private fun PrayerTimesWidgetCompactVerticalPreview() {
    val context = LocalContext.current
    val schedule = remember { previewSampleSchedule() }
    GlanceTheme {
        PrayerTimesWidgetScaffoldContent(
            localizedContext = context,
            activeLocale = activeLocaleForPreview(),
            use24HourFormat = false,
            schedule = schedule,
        )
    }
}

@Suppress("unused")
@SmallWidgetPreview
@Composable
private fun PrayerTimesWidgetCanonicalSmallPreview() {
    val context = LocalContext.current
    val schedule = remember { previewSampleSchedule() }
    GlanceTheme {
        PrayerTimesWidgetScaffoldContent(
            localizedContext = context,
            activeLocale = activeLocaleForPreview(),
            use24HourFormat = false,
            schedule = schedule,
        )
    }
}

@Suppress("unused")
@OptIn(ExperimentalGlancePreviewApi::class)
@Preview(widthDp = 210, heightDp = 260)
@Composable
private fun PrayerTimesWidgetStandardVerticalPreview() {
    val context = LocalContext.current
    val schedule = remember { previewSampleSchedule() }
    GlanceTheme {
        PrayerTimesWidgetScaffoldContent(
            localizedContext = context,
            activeLocale = activeLocaleForPreview(),
            use24HourFormat = false,
            schedule = schedule,
        )
    }
}

@Suppress("unused")
@MediumWidgetPreview
@LargeWidgetPreview
@Composable
private fun PrayerTimesWidgetCanonicalWidePreview() {
    val context = LocalContext.current
    val schedule = remember { previewSampleSchedule() }
    GlanceTheme {
        PrayerTimesWidgetScaffoldContent(
            localizedContext = context,
            activeLocale = activeLocaleForPreview(),
            use24HourFormat = false,
            schedule = schedule,
        )
    }
}

@Suppress("unused")
@OptIn(ExperimentalGlancePreviewApi::class)
@Preview(widthDp = 320, heightDp = 165)
@Composable
private fun PrayerTimesWidgetWideHeroSplitCompactPreview() {
    val context = LocalContext.current
    val schedule = remember { previewSampleSchedule() }
    GlanceTheme {
        PrayerTimesWidgetScaffoldContent(
            localizedContext = context,
            activeLocale = activeLocaleForPreview(),
            use24HourFormat = false,
            schedule = schedule,
        )
    }
}

@Suppress("unused")
@OptIn(ExperimentalGlancePreviewApi::class)
@Preview(widthDp = 360, heightDp = 240)
@Composable
private fun PrayerTimesWidgetWideHeroSplitExpandedPreview() {
    val context = LocalContext.current
    val schedule = remember { previewSampleSchedule() }
    GlanceTheme {
        PrayerTimesWidgetScaffoldContent(
            localizedContext = context,
            activeLocale = activeLocaleForPreview(),
            use24HourFormat = false,
            schedule = schedule,
        )
    }
}

@Suppress("unused")
@OptIn(ExperimentalGlancePreviewApi::class)
@Preview(widthDp = 320, heightDp = 92)
@Composable
private fun PrayerTimesWidgetHorizontalPreview() {
    val context = LocalContext.current
    val schedule = remember { previewSampleSchedule() }
    GlanceTheme {
        PrayerTimesWidgetScaffoldContent(
            localizedContext = context,
            activeLocale = activeLocaleForPreview(),
            use24HourFormat = false,
            schedule = schedule,
        )
    }
}

@Suppress("unused")
@OptIn(ExperimentalGlancePreviewApi::class)
@Preview(widthDp = 240, heightDp = 64)
@Composable
private fun PrayerTimesWidgetHorizontalCompactPreview() {
    val context = LocalContext.current
    val schedule = remember { previewSampleSchedule() }
    GlanceTheme {
        PrayerTimesWidgetScaffoldContent(
            localizedContext = context,
            activeLocale = activeLocaleForPreview(),
            use24HourFormat = false,
            schedule = schedule,
        )
    }
}

@Suppress("unused")
@OptIn(ExperimentalGlancePreviewApi::class)
@Preview(widthDp = 90, heightDp = 90)
@Composable
private fun PrayerTimesWidgetTooSmallPreview() {
    val context = LocalContext.current
    val schedule = remember { previewSampleSchedule() }
    GlanceTheme {
        PrayerTimesWidgetScaffoldContent(
            localizedContext = context,
            activeLocale = activeLocaleForPreview(),
            use24HourFormat = false,
            schedule = schedule,
        )
    }
}

@Suppress("unused")
@OptIn(ExperimentalGlancePreviewApi::class)
@Preview(widthDp = 210, heightDp = 240)
@Composable
private fun PrayerTimesWidgetLoadingPreview() {
    val context = LocalContext.current
    GlanceTheme {
        PrayerTimesWidgetScaffoldContent(
            localizedContext = context,
            activeLocale = activeLocaleForPreview(),
            use24HourFormat = false,
            schedule = null,
        )
    }
}

@Suppress("unused")
@OptIn(ExperimentalGlancePreviewApi::class)
@Preview(widthDp = 210, heightDp = 260)
@Composable
private fun PrayerTimesWidgetArabicPreview() {
    val context = LocalContext.current
    val arabicLocale = remember { Locale.forLanguageTag("ar") }
    val localizedContext = remember(arabicLocale) { getLocalizedContext(context, arabicLocale) }
    val schedule = remember { previewSampleSchedule() }
    GlanceTheme {
        PrayerTimesWidgetScaffoldContent(
            localizedContext = localizedContext,
            activeLocale = arabicLocale,
            use24HourFormat = false,
            schedule = schedule,
        )
    }
}

private fun activeLocaleForPreview(): Locale = Locale.ENGLISH

package com.kbseyam.prayertimes.feature.widgetconfig.presentation

import android.content.res.Configuration
import android.text.format.DateFormat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Grid
import androidx.compose.foundation.layout.GridTrackSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.LocationCity
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumFlexibleTopAppBar
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.material3.adaptive.layout.calculatePaneScaffoldDirective
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import androidx.window.core.layout.WindowSizeClass
import com.kbseyam.prayertimes.R
import com.kbseyam.prayertimes.core.model.DailyPrayerSchedule
import com.kbseyam.prayertimes.core.ui.components.AdaptivePlainTooltip
import com.kbseyam.prayertimes.core.ui.components.ExpressiveLoadingIndicator
import com.kbseyam.prayertimes.core.ui.components.ExpressiveSegmentedListGap
import com.kbseyam.prayertimes.core.ui.components.ExpressiveSegmentedListItem
import com.kbseyam.prayertimes.core.ui.components.StatusBarProtection
import com.kbseyam.prayertimes.core.ui.components.expressiveSegmentedColors
import com.kbseyam.prayertimes.core.ui.components.plus
import com.kbseyam.prayertimes.core.ui.components.rememberCookie9SidedBadgeShape
import com.kbseyam.prayertimes.core.ui.components.rememberExpressiveSegmentedShapes
import com.kbseyam.prayertimes.core.ui.components.rememberIsDesktopEnvironment
import com.kbseyam.prayertimes.core.ui.model.getLocalizedCityName
import com.kbseyam.prayertimes.core.ui.prayer.formatHijriDate
import com.kbseyam.prayertimes.core.ui.prayer.isolateLtr
import com.kbseyam.prayertimes.core.ui.theme.PrayerTimesTheme
import com.kbseyam.prayertimes.core.ui.theme.rememberPrayerTimesColorScheme
import com.kbseyam.prayertimes.core.ui.theme.withTabularFigures
import com.kbseyam.prayertimes.widget.WidgetHeaderMode
import com.kbseyam.prayertimes.widget.WidgetLayoutTier
import com.kbseyam.prayertimes.widget.WidgetNextPrayerTarget
import com.kbseyam.prayertimes.widget.WidgetPrayerVisualState
import com.kbseyam.prayertimes.widget.WidgetThemeMode
import com.kbseyam.prayertimes.widget.WidgetThemeState
import com.kbseyam.prayertimes.widget.getActiveWidgetLocale
import com.kbseyam.prayertimes.widget.resolveNextPrayerBannerTextResId
import com.kbseyam.prayertimes.widget.resolveWidgetHeaderMode
import com.kbseyam.prayertimes.widget.resolveWidgetLayoutTier
import com.kbseyam.prayertimes.widget.resolveWidgetNextPrayerTarget
import com.kbseyam.prayertimes.widget.resolveWidgetPrayerNameResId
import com.kbseyam.prayertimes.widget.resolveWidgetPrayerStates
import com.kbseyam.prayertimes.widget.resolveWidgetTimePattern
import com.kbseyam.prayertimes.widget.shouldShowHorizontalHeader
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.flow.collectLatest
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.DecimalStyle

@Immutable
data class WidgetCityOption(
    val id: Int,
    val name: String,
    val countryName: String,
)

@OptIn(ExperimentalMaterial3AdaptiveApi::class)
@Composable
fun WidgetConfigScreen(
    selectedMode: WidgetThemeMode,
    onSelectMode: (WidgetThemeMode) -> Unit,
    onSave: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
    showCityName: Boolean = false,
    onToggleShowCityName: (Boolean) -> Unit = {},
    showRefreshButton: Boolean = false,
    onToggleShowRefreshButton: (Boolean) -> Unit = {},
    primaryLocationName: String = "",
    savedCities: ImmutableList<WidgetCityOption> = persistentListOf(),
    selectedCityId: Int? = null,
    onSelectCity: (Int?) -> Unit = {},
    widgetSizes: List<DpSize> = emptyList(),
    schedule: DailyPrayerSchedule? = null,
    isSaving: Boolean = false,
    savingBackProgress: () -> Float = { 0f },
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
) {
    val windowAdaptiveInfo = currentWindowAdaptiveInfoV2()
    val directive = remember(windowAdaptiveInfo) {
        calculatePaneScaffoldDirective(windowAdaptiveInfo)
    }
    val isMediumOrLarger = windowAdaptiveInfo.windowSizeClass.isWidthAtLeastBreakpoint(
        WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND,
    )
    val isDesktop = rememberIsDesktopEnvironment()
    val horizontalPadding = if (isMediumOrLarger) 24.dp else 16.dp
    val twoPaneSpacing = directive.horizontalPartitionSpacerSize.coerceAtLeast(16.dp)
    val haptic = LocalHapticFeedback.current

    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())
    val previewScrollState = rememberScrollState()
    val optionsScrollState = rememberScrollState()
    val compactScrollState = rememberScrollState()
    val screenFocusRequester = remember { FocusRequester() }

    SideEffect(Unit) {
        screenFocusRequester.requestFocus()
    }

    val backScaleAnimatable = remember { Animatable(1f) }
    val backSettleSpec = MaterialTheme.motionScheme.fastSpatialSpec<Float>()
    val currentSavingBackProgress by rememberUpdatedState(savingBackProgress)
    LaunchedEffect(isSaving) {
        snapshotFlow {
            if (isSaving) currentSavingBackProgress().coerceIn(0f, 1f) else 0f
        }.collectLatest { progress ->
            val targetScale = 1f - (progress * 0.03f)
            if (progress > 0f) {
                backScaleAnimatable.snapTo(targetScale)
            } else if (backScaleAnimatable.value != 1f) {
                backScaleAnimatable.animateTo(
                    targetValue = 1f,
                    animationSpec = backSettleSpec,
                )
            }
        }
    }

    val previewWidgetSize = remember(widgetSizes) {
        resolvePreviewWidgetSize(sizes = widgetSizes)
    }
    val selectedCityName = remember(savedCities, selectedCityId, primaryLocationName) {
        savedCities.firstOrNull { it.id == selectedCityId }?.name
            ?: primaryLocationName
    }
    val fallbackCityName = selectedCityName.ifBlank {
        stringResource(R.string.default_city_makkah)
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .focusRequester(screenFocusRequester)
            .focusable()
            .onPreviewKeyEvent { event ->
                val isUnmodifiedKeyDown = !isSaving &&
                    (event.type == KeyEventType.KeyDown) &&
                    (event.nativeKeyEvent.repeatCount == 0)
                when {
                    isUnmodifiedKeyDown && event.isCtrlPressed && (event.key == Key.S) -> {
                        onSave()
                        true
                    }
                    isUnmodifiedKeyDown && (event.key == Key.Escape) -> {
                        onCancel()
                        true
                    }
                    else -> false
                }
            }
            .then(
                if (isSaving) {
                    Modifier.pointerHoverIcon(
                        PointerIcon(android.view.PointerIcon.TYPE_WAIT),
                        overrideDescendants = true,
                    )
                } else {
                    Modifier
                },
            )
            .nestedScroll(scrollBehavior.nestedScrollConnection)
            .graphicsLayer {
                val scale = backScaleAnimatable.value
                scaleX = scale
                scaleY = scale
            },
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            MediumFlexibleTopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.widget_config_title),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = {
                    val cancelLabel = stringResource(R.string.widget_config_cancel)
                    val cancelTooltip = stringResource(
                        if (isDesktop) {
                            R.string.widget_config_cancel_tooltip
                        } else {
                            R.string.widget_config_cancel
                        },
                    )
                    AdaptivePlainTooltip(tooltipText = cancelTooltip) {
                        FilledTonalIconButton(
                            onClick = onCancel,
                            enabled = !isSaving,
                            shapes = IconButtonDefaults.shapes(),
                            modifier = Modifier.pointerHoverIcon(
                                if (isSaving) {
                                    PointerIcon(android.view.PointerIcon.TYPE_WAIT)
                                } else {
                                    PointerIcon.Hand
                                },
                            ),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = cancelLabel,
                            )
                        }
                    }
                },
                scrollBehavior = scrollBehavior,
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                    navigationIconContentColor = MaterialTheme.colorScheme.onSurface,
                ),
            )
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(
                            WindowInsets.safeDrawing.only(
                                WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal,
                            ),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(
                        modifier = Modifier
                            .widthIn(max = 652.dp + (horizontalPadding * 2))
                            .fillMaxWidth()
                            .padding(horizontal = horizontalPadding, vertical = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        val cancelButton: @Composable () -> Unit = {
                            OutlinedButton(
                                onClick = onCancel,
                                enabled = !isSaving,
                                shapes = ButtonDefaults.shapes(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .pointerHoverIcon(if (isSaving) PointerIcon.Default else PointerIcon.Hand),
                            ) {
                                Text(
                                    text = stringResource(R.string.widget_config_cancel),
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        Box(
                            modifier = Modifier.weight(1f),
                            propagateMinConstraints = true,
                        ) {
                            if (isDesktop && !isSaving) {
                                AdaptivePlainTooltip(
                                    tooltipText = stringResource(R.string.widget_config_cancel_tooltip),
                                    modifier = Modifier.fillMaxWidth(),
                                    content = cancelButton,
                                )
                            } else {
                                cancelButton()
                            }
                        }

                        val saveButton: @Composable () -> Unit = {
                            Button(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSave()
                                },
                                enabled = !isSaving,
                                shapes = ButtonDefaults.shapes(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .pointerHoverIcon(if (isSaving) PointerIcon.Default else PointerIcon.Hand),
                            ) {
                                if (isSaving) {
                                    ExpressiveLoadingIndicator(
                                        modifier = Modifier.size(20.dp),
                                        color = LocalContentColor.current,
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                }
                                Text(
                                    text = stringResource(R.string.widget_config_save),
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        Box(
                            modifier = Modifier.weight(1f),
                            propagateMinConstraints = true,
                        ) {
                            if (isDesktop && !isSaving) {
                                AdaptivePlainTooltip(
                                    tooltipText = stringResource(R.string.widget_config_save_tooltip),
                                    modifier = Modifier.fillMaxWidth(),
                                    content = saveButton,
                                )
                            } else {
                                saveButton()
                            }
                        }
                    }
                }
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter,
        ) {
            if (isMediumOrLarger) {
                val layoutDirection = LocalLayoutDirection.current
                Row(
                    modifier = Modifier
                        .widthIn(max = 960.dp)
                        .fillMaxSize()
                        .consumeWindowInsets(innerPadding)
                        .padding(
                            start = innerPadding.calculateStartPadding(layoutDirection) + horizontalPadding,
                            end = innerPadding.calculateEndPadding(layoutDirection) + horizontalPadding,
                        ),
                    horizontalArrangement = Arrangement.spacedBy(twoPaneSpacing),
                    verticalAlignment = Alignment.Top,
                ) {
                    WidgetLivePreviewSection(
                        selectedMode = selectedMode,
                        widgetSize = previewWidgetSize,
                        schedule = schedule,
                        fallbackCityName = fallbackCityName,
                        showCityName = showCityName,
                        showRefreshButton = showRefreshButton,
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(previewScrollState)
                            .padding(
                                top = innerPadding.calculateTopPadding() + 16.dp,
                                bottom = innerPadding.calculateBottomPadding() + 16.dp,
                            ),
                    )

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(optionsScrollState)
                            .padding(
                                top = innerPadding.calculateTopPadding() + 16.dp,
                                bottom = innerPadding.calculateBottomPadding() + 16.dp,
                            ),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        WidgetThemeSelectorCard(
                            selectedMode = selectedMode,
                            onSelectMode = onSelectMode,
                            modifier = Modifier.fillMaxWidth(),
                        )

                        WidgetDisplayOptionsCard(
                            showCityName = showCityName,
                            onToggleShowCityName = onToggleShowCityName,
                            showRefreshButton = showRefreshButton,
                            onToggleShowRefreshButton = onToggleShowRefreshButton,
                            modifier = Modifier.fillMaxWidth(),
                        )

                        WidgetCitySelectorCard(
                            primaryLocationName = primaryLocationName,
                            savedCities = savedCities,
                            selectedCityId = selectedCityId,
                            onSelectCity = onSelectCity,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .consumeWindowInsets(innerPadding)
                        .verticalScroll(compactScrollState),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    Column(
                        modifier = Modifier
                            .widthIn(max = 840.dp)
                            .fillMaxWidth()
                            .padding(
                                innerPadding + PaddingValues(
                                    horizontal = horizontalPadding,
                                    vertical = 16.dp,
                                ),
                            ),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        WidgetLivePreviewSection(
                            selectedMode = selectedMode,
                            widgetSize = previewWidgetSize,
                            schedule = schedule,
                            fallbackCityName = fallbackCityName,
                            showCityName = showCityName,
                            showRefreshButton = showRefreshButton,
                            modifier = Modifier.fillMaxWidth(),
                        )

                        WidgetThemeSelectorCard(
                            selectedMode = selectedMode,
                            onSelectMode = onSelectMode,
                            modifier = Modifier.fillMaxWidth(),
                        )

                        WidgetDisplayOptionsCard(
                            showCityName = showCityName,
                            onToggleShowCityName = onToggleShowCityName,
                            showRefreshButton = showRefreshButton,
                            onToggleShowRefreshButton = onToggleShowRefreshButton,
                            modifier = Modifier.fillMaxWidth(),
                        )

                        WidgetCitySelectorCard(
                            primaryLocationName = primaryLocationName,
                            savedCities = savedCities,
                            selectedCityId = selectedCityId,
                            onSelectCity = onSelectCity,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }

            StatusBarProtection(
                modifier = Modifier.align(Alignment.TopCenter),
            )
        }
    }
}

internal fun resolvePreviewWidgetSize(
    sizes: List<DpSize>,
): DpSize {
    val validSizes = sizes.filter { (it.width > 0.dp) && (it.height > 0.dp) }
    if (validSizes.isEmpty()) {
        return DpSize(220.dp, 220.dp)
    }
    return validSizes.minWith(
        compareBy<DpSize> { it.width.value }.thenBy { -it.height.value },
    )
}

internal fun calculatePreviewScale(
    widgetSize: DpSize,
    maxAvailableWidth: Dp,
): Float {
    if ((widgetSize.width <= 0.dp) || (widgetSize.height <= 0.dp) || (maxAvailableWidth <= 0.dp)) {
        return 0f
    }
    return minOf(1f, maxAvailableWidth.value / widgetSize.width.value)
}

@Suppress("unused")
internal fun calculateFittedPreviewSize(
    widgetSize: DpSize,
    maxAvailableWidth: Dp,
): DpSize {
    val scale = calculatePreviewScale(
        widgetSize = widgetSize,
        maxAvailableWidth = maxAvailableWidth,
    )
    if (scale <= 0f) {
        return DpSize.Zero
    }
    return DpSize(
        width = (widgetSize.width.value * scale).dp,
        height = (widgetSize.height.value * scale).dp,
    )
}

private data class PreviewPrayerItem(
    val nameResId: Int,
    val time: LocalTime,
    val visualState: WidgetPrayerVisualState,
)

private val samplePreviewPrayers = listOf(
    PreviewPrayerItem(R.string.prayer_fajr, LocalTime.of(4, 42), WidgetPrayerVisualState.PASSED),
    PreviewPrayerItem(R.string.prayer_sunrise, LocalTime.of(6, 5), WidgetPrayerVisualState.PASSED),
    PreviewPrayerItem(R.string.prayer_dhuhr, LocalTime.of(12, 15), WidgetPrayerVisualState.NEXT),
    PreviewPrayerItem(R.string.prayer_asr, LocalTime.of(15, 38), WidgetPrayerVisualState.UPCOMING),
    PreviewPrayerItem(R.string.prayer_maghrib, LocalTime.of(18, 24), WidgetPrayerVisualState.UPCOMING),
    PreviewPrayerItem(R.string.prayer_isha, LocalTime.of(19, 48), WidgetPrayerVisualState.UPCOMING),
)

@Composable
private fun WidgetLivePreviewSection(
    selectedMode: WidgetThemeMode,
    widgetSize: DpSize,
    schedule: DailyPrayerSchedule?,
    fallbackCityName: String,
    showCityName: Boolean,
    showRefreshButton: Boolean,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val activeLocale = remember(configuration) { getActiveWidgetLocale(context) }
    val use24HourFormat = remember(context, configuration) { DateFormat.is24HourFormat(context) }
    val colorProviders = remember(selectedMode, configuration) {
        WidgetThemeState.resolveColorProviders(
            context = context,
            mode = selectedMode,
        )
    }
    val previewPrayers = remember(schedule) {
        val items = schedule?.prayers?.takeIf { it.isNotEmpty() }
        if (items != null) {
            val states = resolveWidgetPrayerStates(items)
            items.mapIndexed { index, item ->
                PreviewPrayerItem(
                    nameResId = resolveWidgetPrayerNameResId(item.type, schedule.date),
                    time = item.localTime,
                    visualState = states[index],
                )
            }
        } else {
            samplePreviewPrayers
        }
    }
    val nextTarget = remember(schedule) {
        schedule?.let(::resolveWidgetNextPrayerTarget)
            ?: WidgetNextPrayerTarget(
                nameResId = R.string.prayer_dhuhr,
                localTime = LocalTime.of(12, 15),
                isTomorrow = false,
            )
    }
    val previewCityName = schedule?.locationData?.getLocalizedCityName(context) ?: fallbackCityName
    val previewHijriDate = formatHijriDate(context, schedule?.hijrahDate)

    val colorAnimationSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Color>()
    val widgetBackgroundState = animateColorAsState(
        targetValue = colorProviders.widgetBackground.getColor(context),
        animationSpec = colorAnimationSpec,
        label = "WidgetPreviewBackground",
    )
    val titleIconColorState = animateColorAsState(
        targetValue = colorProviders.primary.getColor(context),
        animationSpec = colorAnimationSpec,
        label = "WidgetPreviewTitleIcon",
    )
    val onSurfaceColorState = animateColorAsState(
        targetValue = colorProviders.onSurface.getColor(context),
        animationSpec = colorAnimationSpec,
        label = "WidgetPreviewOnSurface",
    )
    val passedContainerColorState = animateColorAsState(
        targetValue = colorProviders.surfaceVariant.getColor(context),
        animationSpec = colorAnimationSpec,
        label = "WidgetPreviewPassedContainer",
    )
    val passedContentColorState = animateColorAsState(
        targetValue = colorProviders.onSurfaceVariant.getColor(context),
        animationSpec = colorAnimationSpec,
        label = "WidgetPreviewPassedContent",
    )
    val upcomingContainerColorState = animateColorAsState(
        targetValue = colorProviders.secondaryContainer.getColor(context),
        animationSpec = colorAnimationSpec,
        label = "WidgetPreviewUpcomingContainer",
    )
    val upcomingContentColorState = animateColorAsState(
        targetValue = colorProviders.onSecondaryContainer.getColor(context),
        animationSpec = colorAnimationSpec,
        label = "WidgetPreviewUpcomingContent",
    )
    val nextContainerColorState = animateColorAsState(
        targetValue = colorProviders.primaryContainer.getColor(context),
        animationSpec = colorAnimationSpec,
        label = "WidgetPreviewNextContainer",
    )
    val nextContentColorState = animateColorAsState(
        targetValue = colorProviders.onPrimaryContainer.getColor(context),
        animationSpec = colorAnimationSpec,
        label = "WidgetPreviewNextContent",
    )

    val tier = resolveWidgetLayoutTier(widgetSize)
    val headerMode = resolveWidgetHeaderMode(
        tier = tier,
        height = widgetSize.height,
        hasSchedule = true,
        showCityName = showCityName,
        showRefreshButton = showRefreshButton,
    )
    val hasTitleBar = headerMode == WidgetHeaderMode.TITLE_BAR
    val hasCompactRefreshBar = headerMode == WidgetHeaderMode.COMPACT_REFRESH_ONLY

    val horizontalTimeFormatter = remember(activeLocale, use24HourFormat) {
        DateTimeFormatter.ofPattern(
            resolveWidgetTimePattern(isHorizontal = true, use24HourFormat = use24HourFormat),
            activeLocale,
        ).withDecimalStyle(DecimalStyle.of(activeLocale))
    }
    val verticalTimeFormatter = remember(activeLocale, use24HourFormat) {
        DateTimeFormatter.ofPattern(
            resolveWidgetTimePattern(isHorizontal = false, use24HourFormat = use24HourFormat),
            activeLocale,
        ).withDecimalStyle(DecimalStyle.of(activeLocale))
    }

    Card(
        modifier = modifier,
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(R.string.widget_config_preview_label),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(12.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.large)
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                    .padding(16.dp),
                contentAlignment = Alignment.Center,
            ) {
                val selectedModeName = stringResource(selectedMode.displayNameResId)
                val previewA11yDescription = stringResource(
                    R.string.widget_config_preview_a11y,
                    selectedModeName,
                )
                val previewShape = MaterialTheme.shapes.extraLarge

                Box(
                    modifier = Modifier
                        .layout { measurable, constraints ->
                            val maxAvailableWidth = if (constraints.hasBoundedWidth) {
                                constraints.maxWidth.toDp()
                            } else {
                                widgetSize.width
                            }
                            val previewScale = calculatePreviewScale(
                                widgetSize = widgetSize,
                                maxAvailableWidth = maxAvailableWidth,
                            )
                            val unscaledWidthPx = widgetSize.width.roundToPx().coerceAtLeast(0)
                            val unscaledHeightPx = widgetSize.height.roundToPx().coerceAtLeast(0)
                            val placeable = measurable.measure(
                                Constraints.fixed(unscaledWidthPx, unscaledHeightPx),
                            )
                            val scaledWidthPx = (unscaledWidthPx * previewScale).roundToInt().coerceAtLeast(0)
                            val scaledHeightPx = (unscaledHeightPx * previewScale).roundToInt().coerceAtLeast(0)
                            layout(scaledWidthPx, scaledHeightPx) {
                                if (previewScale > 0f) {
                                    val xOffset = ((scaledWidthPx - unscaledWidthPx) / 2f).roundToInt()
                                    val yOffset = ((scaledHeightPx - unscaledHeightPx) / 2f).roundToInt()
                                    placeable.placeWithLayer(x = xOffset, y = yOffset) {
                                        scaleX = previewScale
                                        scaleY = previewScale
                                    }
                                }
                            }
                        }
                        .clip(previewShape)
                        .drawBehind {
                            drawRect(widgetBackgroundState.value)
                        }
                        .clearAndSetSemantics {
                            contentDescription = previewA11yDescription
                        },
                ) {
                    when (tier) {
                        WidgetLayoutTier.TOO_SMALL -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(8.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                BasicText(
                                    text = stringResource(R.string.widget_size_too_small),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        textAlign = TextAlign.Center,
                                    ),
                                    color = { passedContentColorState.value },
                                )
                            }
                        }
                        WidgetLayoutTier.HORIZONTAL_STRIP -> {
                            val showHeader = shouldShowHorizontalHeader(
                                totalHeight = widgetSize.height,
                                showCityName = showCityName,
                                showRefreshButton = showRefreshButton,
                            )
                            val showNextInHeader = showHeader && (widgetSize.width >= 300.dp)
                            val cardSpacing = if (widgetSize.width < 270.dp) 2.dp else 4.dp
                            val horizontalPadding = when {
                                widgetSize.width < 270.dp -> 6.dp
                                widgetSize.width >= 360.dp -> 10.dp
                                else -> 8.dp
                            }
                            val verticalPadding = if (widgetSize.height < 74.dp) 6.dp else 8.dp

                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(
                                        horizontal = horizontalPadding,
                                        vertical = verticalPadding,
                                    ),
                            ) {
                                if (showHeader) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 4.dp, end = 2.dp, bottom = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        if (showCityName) {
                                            Icon(
                                                painter = rememberVectorPainter(Icons.Rounded.LocationOn),
                                                tint = { titleIconColorState.value },
                                                contentDescription = null,
                                                modifier = Modifier.size(12.dp),
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            BasicText(
                                                text = previewCityName,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = { onSurfaceColorState.value },
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f),
                                            )
                                        } else {
                                            Spacer(modifier = Modifier.weight(1f))
                                        }
                                        if (showNextInHeader) {
                                            if (showCityName) {
                                                Spacer(modifier = Modifier.width(4.dp))
                                            }
                                            val nextName = stringResource(nextTarget.nameResId)
                                            val nextTime = isolateLtr(nextTarget.localTime.format(verticalTimeFormatter))
                                            val badgeResId = resolveNextPrayerBannerTextResId(nextTarget.isTomorrow)
                                            Box(
                                                modifier = Modifier
                                                    .clip(MaterialTheme.shapes.full)
                                                    .drawBehind {
                                                        drawRect(nextContainerColorState.value)
                                                    },
                                            ) {
                                                BasicText(
                                                    text = stringResource(badgeResId, nextName, nextTime),
                                                    style = MaterialTheme.typography.labelSmall.withTabularFigures(),
                                                    color = { nextContentColorState.value },
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.padding(
                                                        horizontal = 8.dp,
                                                        vertical = 2.dp,
                                                    ),
                                                )
                                            }
                                        }
                                        if (showRefreshButton) {
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Icon(
                                                painter = rememberVectorPainter(Icons.Rounded.Refresh),
                                                tint = { passedContentColorState.value },
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp),
                                            )
                                        }
                                    }
                                }
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(cardSpacing),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    previewPrayers.forEachIndexed { index, prayer ->
                                        val position = when (index) {
                                            0 -> PreviewItemPosition.START
                                            previewPrayers.lastIndex -> PreviewItemPosition.END
                                            else -> PreviewItemPosition.MIDDLE
                                        }
                                        val containerColorState = when (prayer.visualState) {
                                            WidgetPrayerVisualState.NEXT -> nextContainerColorState
                                            WidgetPrayerVisualState.UPCOMING -> upcomingContainerColorState
                                            WidgetPrayerVisualState.PASSED -> passedContainerColorState
                                        }
                                        val contentColorState = when (prayer.visualState) {
                                            WidgetPrayerVisualState.NEXT -> nextContentColorState
                                            WidgetPrayerVisualState.UPCOMING -> upcomingContentColorState
                                            WidgetPrayerVisualState.PASSED -> passedContentColorState
                                        }
                                        val nameStyle = if (prayer.visualState == WidgetPrayerVisualState.PASSED) {
                                            MaterialTheme.typography.bodySmall
                                        } else {
                                            MaterialTheme.typography.labelMedium
                                        }
                                        PreviewHorizontalPrayerCard(
                                            name = stringResource(prayer.nameResId),
                                            time = prayer.time.format(horizontalTimeFormatter),
                                            position = position,
                                            isNext = prayer.visualState == WidgetPrayerVisualState.NEXT,
                                            containerColorState = containerColorState,
                                            contentColorState = contentColorState,
                                            nameStyle = nameStyle,
                                            verticalPadding = 4.dp,
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxHeight(),
                                        )
                                    }
                                }
                            }
                        }
                        WidgetLayoutTier.WIDE_HERO_SPLIT -> {
                            val verticalPadding = when {
                                hasTitleBar -> 12.dp
                                hasCompactRefreshBar -> 10.dp
                                widgetSize.height < 150.dp -> 6.dp
                                else -> 10.dp
                            }
                            val availableHeight = when {
                                hasTitleBar -> widgetSize.height - 56.dp - verticalPadding
                                hasCompactRefreshBar -> widgetSize.height - 36.dp - 6.dp - verticalPadding
                                else -> widgetSize.height - (verticalPadding * 2)
                            }
                            val isCompactHeight = availableHeight < 165.dp
                            val itemSpacing = if (isCompactHeight) 2.dp else 4.dp
                            val rowHorizontalPadding = if (isCompactHeight) 8.dp else 12.dp
                            val rowVerticalPadding = if (isCompactHeight) 2.dp else 4.dp
                            val heroWidth = (widgetSize.width * 0.41f).coerceIn(108.dp, 184.dp)

                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(
                                        start = 12.dp,
                                        end = 12.dp,
                                        top = when {
                                            hasTitleBar -> 8.dp
                                            hasCompactRefreshBar -> 6.dp
                                            else -> verticalPadding
                                        },
                                        bottom = verticalPadding,
                                    ),
                            ) {
                                when (headerMode) {
                                    WidgetHeaderMode.TITLE_BAR -> {
                                        PreviewWidgetTitleBar(
                                            cityName = previewCityName,
                                            showRefreshButton = showRefreshButton,
                                            titleIconColorState = titleIconColorState,
                                            onSurfaceColorState = onSurfaceColorState,
                                            refreshIconColorState = passedContentColorState,
                                        )
                                    }
                                    WidgetHeaderMode.COMPACT_REFRESH_ONLY -> {
                                        PreviewCompactRefreshRow(
                                            refreshIconColorState = passedContentColorState,
                                        )
                                    }
                                    WidgetHeaderMode.NONE -> Unit
                                }
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(heroWidth)
                                            .fillMaxHeight()
                                            .clip(MaterialTheme.shapes.large)
                                            .drawBehind {
                                                drawRect(nextContainerColorState.value)
                                            },
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(12.dp),
                                            verticalArrangement = Arrangement.Center,
                                            horizontalAlignment = Alignment.Start,
                                        ) {
                                            val labelResId = if (nextTarget.isTomorrow) {
                                                R.string.widget_next_prayer_tomorrow
                                            } else {
                                                R.string.next_prayer
                                            }
                                            BasicText(
                                                text = stringResource(labelResId),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = { nextContentColorState.value },
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            BasicText(
                                                text = stringResource(nextTarget.nameResId),
                                                style = if (availableHeight >= 180.dp) {
                                                    MaterialTheme.typography.titleLarge
                                                } else {
                                                    MaterialTheme.typography.titleMedium
                                                },
                                                color = { nextContentColorState.value },
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Spacer(modifier = Modifier.height(2.dp))
                                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                                BasicText(
                                                    text = nextTarget.localTime.format(verticalTimeFormatter),
                                                    style = (if (availableHeight >= 180.dp) {
                                                        MaterialTheme.typography.titleMedium
                                                    } else {
                                                        MaterialTheme.typography.labelLarge
                                                    }).withTabularFigures(),
                                                    color = { nextContentColorState.value },
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }

                                            val showCityInHero = showCityName && !hasTitleBar
                                            val showHijri = previewHijriDate.isNotBlank() && (availableHeight >= 165.dp)
                                            if (showCityInHero || showHijri) {
                                                Spacer(modifier = Modifier.weight(1f))
                                                if (showCityInHero) {
                                                    BasicText(
                                                        text = previewCityName,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = { nextContentColorState.value },
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                }
                                                if (showHijri) {
                                                    BasicText(
                                                        text = previewHijriDate,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = { nextContentColorState.value },
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight(),
                                        verticalArrangement = Arrangement.spacedBy(itemSpacing),
                                    ) {
                                        previewPrayers.forEachIndexed { index, prayer ->
                                            val position = when (index) {
                                                0 -> PreviewItemPosition.START
                                                previewPrayers.lastIndex -> PreviewItemPosition.END
                                                else -> PreviewItemPosition.MIDDLE
                                            }
                                            val containerColorState = when (prayer.visualState) {
                                                WidgetPrayerVisualState.NEXT -> nextContainerColorState
                                                WidgetPrayerVisualState.UPCOMING -> upcomingContainerColorState
                                                WidgetPrayerVisualState.PASSED -> passedContainerColorState
                                            }
                                            val contentColorState = when (prayer.visualState) {
                                                WidgetPrayerVisualState.NEXT -> nextContentColorState
                                                WidgetPrayerVisualState.UPCOMING -> upcomingContentColorState
                                                WidgetPrayerVisualState.PASSED -> passedContentColorState
                                            }
                                            val rowTextStyle = when {
                                                isCompactHeight && (prayer.visualState == WidgetPrayerVisualState.PASSED) -> {
                                                    MaterialTheme.typography.bodySmall
                                                }
                                                isCompactHeight -> MaterialTheme.typography.labelMedium
                                                prayer.visualState == WidgetPrayerVisualState.PASSED -> {
                                                    MaterialTheme.typography.bodyMedium
                                                }
                                                else -> MaterialTheme.typography.labelLarge
                                            }
                                            PreviewVerticalPrayerRow(
                                                name = stringResource(prayer.nameResId),
                                                time = prayer.time.format(verticalTimeFormatter),
                                                position = position,
                                                isNext = prayer.visualState == WidgetPrayerVisualState.NEXT,
                                                containerColorState = containerColorState,
                                                contentColorState = contentColorState,
                                                textStyle = rowTextStyle,
                                                horizontalPadding = rowHorizontalPadding,
                                                verticalPadding = rowVerticalPadding,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .fillMaxWidth(),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        WidgetLayoutTier.COMPACT_VERTICAL,
                        WidgetLayoutTier.STANDARD_VERTICAL,
                        -> {
                            val summaryTarget = nextTarget.takeIf {
                                (tier == WidgetLayoutTier.STANDARD_VERTICAL) && (widgetSize.height >= 245.dp)
                            }
                            val bannerHeight = if (summaryTarget != null) 28.dp else 0.dp
                            val outerVerticalPadding = when {
                                hasTitleBar -> 12.dp
                                hasCompactRefreshBar -> 10.dp
                                widgetSize.height < 150.dp -> 6.dp
                                else -> 10.dp
                            }
                            val availableVerticalHeight = (
                                when {
                                    hasTitleBar -> widgetSize.height - 56.dp - outerVerticalPadding
                                    hasCompactRefreshBar -> widgetSize.height - 36.dp - 6.dp - outerVerticalPadding
                                    else -> widgetSize.height - (outerVerticalPadding * 2)
                                }
                                ) - bannerHeight
                            val isNarrowCompact = (tier == WidgetLayoutTier.COMPACT_VERTICAL) && (widgetSize.width < 150.dp)
                            val isCompactHeight = availableVerticalHeight < 165.dp
                            val outerHorizontalPadding = when {
                                isNarrowCompact -> 6.dp
                                tier == WidgetLayoutTier.COMPACT_VERTICAL -> 8.dp
                                else -> 12.dp
                            }
                            val itemSpacing = if (isCompactHeight || isNarrowCompact) 2.dp else 4.dp
                            val rowHorizontalPadding = when {
                                isNarrowCompact -> 6.dp
                                isCompactHeight -> 8.dp
                                else -> 12.dp
                            }
                            val rowVerticalPadding = if (isCompactHeight || isNarrowCompact) 2.dp else 4.dp
                            val rowFormatter = if (isNarrowCompact) horizontalTimeFormatter else verticalTimeFormatter

                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(
                                        start = outerHorizontalPadding,
                                        end = outerHorizontalPadding,
                                        top = when {
                                            hasTitleBar -> 8.dp
                                            hasCompactRefreshBar -> 6.dp
                                            else -> outerVerticalPadding
                                        },
                                        bottom = outerVerticalPadding,
                                    ),
                            ) {
                                when (headerMode) {
                                    WidgetHeaderMode.TITLE_BAR -> {
                                        PreviewWidgetTitleBar(
                                            cityName = previewCityName,
                                            showRefreshButton = showRefreshButton,
                                            titleIconColorState = titleIconColorState,
                                            onSurfaceColorState = onSurfaceColorState,
                                            refreshIconColorState = passedContentColorState,
                                        )
                                    }
                                    WidgetHeaderMode.COMPACT_REFRESH_ONLY -> {
                                        PreviewCompactRefreshRow(
                                            refreshIconColorState = passedContentColorState,
                                        )
                                    }
                                    WidgetHeaderMode.NONE -> Unit
                                }
                                if (summaryTarget != null) {
                                    val nextName = stringResource(summaryTarget.nameResId)
                                    val nextTime = isolateLtr(summaryTarget.localTime.format(verticalTimeFormatter))
                                    val bannerResId = resolveNextPrayerBannerTextResId(summaryTarget.isTomorrow)
                                    BasicText(
                                        text = stringResource(
                                            bannerResId,
                                            nextName,
                                            nextTime,
                                        ),
                                        style = MaterialTheme.typography.labelMedium.withTabularFigures(),
                                        color = { titleIconColorState.value },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(start = 4.dp, end = 4.dp, bottom = 8.dp),
                                    )
                                }
                                if (availableVerticalHeight < 150.dp) {
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxWidth()
                                            .clip(MaterialTheme.shapes.large),
                                        verticalArrangement = Arrangement.spacedBy(itemSpacing),
                                    ) {
                                        previewPrayers.forEachIndexed { index, prayer ->
                                            val position = when (index) {
                                                0 -> PreviewItemPosition.START
                                                previewPrayers.lastIndex -> PreviewItemPosition.END
                                                else -> PreviewItemPosition.MIDDLE
                                            }
                                            val containerColorState = when (prayer.visualState) {
                                                WidgetPrayerVisualState.NEXT -> nextContainerColorState
                                                WidgetPrayerVisualState.UPCOMING -> upcomingContainerColorState
                                                WidgetPrayerVisualState.PASSED -> passedContainerColorState
                                            }
                                            val contentColorState = when (prayer.visualState) {
                                                WidgetPrayerVisualState.NEXT -> nextContentColorState
                                                WidgetPrayerVisualState.UPCOMING -> upcomingContentColorState
                                                WidgetPrayerVisualState.PASSED -> passedContentColorState
                                            }
                                            val rowTextStyle = when {
                                                isNarrowCompact -> MaterialTheme.typography.labelSmall
                                                prayer.visualState == WidgetPrayerVisualState.PASSED -> {
                                                    MaterialTheme.typography.bodySmall
                                                }
                                                else -> MaterialTheme.typography.labelMedium
                                            }
                                            PreviewVerticalPrayerRow(
                                                name = stringResource(prayer.nameResId),
                                                time = prayer.time.format(rowFormatter),
                                                position = position,
                                                isNext = prayer.visualState == WidgetPrayerVisualState.NEXT,
                                                containerColorState = containerColorState,
                                                contentColorState = contentColorState,
                                                textStyle = rowTextStyle,
                                                horizontalPadding = rowHorizontalPadding,
                                                verticalPadding = rowVerticalPadding.coerceAtLeast(4.dp),
                                                modifier = Modifier.fillMaxWidth(),
                                            )
                                        }
                                    }
                                } else {
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(itemSpacing),
                                    ) {
                                        previewPrayers.forEachIndexed { index, prayer ->
                                            val position = when (index) {
                                                0 -> PreviewItemPosition.START
                                                previewPrayers.lastIndex -> PreviewItemPosition.END
                                                else -> PreviewItemPosition.MIDDLE
                                            }
                                            val containerColorState = when (prayer.visualState) {
                                                WidgetPrayerVisualState.NEXT -> nextContainerColorState
                                                WidgetPrayerVisualState.UPCOMING -> upcomingContainerColorState
                                                WidgetPrayerVisualState.PASSED -> passedContainerColorState
                                            }
                                            val contentColorState = when (prayer.visualState) {
                                                WidgetPrayerVisualState.NEXT -> nextContentColorState
                                                WidgetPrayerVisualState.UPCOMING -> upcomingContentColorState
                                                WidgetPrayerVisualState.PASSED -> passedContentColorState
                                            }
                                            val rowTextStyle = when {
                                                isNarrowCompact -> MaterialTheme.typography.labelSmall
                                                isCompactHeight && (prayer.visualState == WidgetPrayerVisualState.PASSED) -> {
                                                    MaterialTheme.typography.bodySmall
                                                }
                                                isCompactHeight -> MaterialTheme.typography.labelMedium
                                                prayer.visualState == WidgetPrayerVisualState.PASSED -> {
                                                    MaterialTheme.typography.bodyMedium
                                                }
                                                else -> MaterialTheme.typography.labelLarge
                                            }
                                            PreviewVerticalPrayerRow(
                                                name = stringResource(prayer.nameResId),
                                                time = prayer.time.format(rowFormatter),
                                                position = position,
                                                isNext = prayer.visualState == WidgetPrayerVisualState.NEXT,
                                                containerColorState = containerColorState,
                                                contentColorState = contentColorState,
                                                textStyle = rowTextStyle,
                                                horizontalPadding = rowHorizontalPadding,
                                                verticalPadding = rowVerticalPadding,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .fillMaxWidth(),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PreviewWidgetTitleBar(
    cityName: String,
    showRefreshButton: Boolean,
    titleIconColorState: State<Color>,
    onSurfaceColorState: State<Color>,
    refreshIconColorState: State<Color>,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            painter = rememberVectorPainter(Icons.Rounded.LocationOn),
            tint = { titleIconColorState.value },
            contentDescription = null,
            modifier = Modifier.size(16.dp),
        )
        BasicText(
            text = cityName,
            style = MaterialTheme.typography.titleSmall,
            color = { onSurfaceColorState.value },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (showRefreshButton) {
            Icon(
                painter = rememberVectorPainter(Icons.Rounded.Refresh),
                tint = { refreshIconColorState.value },
                contentDescription = null,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

@Composable
private fun PreviewCompactRefreshRow(
    refreshIconColorState: State<Color>,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = 4.dp),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .width(48.dp)
                .height(32.dp),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = rememberVectorPainter(Icons.Rounded.Refresh),
                tint = { refreshIconColorState.value },
                contentDescription = null,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

private enum class PreviewItemPosition {
    START,
    MIDDLE,
    END,
}

@Composable
private fun PreviewHorizontalPrayerCard(
    name: String,
    time: String,
    position: PreviewItemPosition,
    isNext: Boolean,
    containerColorState: State<Color>,
    contentColorState: State<Color>,
    nameStyle: androidx.compose.ui.text.TextStyle,
    verticalPadding: Dp,
    modifier: Modifier = Modifier,
) {
    val largeShape = MaterialTheme.shapes.large
    val mediumShape = MaterialTheme.shapes.medium
    val extraSmallShape = MaterialTheme.shapes.extraSmall
    val cardShape = remember(isNext, position, largeShape, mediumShape, extraSmallShape) {
        if (isNext) {
            largeShape
        } else {
            when (position) {
                PreviewItemPosition.START -> mediumShape.copy(
                    topEnd = extraSmallShape.topEnd,
                    bottomEnd = extraSmallShape.bottomEnd,
                )
                PreviewItemPosition.MIDDLE -> extraSmallShape
                PreviewItemPosition.END -> mediumShape.copy(
                    topStart = extraSmallShape.topStart,
                    bottomStart = extraSmallShape.bottomStart,
                )
            }
        }
    }
    val centeredNameStyle = remember(nameStyle) {
        nameStyle.copy(textAlign = TextAlign.Center)
    }
    val baseTimeStyle = MaterialTheme.typography.labelSmall
    val centeredTimeStyle = remember(baseTimeStyle) {
        baseTimeStyle.withTabularFigures().copy(textAlign = TextAlign.Center)
    }

    Column(
        modifier = modifier
            .clip(cardShape)
            .drawBehind {
                drawRect(containerColorState.value)
            }
            .padding(horizontal = 2.dp, vertical = verticalPadding),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        BasicText(
            text = name,
            style = centeredNameStyle,
            color = { contentColorState.value },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(2.dp))
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            BasicText(
                text = time,
                style = centeredTimeStyle,
                color = { contentColorState.value },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun PreviewVerticalPrayerRow(
    name: String,
    time: String,
    position: PreviewItemPosition,
    isNext: Boolean,
    containerColorState: State<Color>,
    contentColorState: State<Color>,
    textStyle: androidx.compose.ui.text.TextStyle,
    horizontalPadding: Dp,
    verticalPadding: Dp,
    modifier: Modifier = Modifier,
) {
    val largeShape = MaterialTheme.shapes.large
    val mediumShape = MaterialTheme.shapes.medium
    val extraSmallShape = MaterialTheme.shapes.extraSmall
    val rowShape = remember(isNext, position, largeShape, mediumShape, extraSmallShape) {
        if (isNext) {
            largeShape
        } else {
            when (position) {
                PreviewItemPosition.START -> mediumShape.copy(
                    bottomStart = extraSmallShape.bottomStart,
                    bottomEnd = extraSmallShape.bottomEnd,
                )
                PreviewItemPosition.MIDDLE -> extraSmallShape
                PreviewItemPosition.END -> mediumShape.copy(
                    topStart = extraSmallShape.topStart,
                    topEnd = extraSmallShape.topEnd,
                )
            }
        }
    }
    val tabularTimeStyle = remember(textStyle) { textStyle.withTabularFigures() }

    Row(
        modifier = modifier
            .clip(rowShape)
            .drawBehind {
                drawRect(containerColorState.value)
            }
            .padding(horizontal = horizontalPadding, vertical = verticalPadding),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicText(
            text = name,
            style = textStyle,
            color = { contentColorState.value },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Spacer(modifier = Modifier.width(8.dp))
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            BasicText(
                text = time,
                style = tabularTimeStyle,
                color = { contentColorState.value },
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun WidgetThemeSelectorCard(
    selectedMode: WidgetThemeMode,
    onSelectMode: (WidgetThemeMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val lightPreviewScheme = rememberPrayerTimesColorScheme(darkTheme = false)
    val darkPreviewScheme = rememberPrayerTimesColorScheme(darkTheme = true)

    Card(
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Column(modifier = Modifier.semantics(mergeDescendants = true) {}) {
                Text(
                    text = stringResource(R.string.widget_config_theme_title),
                    style = MaterialTheme.typography.titleMediumEmphasized,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.widget_config_theme_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .selectableGroup(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                WidgetThemeMode.entries.forEach { mode ->
                    WidgetThemeOptionCard(
                        mode = mode,
                        isSelected = mode == selectedMode,
                        lightPreviewScheme = lightPreviewScheme,
                        darkPreviewScheme = darkPreviewScheme,
                        onSelect = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelectMode(mode)
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = stringResource(selectedMode.descriptionResId),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun WidgetThemeOptionCard(
    mode: WidgetThemeMode,
    isSelected: Boolean,
    lightPreviewScheme: ColorScheme,
    darkPreviewScheme: ColorScheme,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val fullName = stringResource(mode.displayNameResId)
    val shortName = stringResource(mode.shortNameResId)

    val colorAnimationSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Color>()
    val containerColorState = animateColorAsState(
        targetValue = if (isSelected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        },
        animationSpec = colorAnimationSpec,
        label = "WidgetThemeOptionContainer",
    )

    val contentColor = if (isSelected) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    }

    val borderColorState = animateColorAsState(
        targetValue = if (isSelected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.outlineVariant
        },
        animationSpec = colorAnimationSpec,
        label = "WidgetThemeOptionBorder",
    )

    val optionShape = MaterialTheme.shapes.medium

    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(optionShape)
            .drawWithCache {
                val strokePx = 2.dp.toPx()
                val halfStroke = strokePx / 2f
                val radiusPx = (12.dp.toPx() - halfStroke).coerceAtLeast(0f)
                val borderTopLeft = Offset(halfStroke, halfStroke)
                val borderSize = Size(size.width - strokePx, size.height - strokePx)
                val borderCornerRadius = CornerRadius(radiusPx, radiusPx)
                val borderStroke = Stroke(width = strokePx)
                onDrawBehind {
                    drawRect(containerColorState.value)
                    drawRoundRect(
                        color = borderColorState.value,
                        topLeft = borderTopLeft,
                        size = borderSize,
                        cornerRadius = borderCornerRadius,
                        style = borderStroke,
                    )
                }
            }
            .pointerHoverIcon(PointerIcon.Hand)
            .selectable(
                selected = isSelected,
                onClick = onSelect,
                role = Role.RadioButton,
            )
            .semantics {
                contentDescription = fullName
            },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            WidgetOptionMiniPreview(
                mode = mode,
                isSelected = isSelected,
                lightPreviewScheme = lightPreviewScheme,
                darkPreviewScheme = darkPreviewScheme,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = shortName,
                style = MaterialTheme.typography.labelLarge,
                color = contentColor,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .fillMaxWidth()
                    .clearAndSetSemantics {},
            )
        }
    }
}

@Composable
private fun WidgetOptionMiniPreview(
    mode: WidgetThemeMode,
    isSelected: Boolean,
    lightPreviewScheme: ColorScheme,
    darkPreviewScheme: ColorScheme,
    modifier: Modifier = Modifier,
) {
    val icon: ImageVector = when (mode) {
        WidgetThemeMode.SYSTEM -> Icons.Rounded.BrightnessAuto
        WidgetThemeMode.LIGHT -> Icons.Rounded.LightMode
        WidgetThemeMode.DARK -> Icons.Rounded.DarkMode
    }

    Box(modifier = modifier.clip(MaterialTheme.shapes.small)) {
        when (mode) {
            WidgetThemeMode.LIGHT -> {
                MiniSwatchBody(colorScheme = lightPreviewScheme, modifier = Modifier.fillMaxSize())
            }
            WidgetThemeMode.DARK -> {
                MiniSwatchBody(colorScheme = darkPreviewScheme, modifier = Modifier.fillMaxSize())
            }
            WidgetThemeMode.SYSTEM -> {
                Row(modifier = Modifier.fillMaxSize()) {
                    MiniSwatchBody(
                        colorScheme = lightPreviewScheme,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    )
                    MiniSwatchBody(
                        colorScheme = darkPreviewScheme,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    )
                }
            }
        }

        Surface(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(4.dp)
                .size(24.dp),
            shape = MaterialTheme.shapes.full,
            color = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
            }
        }

        val badgeEffectsSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
        val badgeSpatialSpec = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
        AnimatedVisibility(
            visible = isSelected,
            enter = fadeIn(animationSpec = badgeEffectsSpec) +
                scaleIn(animationSpec = badgeSpatialSpec),
            exit = fadeOut(animationSpec = badgeEffectsSpec) +
                scaleOut(animationSpec = badgeSpatialSpec),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(4.dp),
        ) {
            Surface(
                shape = rememberCookie9SidedBadgeShape(),
                color = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(20.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        modifier = Modifier.size(12.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun MiniSwatchBody(
    colorScheme: ColorScheme,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .background(colorScheme.surface)
            .padding(4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(12.dp)
                .clip(MaterialTheme.shapes.extraSmall)
                .background(colorScheme.primaryContainer),
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(MaterialTheme.shapes.extraSmall)
                .background(colorScheme.surfaceVariant),
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(MaterialTheme.shapes.extraSmall)
                .background(colorScheme.surfaceVariant),
        )
    }
}

@Composable
private fun WidgetDisplayOptionsCard(
    showCityName: Boolean,
    onToggleShowCityName: (Boolean) -> Unit,
    showRefreshButton: Boolean,
    onToggleShowRefreshButton: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current

    Card(
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Column(modifier = Modifier.semantics(mergeDescendants = true) {}) {
                Text(
                    text = stringResource(R.string.widget_config_display_title),
                    style = MaterialTheme.typography.titleMediumEmphasized,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.widget_config_display_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(modifier = Modifier.height(12.dp))

            Column(verticalArrangement = Arrangement.spacedBy(ExpressiveSegmentedListGap)) {
                WidgetDisplayToggleRow(
                    title = stringResource(R.string.widget_config_show_city_title),
                    subtitle = stringResource(R.string.widget_config_show_city_desc),
                    icon = Icons.Rounded.LocationOn,
                    checked = showCityName,
                    onCheckedChange = { checked ->
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onToggleShowCityName(checked)
                    },
                    segmentIndex = 0,
                    segmentCount = 2,
                )
                WidgetDisplayToggleRow(
                    title = stringResource(R.string.widget_config_show_refresh_title),
                    subtitle = stringResource(R.string.widget_config_show_refresh_desc),
                    icon = Icons.Rounded.Refresh,
                    checked = showRefreshButton,
                    onCheckedChange = { checked ->
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onToggleShowRefreshButton(checked)
                    },
                    segmentIndex = 1,
                    segmentCount = 2,
                )
            }
        }
    }
}

@Composable
private fun WidgetDisplayToggleRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    segmentIndex: Int = 0,
    segmentCount: Int = 1,
) {
    val containerColorState = animateColorAsState(
        targetValue = if (checked) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        },
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "WidgetDisplayToggleContainer",
    )
    val contentColor = if (checked) {
        MaterialTheme.colorScheme.onSecondaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val subtitleColor = if (checked) {
        MaterialTheme.colorScheme.onSecondaryContainer
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    ExpressiveSegmentedListItem(
        checked = checked,
        onCheckedChange = onCheckedChange,
        shapes = rememberExpressiveSegmentedShapes(
            index = segmentIndex,
            count = segmentCount,
        ),
        colors = expressiveSegmentedColors(
            containerColor = Color.Transparent,
            contentColor = contentColor,
            selectedContainerColor = Color.Transparent,
            selectedContentColor = contentColor,
        ),
        contentPadding = PaddingValues(0.dp),
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .pointerHoverIcon(PointerIcon.Hand)
            .semantics(mergeDescendants = true) {
                role = Role.Switch
            },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind {
                    drawRect(containerColorState.value)
                }
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (checked) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmallEmphasized,
                    color = contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = subtitleColor,
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Switch(
                checked = checked,
                onCheckedChange = null,
            )
        }
    }
}

@Composable
private fun WidgetCitySelectorCard(
    primaryLocationName: String,
    savedCities: ImmutableList<WidgetCityOption>,
    selectedCityId: Int?,
    onSelectCity: (Int?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val resolvedPrimaryLabel = primaryLocationName.ifBlank {
        stringResource(R.string.default_city_makkah)
    }

    Card(
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Column(modifier = Modifier.semantics(mergeDescendants = true) {}) {
                Text(
                    text = stringResource(R.string.widget_config_city_title),
                    style = MaterialTheme.typography.titleMediumEmphasized,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.widget_config_city_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(modifier = Modifier.height(12.dp))

            val optionCount = 1 + savedCities.size
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val cols = if ((optionCount > 1) && (maxWidth >= 560.dp)) 2 else 1
                val isSingleColumn = cols == 1
                val gapDp = if (isSingleColumn) ExpressiveSegmentedListGap else 8.dp

                Grid(
                    config = {
                        val maxWidthDp = if (constraints.hasBoundedWidth) {
                            constraints.maxWidth.toDp()
                        } else {
                            360.dp
                        }
                        val rows = (optionCount + cols - 1) / cols
                        val cellWidth = ((maxWidthDp - (gapDp * (cols - 1))) / cols).coerceAtLeast(0.dp)
                        repeat(cols) { column(cellWidth) }
                        repeat(rows) { row(GridTrackSize.Auto) }
                        gap(gapDp)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .selectableGroup(),
                ) {
                    val isPrimarySelected = (selectedCityId == null) ||
                        savedCities.none { it.id == selectedCityId }
                    WidgetCityOptionRow(
                        title = stringResource(R.string.widget_config_city_primary),
                        subtitle = stringResource(R.string.widget_config_city_primary_desc, resolvedPrimaryLabel),
                        icon = Icons.Rounded.MyLocation,
                        isSelected = isPrimarySelected,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelectCity(null)
                        },
                        segmentIndex = 0,
                        segmentCount = if (isSingleColumn) optionCount else 1,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    savedCities.forEachIndexed { index, city ->
                        WidgetCityOptionRow(
                            title = city.name,
                            subtitle = city.countryName,
                            icon = Icons.Rounded.LocationCity,
                            isSelected = selectedCityId == city.id,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectCity(city.id)
                            },
                            segmentIndex = if (isSingleColumn) index + 1 else 0,
                            segmentCount = if (isSingleColumn) optionCount else 1,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }

            if (savedCities.isEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = stringResource(R.string.widget_config_city_empty_saved),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun WidgetCityOptionRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    segmentIndex: Int = 0,
    segmentCount: Int = 1,
) {
    val containerColorState = animateColorAsState(
        targetValue = if (isSelected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        },
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Color>(),
        label = "WidgetCityOptionContainer",
    )
    val contentColor = if (isSelected) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val subtitleColor = if (isSelected) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    ExpressiveSegmentedListItem(
        selected = isSelected,
        onClick = onClick,
        shapes = rememberExpressiveSegmentedShapes(
            index = segmentIndex,
            count = segmentCount,
        ),
        colors = expressiveSegmentedColors(
            containerColor = Color.Transparent,
            contentColor = contentColor,
            selectedContainerColor = Color.Transparent,
            selectedContentColor = contentColor,
        ),
        contentPadding = PaddingValues(0.dp),
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .pointerHoverIcon(PointerIcon.Hand),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind {
                    drawRect(containerColorState.value)
                }
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(24.dp),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmallEmphasized,
                    color = contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (subtitle.isNotBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = subtitleColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            RadioButton(
                selected = isSelected,
                onClick = null,
                colors = RadioButtonDefaults.colors(
                    selectedColor = MaterialTheme.colorScheme.primary,
                    unselectedColor = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
            )
        }
    }
}

private val sampleSavedCities = persistentListOf(
    WidgetCityOption(id = 1, name = "Madinah", countryName = "Saudi Arabia"),
    WidgetCityOption(id = 2, name = "London", countryName = "United Kingdom"),
)

@Preview(name = "Portrait Vertical - Light", showBackground = true, widthDp = 360)
@Composable
private fun WidgetConfigScreenPreviewLight() {
    PrayerTimesTheme(darkTheme = false) {
        WidgetConfigScreen(
            selectedMode = WidgetThemeMode.SYSTEM,
            primaryLocationName = "Makkah",
            savedCities = sampleSavedCities,
            selectedCityId = 1,
            widgetSizes = listOf(DpSize(220.dp, 220.dp), DpSize(300.dp, 96.dp)),
            onSelectMode = {},
            onSave = {},
            onCancel = {},
        )
    }
}

@Preview(
    name = "Landscape Horizontal - Dark",
    showBackground = true,
    device = "spec:width=800dp,height=411dp,orientation=landscape",
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun WidgetConfigScreenPreviewDark() {
    PrayerTimesTheme(darkTheme = true) {
        WidgetConfigScreen(
            selectedMode = WidgetThemeMode.DARK,
            primaryLocationName = "Makkah",
            savedCities = sampleSavedCities,
            selectedCityId = null,
            widgetSizes = listOf(DpSize(320.dp, 92.dp)),
            onSelectMode = {},
            onSave = {},
            onCancel = {},
        )
    }
}

@Preview(
    name = "Arabic RTL - 1.5x Font Scale",
    showBackground = true,
    widthDp = 360,
    locale = "ar",
    fontScale = 1.5f,
)
@Composable
private fun WidgetConfigScreenPreviewArabicLargeFont() {
    PrayerTimesTheme(darkTheme = false) {
        WidgetConfigScreen(
            selectedMode = WidgetThemeMode.LIGHT,
            primaryLocationName = "مكة المكرمة",
            savedCities = persistentListOf(
                WidgetCityOption(id = 1, name = "المدينة المنورة", countryName = "المملكة العربية السعودية"),
            ),
            selectedCityId = null,
            widgetSizes = listOf(DpSize(220.dp, 220.dp), DpSize(300.dp, 96.dp)),
            onSelectMode = {},
            onSave = {},
            onCancel = {},
        )
    }
}

@Preview(name = "Wide Hero Split - Light", showBackground = true, widthDp = 360)
@Composable
private fun WidgetConfigScreenWideHeroSplitPreview() {
    PrayerTimesTheme(darkTheme = false) {
        WidgetConfigScreen(
            selectedMode = WidgetThemeMode.SYSTEM,
            primaryLocationName = "Makkah",
            savedCities = sampleSavedCities,
            selectedCityId = 1,
            widgetSizes = listOf(DpSize(320.dp, 220.dp)),
            onSelectMode = {},
            onSave = {},
            onCancel = {},
        )
    }
}

@Preview(
    name = "Unfolded Foldable - Light",
    showBackground = true,
    device = "spec:width=840dp,height=880dp,dpi=390",
)
@Composable
private fun WidgetConfigScreenPreviewFoldableUnfolded() {
    PrayerTimesTheme(darkTheme = false) {
        WidgetConfigScreen(
            selectedMode = WidgetThemeMode.SYSTEM,
            primaryLocationName = "Makkah",
            savedCities = sampleSavedCities,
            selectedCityId = 1,
            widgetSizes = listOf(DpSize(220.dp, 220.dp), DpSize(340.dp, 120.dp)),
            onSelectMode = {},
            onSave = {},
            onCancel = {},
        )
    }
}

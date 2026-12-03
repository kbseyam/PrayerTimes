package com.kbseyam.prayertimes.widget

import android.content.res.Configuration
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.window.core.layout.WindowSizeClass
import com.kbseyam.prayertimes.R
import com.kbseyam.prayertimes.core.model.DailyPrayerSchedule
import com.kbseyam.prayertimes.core.model.PrayerType
import com.kbseyam.prayertimes.core.ui.theme.PrayerTimesTheme
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.DecimalStyle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WidgetConfigScreen(
    selectedMode: WidgetThemeMode,
    onSelectMode: (WidgetThemeMode) -> Unit,
    onSave: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
    widgetSizes: List<DpSize> = emptyList(),
    schedule: DailyPrayerSchedule? = null,
    isSaving: Boolean = false,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
) {
    val windowAdaptiveInfo = currentWindowAdaptiveInfoV2()
    val isExpanded = windowAdaptiveInfo.windowSizeClass.isWidthAtLeastBreakpoint(
        WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND,
    )
    val horizontalPadding = if (isExpanded) 24.dp else 16.dp
    val haptic = LocalHapticFeedback.current
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    val portraitCandidate = remember(widgetSizes) {
        resolvePreviewWidgetSize(sizes = widgetSizes, isLandscape = false)
    }
    val landscapeCandidate = remember(widgetSizes) {
        resolvePreviewWidgetSize(sizes = widgetSizes, isLandscape = true)
    }
    val hasDistinctOrientationSizes = portraitCandidate != landscapeCandidate
    var previewLandscape by rememberSaveable(isLandscape) { mutableStateOf(isLandscape) }
    val previewWidgetSize = if (previewLandscape) landscapeCandidate else portraitCandidate

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.widget_config_title),
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onCancel) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = stringResource(R.string.widget_config_cancel),
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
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
                        .navigationBarsPadding(),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 960.dp)
                            .padding(horizontal = horizontalPadding, vertical = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        OutlinedButton(
                            onClick = onCancel,
                            enabled = !isSaving,
                            shape = MaterialTheme.shapes.large,
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.widget_config_cancel),
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Button(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSave()
                            },
                            enabled = !isSaving,
                            shape = MaterialTheme.shapes.large,
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp),
                        ) {
                            if (isSaving) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary,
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
                }
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            if (isExpanded) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 960.dp)
                        .padding(horizontal = horizontalPadding, vertical = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    WidgetLivePreviewSection(
                        selectedMode = selectedMode,
                        widgetSize = previewWidgetSize,
                        schedule = schedule,
                        showOrientationToggle = hasDistinctOrientationSizes,
                        isPreviewLandscape = previewLandscape,
                        onToggleOrientation = { previewLandscape = it },
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                    )

                    WidgetThemeSelectorCard(
                        selectedMode = selectedMode,
                        onSelectMode = onSelectMode,
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 840.dp),
                    contentPadding = PaddingValues(
                        horizontal = horizontalPadding,
                        vertical = 16.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    item(key = "widget_preview") {
                        WidgetLivePreviewSection(
                            selectedMode = selectedMode,
                            widgetSize = previewWidgetSize,
                            schedule = schedule,
                            showOrientationToggle = hasDistinctOrientationSizes,
                            isPreviewLandscape = previewLandscape,
                            onToggleOrientation = { previewLandscape = it },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    item(key = "widget_theme_selector") {
                        WidgetThemeSelectorCard(
                            selectedMode = selectedMode,
                            onSelectMode = onSelectMode,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }
}

internal fun resolvePreviewWidgetSize(
    sizes: List<DpSize>,
    isLandscape: Boolean,
): DpSize {
    val validSizes = sizes.filter { it.width > 0.dp && it.height > 0.dp }
    if (validSizes.isEmpty()) {
        return if (isLandscape) {
            DpSize(300.dp, 96.dp)
        } else {
            DpSize(220.dp, 220.dp)
        }
    }
    return if (isLandscape) {
        validSizes.maxWith(
            compareBy<DpSize> { it.width.value }.thenBy { -it.height.value },
        )
    } else {
        validSizes.minWith(
            compareBy<DpSize> { it.width.value }.thenBy { -it.height.value },
        )
    }
}

internal fun calculatePreviewScale(
    widgetSize: DpSize,
    maxAvailableWidth: Dp,
): Float {
    if (widgetSize.width <= 0.dp || widgetSize.height <= 0.dp || maxAvailableWidth <= 0.dp) {
        return 0f
    }
    return minOf(1f, maxAvailableWidth.value / widgetSize.width.value)
}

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
    val isNext: Boolean = false,
)

private val samplePreviewPrayers = listOf(
    PreviewPrayerItem(R.string.prayer_fajr, LocalTime.of(4, 42)),
    PreviewPrayerItem(R.string.prayer_sunrise, LocalTime.of(6, 5)),
    PreviewPrayerItem(R.string.prayer_dhuhr, LocalTime.of(12, 15), isNext = true),
    PreviewPrayerItem(R.string.prayer_asr, LocalTime.of(15, 38)),
    PreviewPrayerItem(R.string.prayer_maghrib, LocalTime.of(18, 24)),
    PreviewPrayerItem(R.string.prayer_isha, LocalTime.of(19, 48)),
)

private fun getPreviewPrayerNameResId(type: PrayerType): Int {
    return when (type) {
        PrayerType.FAJR -> R.string.prayer_fajr
        PrayerType.SUNRISE -> R.string.prayer_sunrise
        PrayerType.DHUHR -> R.string.prayer_dhuhr
        PrayerType.ASR -> R.string.prayer_asr
        PrayerType.MAGHRIB -> R.string.prayer_maghrib
        PrayerType.ISHA -> R.string.prayer_isha
    }
}

@Composable
private fun WidgetLivePreviewSection(
    selectedMode: WidgetThemeMode,
    widgetSize: DpSize,
    schedule: DailyPrayerSchedule?,
    showOrientationToggle: Boolean,
    isPreviewLandscape: Boolean,
    onToggleOrientation: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val activeLocale = remember(configuration) { getActiveWidgetLocale(context) }
    val colorProviders = remember(selectedMode, configuration) {
        WidgetThemeState.resolveColorProviders(
            context = context,
            mode = selectedMode,
        )
    }
    val previewPrayers = remember(schedule) {
        schedule?.prayers?.takeIf { it.isNotEmpty() }?.map { item ->
            PreviewPrayerItem(
                nameResId = getPreviewPrayerNameResId(item.type),
                time = item.localTime,
                isNext = item.isNext,
            )
        } ?: samplePreviewPrayers
    }

    val widgetBackground by animateColorAsState(
        targetValue = colorProviders.widgetBackground.getColor(context),
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "WidgetPreviewBackground",
    )
    val rowSurfaceColor by animateColorAsState(
        targetValue = colorProviders.surfaceVariant.getColor(context),
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "WidgetPreviewRowSurface",
    )
    val rowOnSurfaceColor by animateColorAsState(
        targetValue = colorProviders.onSurface.getColor(context),
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "WidgetPreviewRowOnSurface",
    )
    val rowOnSurfaceVariantColor by animateColorAsState(
        targetValue = colorProviders.onSurfaceVariant.getColor(context),
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "WidgetPreviewRowOnSurfaceVariant",
    )
    val nextRowContainerColor by animateColorAsState(
        targetValue = colorProviders.primaryContainer.getColor(context),
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "WidgetPreviewNextRowContainer",
    )
    val nextRowContentColor by animateColorAsState(
        targetValue = colorProviders.onPrimaryContainer.getColor(context),
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "WidgetPreviewNextRowContent",
    )

    // Exact PrayerTimesWidget size classification rules
    val isOneCellWide = widgetSize.width < 150.dp
    val isOneCellHeight = widgetSize.height < 105.dp
    val isAtLeastThreeCellsWide = widgetSize.width >= 220.dp
    val isTooSmall = isOneCellWide || (isOneCellHeight && !isAtLeastThreeCellsWide)
    val isHorizontal = isOneCellHeight && isAtLeastThreeCellsWide

    val horizontalTimeFormatter = remember(activeLocale) {
        DateTimeFormatter.ofPattern("h:mm", activeLocale)
            .withDecimalStyle(DecimalStyle.of(activeLocale))
    }
    val verticalTimeFormatter = remember(activeLocale) {
        DateTimeFormatter.ofPattern("hh:mm a", activeLocale)
            .withDecimalStyle(DecimalStyle.of(activeLocale))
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
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.widget_config_preview_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                if (showOrientationToggle) {
                    SingleChoiceSegmentedButtonRow {
                        SegmentedButton(
                            selected = !isPreviewLandscape,
                            onClick = { onToggleOrientation(false) },
                            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                            icon = {},
                            label = {
                                Text(
                                    text = stringResource(R.string.widget_config_preview_portrait),
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                        )
                        SegmentedButton(
                            selected = isPreviewLandscape,
                            onClick = { onToggleOrientation(true) },
                            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                            icon = {},
                            label = {
                                Text(
                                    text = stringResource(R.string.widget_config_preview_landscape),
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.large)
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                    .padding(16.dp),
                contentAlignment = Alignment.Center,
            ) {
                val previewScale = calculatePreviewScale(
                    widgetSize = widgetSize,
                    maxAvailableWidth = maxWidth,
                )
                val fittedSize = DpSize(
                    width = (widgetSize.width.value * previewScale).dp,
                    height = (widgetSize.height.value * previewScale).dp,
                )
                val baseDensity = LocalDensity.current
                val scaledPreviewDensity = remember(baseDensity, previewScale) {
                    Density(
                        density = baseDensity.density * previewScale.coerceAtLeast(0.01f),
                        fontScale = baseDensity.fontScale,
                    )
                }
                val selectedModeName = stringResource(selectedMode.displayNameResId)
                val previewA11yDescription = stringResource(
                    R.string.widget_config_preview_a11y,
                    selectedModeName,
                )

                Surface(
                    modifier = Modifier
                        .size(fittedSize)
                        .clearAndSetSemantics {
                            contentDescription = previewA11yDescription
                        },
                    shape = MaterialTheme.shapes.extraLarge,
                    color = widgetBackground,
                    contentColor = rowOnSurfaceColor,
                ) {
                    CompositionLocalProvider(LocalDensity provides scaledPreviewDensity) {
                        when {
                        isTooSmall -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(8.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = stringResource(R.string.widget_size_too_small),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = rowOnSurfaceVariantColor,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                        isHorizontal -> {
                            val outerPadding = if (widgetSize.width < 220.dp) 4.dp else 8.dp
                            val itemSpacing = if (widgetSize.width < 220.dp) 2.dp else 4.dp
                            val cardPadding = if (widgetSize.width < 220.dp) 2.dp else 4.dp
                            val nameStyle = if (widgetSize.width < 220.dp) {
                                MaterialTheme.typography.labelSmall
                            } else {
                                MaterialTheme.typography.labelMedium
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(outerPadding),
                                horizontalArrangement = Arrangement.spacedBy(itemSpacing),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                previewPrayers.forEachIndexed { index, prayer ->
                                    val position = when (index) {
                                        0 -> PreviewItemPosition.START
                                        previewPrayers.lastIndex -> PreviewItemPosition.END
                                        else -> PreviewItemPosition.MIDDLE
                                    }
                                    val rawName = stringResource(prayer.nameResId)
                                    val displayName = if (prayer.isNext) {
                                        stringResource(R.string.widget_next_prayer_bullet, rawName)
                                    } else {
                                        rawName
                                    }
                                    PreviewHorizontalPrayerCard(
                                        name = displayName,
                                        time = prayer.time.format(horizontalTimeFormatter),
                                        position = position,
                                        containerColor = if (prayer.isNext) nextRowContainerColor else rowSurfaceColor,
                                        contentColor = if (prayer.isNext) nextRowContentColor else rowOnSurfaceColor,
                                        nameStyle = nameStyle,
                                        verticalPadding = cardPadding,
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight(),
                                    )
                                }
                            }
                        }
                        else -> {
                            val isCompactHeight = widgetSize.height < 150.dp
                            val outerHorizontalPadding = if (isCompactHeight) 8.dp else 12.dp
                            val outerVerticalPadding = if (isCompactHeight) 8.dp else 12.dp
                            val itemSpacing = if (isCompactHeight) 2.dp else 4.dp
                            val rowHorizontalPadding = if (isCompactHeight) 8.dp else 12.dp
                            val rowVerticalPadding = if (isCompactHeight) 2.dp else 4.dp
                            val rowTextStyle = if (isCompactHeight) {
                                MaterialTheme.typography.labelMedium
                            } else {
                                MaterialTheme.typography.labelLarge
                            }

                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(
                                        horizontal = outerHorizontalPadding,
                                        vertical = outerVerticalPadding,
                                    ),
                                verticalArrangement = Arrangement.spacedBy(itemSpacing),
                            ) {
                                previewPrayers.forEachIndexed { index, prayer ->
                                    val position = when (index) {
                                        0 -> PreviewItemPosition.START
                                        previewPrayers.lastIndex -> PreviewItemPosition.END
                                        else -> PreviewItemPosition.MIDDLE
                                    }
                                    val rawName = stringResource(prayer.nameResId)
                                    val displayName = if (prayer.isNext) {
                                        stringResource(R.string.widget_next_prayer_bullet, rawName)
                                    } else {
                                        rawName
                                    }
                                    PreviewVerticalPrayerRow(
                                        name = displayName,
                                        time = prayer.time.format(verticalTimeFormatter),
                                        position = position,
                                        containerColor = if (prayer.isNext) nextRowContainerColor else rowSurfaceColor,
                                        contentColor = if (prayer.isNext) nextRowContentColor else rowOnSurfaceColor,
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
    containerColor: Color,
    contentColor: Color,
    nameStyle: androidx.compose.ui.text.TextStyle,
    verticalPadding: Dp,
    modifier: Modifier = Modifier,
) {
    val cardShape = when (position) {
        PreviewItemPosition.START -> MaterialTheme.shapes.medium.copy(
            topEnd = MaterialTheme.shapes.extraSmall.topEnd,
            bottomEnd = MaterialTheme.shapes.extraSmall.bottomEnd,
        )
        PreviewItemPosition.MIDDLE -> MaterialTheme.shapes.extraSmall
        PreviewItemPosition.END -> MaterialTheme.shapes.medium.copy(
            topStart = MaterialTheme.shapes.extraSmall.topStart,
            bottomStart = MaterialTheme.shapes.extraSmall.bottomStart,
        )
    }

    Surface(
        modifier = modifier,
        shape = cardShape,
        color = containerColor,
        contentColor = contentColor,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 2.dp, vertical = verticalPadding),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = name,
                style = nameStyle,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(2.dp))
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Text(
                    text = time,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFeatureSettings = "tnum",
                    ),
                    color = contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun PreviewVerticalPrayerRow(
    name: String,
    time: String,
    position: PreviewItemPosition,
    containerColor: Color,
    contentColor: Color,
    textStyle: androidx.compose.ui.text.TextStyle,
    horizontalPadding: Dp,
    verticalPadding: Dp,
    modifier: Modifier = Modifier,
) {
    val rowShape = when (position) {
        PreviewItemPosition.START -> MaterialTheme.shapes.medium.copy(
            bottomStart = MaterialTheme.shapes.extraSmall.bottomStart,
            bottomEnd = MaterialTheme.shapes.extraSmall.bottomEnd,
        )
        PreviewItemPosition.MIDDLE -> MaterialTheme.shapes.extraSmall
        PreviewItemPosition.END -> MaterialTheme.shapes.medium.copy(
            topStart = MaterialTheme.shapes.extraSmall.topStart,
            topEnd = MaterialTheme.shapes.extraSmall.topEnd,
        )
    }

    Surface(
        modifier = modifier,
        shape = rowShape,
        color = containerColor,
        contentColor = contentColor,
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = horizontalPadding, vertical = verticalPadding),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = name,
                style = textStyle,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Spacer(modifier = Modifier.width(8.dp))
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Text(
                    text = time,
                    style = textStyle.copy(
                        fontFeatureSettings = "tnum",
                    ),
                    color = contentColor,
                    maxLines = 1,
                )
            }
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
                    style = MaterialTheme.typography.titleMedium,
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
    onSelect: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val fullName = stringResource(mode.displayNameResId)
    val shortName = stringResource(mode.shortNameResId)

    val containerColor by animateColorAsState(
        targetValue = if (isSelected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "WidgetThemeOptionContainer",
    )

    val contentColor by animateColorAsState(
        targetValue = if (isSelected) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onSurface
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "WidgetThemeOptionContent",
    )

    val borderColor by animateColorAsState(
        targetValue = if (isSelected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.outlineVariant
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "WidgetThemeOptionBorder",
    )

    Surface(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(MaterialTheme.shapes.medium)
            .selectable(
                selected = isSelected,
                onClick = onSelect,
                role = Role.RadioButton,
            )
            .semantics {
                contentDescription = fullName
            },
        shape = MaterialTheme.shapes.medium,
        color = containerColor,
        contentColor = contentColor,
        border = BorderStroke(width = 2.dp, color = borderColor),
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
    modifier: Modifier = Modifier,
) {
    val icon: ImageVector = when (mode) {
        WidgetThemeMode.SYSTEM -> Icons.Default.BrightnessAuto
        WidgetThemeMode.LIGHT -> Icons.Default.LightMode
        WidgetThemeMode.DARK -> Icons.Default.DarkMode
    }

    Box(modifier = modifier.clip(MaterialTheme.shapes.small)) {
        when (mode) {
            WidgetThemeMode.LIGHT -> {
                MiniSwatchBody(darkTheme = false, modifier = Modifier.fillMaxSize())
            }
            WidgetThemeMode.DARK -> {
                MiniSwatchBody(darkTheme = true, modifier = Modifier.fillMaxSize())
            }
            WidgetThemeMode.SYSTEM -> {
                Row(modifier = Modifier.fillMaxSize()) {
                    MiniSwatchBody(
                        darkTheme = false,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    )
                    MiniSwatchBody(
                        darkTheme = true,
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
            shape = CircleShape,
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

        AnimatedVisibility(
            visible = isSelected,
            enter = fadeIn(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)) +
                scaleIn(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)),
            exit = fadeOut(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)) +
                scaleOut(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(4.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(16.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Check,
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
    darkTheme: Boolean,
    modifier: Modifier = Modifier,
) {
    PrayerTimesTheme(darkTheme = darkTheme) {
        Column(
            modifier = modifier
                .background(MaterialTheme.colorScheme.surface)
                .padding(4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(12.dp)
                    .clip(MaterialTheme.shapes.extraSmall)
                    .background(MaterialTheme.colorScheme.primaryContainer),
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(MaterialTheme.shapes.extraSmall)
                    .background(MaterialTheme.colorScheme.surfaceVariant),
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(MaterialTheme.shapes.extraSmall)
                    .background(MaterialTheme.colorScheme.surfaceVariant),
            )
        }
    }
}

@Preview(name = "Portrait Vertical - Light", showBackground = true, widthDp = 360)
@Composable
private fun WidgetConfigScreenPreviewLight() {
    PrayerTimesTheme(darkTheme = false) {
        WidgetConfigScreen(
            selectedMode = WidgetThemeMode.SYSTEM,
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
            widgetSizes = listOf(DpSize(220.dp, 220.dp), DpSize(320.dp, 92.dp)),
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
            widgetSizes = listOf(DpSize(220.dp, 220.dp), DpSize(300.dp, 96.dp)),
            onSelectMode = {},
            onSave = {},
            onCancel = {},
        )
    }
}

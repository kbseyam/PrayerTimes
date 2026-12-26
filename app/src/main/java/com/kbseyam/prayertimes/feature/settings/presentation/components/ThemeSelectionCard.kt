package com.kbseyam.prayertimes.feature.settings.presentation.components

import android.content.res.Configuration
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.ToggleButtonShapes
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kbseyam.prayertimes.R
import com.kbseyam.prayertimes.core.model.DarkThemeConfig
import com.kbseyam.prayertimes.core.ui.components.ExpressiveToggleButtonGroup
import com.kbseyam.prayertimes.core.ui.components.ThemeOptionMiniPreview
import com.kbseyam.prayertimes.core.ui.components.cardOptionConnectedToggleButtonShapes
import com.kbseyam.prayertimes.core.ui.model.displayNameResId
import com.kbseyam.prayertimes.core.ui.model.shortNameResId
import com.kbseyam.prayertimes.core.ui.theme.PrayerTimesTheme
import com.kbseyam.prayertimes.core.ui.theme.rememberPrayerTimesColorScheme

@Composable
fun ThemeSelectionCard(
    selectedTheme: DarkThemeConfig,
    onSelectTheme: (DarkThemeConfig) -> Unit,
    modifier: Modifier = Modifier,
    haptic: HapticFeedback = LocalHapticFeedback.current,
) {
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
                    text = stringResource(R.string.settings_theme_label),
                    style = MaterialTheme.typography.titleMediumEmphasized,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.settings_theme_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(modifier = Modifier.height(12.dp))

            ExpressiveToggleButtonGroup(
                items = DarkThemeConfig.entries,
                selectedItem = selectedTheme,
                onSelectItem = onSelectTheme,
                itemLabel = { theme -> stringResource(theme.displayNameResId) },
                haptic = haptic,
                shapesForIndex = { index, count ->
                    cardOptionConnectedToggleButtonShapes(index = index, count = count)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .selectableGroup(),
            ) { theme, fullName, isSelected, shapes, interactionSource, onSelect, itemModifier ->
                ThemeOptionCard(
                    theme = theme,
                    fullName = fullName,
                    isSelected = isSelected,
                    shapes = shapes,
                    interactionSource = interactionSource,
                    lightPreviewScheme = lightPreviewScheme,
                    darkPreviewScheme = darkPreviewScheme,
                    onSelect = onSelect,
                    modifier = itemModifier,
                )
            }
        }
    }
}

@Composable
private fun ThemeOptionCard(
    theme: DarkThemeConfig,
    fullName: String,
    isSelected: Boolean,
    shapes: ToggleButtonShapes,
    interactionSource: MutableInteractionSource,
    lightPreviewScheme: ColorScheme,
    darkPreviewScheme: ColorScheme,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shortName = stringResource(theme.shortNameResId)
    val themeIcon = when (theme) {
        DarkThemeConfig.SYSTEM -> Icons.Rounded.BrightnessAuto
        DarkThemeConfig.LIGHT -> Icons.Rounded.LightMode
        DarkThemeConfig.DARK -> Icons.Rounded.DarkMode
    }

    ToggleButton(
        checked = isSelected,
        onCheckedChange = { onSelect() },
        shapes = shapes,
        interactionSource = interactionSource,
        colors = ToggleButtonDefaults.colors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            contentColor = MaterialTheme.colorScheme.onSurface,
            checkedContainerColor = MaterialTheme.colorScheme.primaryContainer,
            checkedContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ),
        contentPadding = PaddingValues(8.dp),
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .semantics {
                contentDescription = fullName
                role = Role.RadioButton
            },
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            ThemeOptionMiniPreview(
                isSystemSplit = theme == DarkThemeConfig.SYSTEM,
                isDark = theme == DarkThemeConfig.DARK,
                modeIcon = themeIcon,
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

@Preview(name = "Light - System Selected", showBackground = true, widthDp = 360)
@Composable
private fun ThemeSelectionCardPreviewLight() {
    PrayerTimesTheme(darkTheme = false) {
        ThemeSelectionCard(
            selectedTheme = DarkThemeConfig.SYSTEM,
            onSelectTheme = {},
            modifier = Modifier.padding(16.dp),
        )
    }
}

@Preview(
    name = "Dark - Dark Selected",
    showBackground = true,
    widthDp = 360,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun ThemeSelectionCardPreviewDark() {
    PrayerTimesTheme(darkTheme = true) {
        ThemeSelectionCard(
            selectedTheme = DarkThemeConfig.DARK,
            onSelectTheme = {},
            modifier = Modifier.padding(16.dp),
        )
    }
}

@Preview(
    name = "Arabic RTL - Font Scale 1.5x",
    showBackground = true,
    widthDp = 360,
    locale = "ar",
    fontScale = 1.5f,
)
@Composable
private fun ThemeSelectionCardPreviewArabicLargeFont() {
    PrayerTimesTheme(darkTheme = false) {
        ThemeSelectionCard(
            selectedTheme = DarkThemeConfig.LIGHT,
            onSelectTheme = {},
            modifier = Modifier.padding(16.dp),
        )
    }
}

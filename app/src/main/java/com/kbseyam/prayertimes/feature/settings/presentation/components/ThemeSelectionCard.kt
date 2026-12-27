package com.kbseyam.prayertimes.feature.settings.presentation.components

import android.content.res.Configuration
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kbseyam.prayertimes.R
import com.kbseyam.prayertimes.core.model.DarkThemeConfig
import com.kbseyam.prayertimes.core.ui.components.ThemeModeSelectorCard
import com.kbseyam.prayertimes.core.ui.model.displayNameResId
import com.kbseyam.prayertimes.core.ui.model.shortNameResId
import com.kbseyam.prayertimes.core.ui.theme.PrayerTimesTheme

@Composable
fun ThemeSelectionCard(
    selectedTheme: DarkThemeConfig,
    onSelectTheme: (DarkThemeConfig) -> Unit,
    modifier: Modifier = Modifier,
    haptic: HapticFeedback = LocalHapticFeedback.current,
) {
    ThemeModeSelectorCard(
        title = stringResource(R.string.settings_theme_label),
        description = stringResource(R.string.settings_theme_desc),
        items = DarkThemeConfig.entries,
        selectedItem = selectedTheme,
        onSelectItem = onSelectTheme,
        itemDisplayName = { theme -> stringResource(theme.displayNameResId) },
        itemShortName = { theme -> stringResource(theme.shortNameResId) },
        itemIcon = { theme ->
            when (theme) {
                DarkThemeConfig.SYSTEM -> Icons.Rounded.BrightnessAuto
                DarkThemeConfig.LIGHT -> Icons.Rounded.LightMode
                DarkThemeConfig.DARK -> Icons.Rounded.DarkMode
            }
        },
        isSystemSplit = { theme -> theme == DarkThemeConfig.SYSTEM },
        isDark = { theme -> theme == DarkThemeConfig.DARK },
        haptic = haptic,
        modifier = modifier,
    )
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

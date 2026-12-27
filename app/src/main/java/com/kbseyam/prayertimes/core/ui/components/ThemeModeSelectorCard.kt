package com.kbseyam.prayertimes.core.ui.components

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectableGroup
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kbseyam.prayertimes.core.ui.theme.rememberPrayerTimesColorScheme

@Composable
fun <T> ThemeModeSelectorCard(
    title: String,
    description: String,
    items: List<T>,
    selectedItem: T,
    onSelectItem: (T) -> Unit,
    itemDisplayName: @Composable (T) -> String,
    itemShortName: @Composable (T) -> String,
    itemIcon: (T) -> ImageVector,
    isSystemSplit: (T) -> Boolean,
    isDark: (T) -> Boolean,
    modifier: Modifier = Modifier,
    isHeaderHeading: Boolean = false,
    haptic: HapticFeedback = LocalHapticFeedback.current,
    footer: (@Composable () -> Unit)? = null,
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
            Column(
                modifier = Modifier.semantics(mergeDescendants = true) {
                    if (isHeaderHeading) heading()
                },
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMediumEmphasized,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(modifier = Modifier.height(12.dp))

            ExpressiveToggleButtonGroup(
                items = items,
                selectedItem = selectedItem,
                onSelectItem = onSelectItem,
                itemLabel = itemDisplayName,
                haptic = haptic,
                shapesForIndex = { index, count ->
                    cardOptionConnectedToggleButtonShapes(index = index, count = count)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .selectableGroup(),
            ) { item, fullName, isSelected, shapes, interactionSource, onSelect, itemModifier ->
                ThemeModeOptionToggleButton(
                    fullName = fullName,
                    shortName = itemShortName(item),
                    modeIcon = itemIcon(item),
                    isSystemSplit = isSystemSplit(item),
                    isDark = isDark(item),
                    isSelected = isSelected,
                    shapes = shapes,
                    interactionSource = interactionSource,
                    lightPreviewScheme = lightPreviewScheme,
                    darkPreviewScheme = darkPreviewScheme,
                    onSelect = onSelect,
                    modifier = itemModifier,
                )
            }

            if (footer != null) {
                Spacer(modifier = Modifier.height(12.dp))
                footer()
            }
        }
    }
}

@Composable
private fun ThemeModeOptionToggleButton(
    fullName: String,
    shortName: String,
    modeIcon: ImageVector,
    isSystemSplit: Boolean,
    isDark: Boolean,
    isSelected: Boolean,
    shapes: ToggleButtonShapes,
    interactionSource: MutableInteractionSource,
    lightPreviewScheme: ColorScheme,
    darkPreviewScheme: ColorScheme,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier,
) {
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
                isSystemSplit = isSystemSplit,
                isDark = isDark,
                modeIcon = modeIcon,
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

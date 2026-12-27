package com.kbseyam.prayertimes.feature.settings.presentation.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.kbseyam.prayertimes.R
import com.kbseyam.prayertimes.core.ui.components.ExpressiveToggleButtonGroup
import com.kbseyam.prayertimes.core.ui.prayer.isolateLtr
import com.kbseyam.prayertimes.core.ui.theme.withTabularFigures

private val HijriOffsets = listOf(-2, -1, 0, 1, 2)

@Composable
fun HijriOffsetCard(
    currentOffset: Int,
    onUpdateOffset: (Int) -> Unit,
    modifier: Modifier = Modifier,
    haptic: HapticFeedback = LocalHapticFeedback.current,
) {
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
                    text = stringResource(R.string.settings_hijri_offset_label),
                    style = MaterialTheme.typography.titleMediumEmphasized,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.settings_hijri_offset_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(modifier = Modifier.height(12.dp))

            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                ExpressiveToggleButtonGroup(
                    items = HijriOffsets,
                    selectedItem = currentOffset,
                    onSelectItem = onUpdateOffset,
                    itemLabel = { offset ->
                        val rawLabel = when {
                            offset == 0 -> stringResource(R.string.settings_hijri_offset_short_zero, 0)
                            offset > 0 -> stringResource(R.string.settings_hijri_offset_short_plus, offset)
                            else -> stringResource(R.string.settings_hijri_offset_short_minus, offset)
                        }
                        isolateLtr(rawLabel)
                    },
                    haptic = haptic,
                    menuItemTextStyle = MaterialTheme.typography.labelLarge.withTabularFigures(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .selectableGroup(),
                ) { _, label, isSelected, shapes, interactionSource, onSelect, itemModifier ->
                    ToggleButton(
                        checked = isSelected,
                        onCheckedChange = { onSelect() },
                        shapes = shapes,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                        interactionSource = interactionSource,
                        modifier = itemModifier.semantics {
                            role = Role.RadioButton
                        },
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium.withTabularFigures(),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

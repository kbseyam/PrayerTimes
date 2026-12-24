package com.kbseyam.prayertimes.feature.settings.presentation.components

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.kbseyam.prayertimes.R
import com.kbseyam.prayertimes.core.ui.prayer.isolateLtr
import com.kbseyam.prayertimes.core.ui.theme.withTabularFigures

@Composable
fun HijriOffsetCard(
    currentOffset: Int,
    onUpdateOffset: (Int) -> Unit,
    modifier: Modifier = Modifier,
    haptic: HapticFeedback = LocalHapticFeedback.current,
) {
    val offsets = listOf(-2, -1, 0, 1, 2)

    Card(
        modifier = modifier.semantics(mergeDescendants = true) {},
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(R.string.settings_hijri_offset_label),
                style = MaterialTheme.typography.titleMedium,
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
            Spacer(modifier = Modifier.height(12.dp))

            val offsetItems = offsets.mapIndexed { index, offset ->
                val rawLabel = when {
                    offset == 0 -> stringResource(R.string.settings_hijri_offset_short_zero, 0)
                    offset > 0 -> stringResource(R.string.settings_hijri_offset_short_plus, offset)
                    else -> stringResource(R.string.settings_hijri_offset_short_minus, offset)
                }
                val label = isolateLtr(rawLabel)
                val buttonShapes = when (index) {
                    0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                    offsets.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                    else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                }
                Triple(offset, label, buttonShapes)
            }

            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                ButtonGroup(
                    overflowIndicator = { ButtonGroupDefaults.OverflowIndicator(menuState = it) },
                    horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    offsetItems.forEach { item ->
                        val offset = item.first
                        val label = item.second
                        val buttonShapes = item.third
                        val isSelected = offset == currentOffset

                        customItem(
                            buttonGroupContent = {
                                val interactionSource = remember { MutableInteractionSource() }
                                ToggleButton(
                                    checked = isSelected,
                                    onCheckedChange = {
                                        if (!isSelected) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onUpdateOffset(offset)
                                        }
                                    },
                                    shapes = buttonShapes,
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                                    interactionSource = interactionSource,
                                    modifier = Modifier
                                        .weight(1f)
                                        .animateWidth(
                                            interactionSource = interactionSource,
                                            compressionLimit = 8.dp,
                                        )
                                        .pointerHoverIcon(PointerIcon.Hand),
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium.withTabularFigures(),
                                        maxLines = 1,
                                    )
                                }
                            },
                            menuContent = { menuState ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelLarge.withTabularFigures(),
                                        )
                                    },
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onUpdateOffset(offset)
                                        menuState.dismiss()
                                    },
                                )
                            },
                        )
                    }
                }
            }
        }
    }
}

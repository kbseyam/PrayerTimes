package com.kbseyam.prayertimes.core.ui.prayer

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kbseyam.prayertimes.R
import com.kbseyam.prayertimes.core.ui.components.AdaptivePlainTooltip

@Composable
fun DateNavigationButtonGroup(
    isToday: Boolean,
    centerLabel: String,
    onPreviousDay: () -> Unit,
    onToday: () -> Unit,
    onNextDay: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val previousDayLabel = stringResource(R.string.nav_previous_day)
    val nextDayLabel = stringResource(R.string.nav_next_day)
    val todayMenuLabel = stringResource(R.string.nav_today)
    val leadingShapes = ButtonGroupDefaults.connectedLeadingButtonShapes()
    val middleShapes = ButtonGroupDefaults.connectedMiddleButtonShapes()
    val trailingShapes = ButtonGroupDefaults.connectedTrailingButtonShapes()
    val prevInteractionSource = remember { MutableInteractionSource() }
    val todayInteractionSource = remember { MutableInteractionSource() }
    val nextInteractionSource = remember { MutableInteractionSource() }

    ButtonGroup(
        overflowIndicator = { ButtonGroupDefaults.OverflowIndicator(menuState = it) },
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.fillMaxWidth(),
    ) {
        customItem(
            buttonGroupContent = {
                AdaptivePlainTooltip(
                    tooltipText = previousDayLabel,
                    modifier = Modifier.animateWidth(
                        interactionSource = prevInteractionSource,
                        compressionLimit = 8.dp,
                    ),
                ) {
                    FilledTonalIconButton(
                        onClick = onPreviousDay,
                        shapes = IconButtonDefaults.shapes(
                            shape = leadingShapes.shape,
                            pressedShape = leadingShapes.pressedShape,
                        ),
                        interactionSource = prevInteractionSource,
                        modifier = Modifier.pointerHoverIcon(PointerIcon.Hand),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                            contentDescription = previousDayLabel,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            },
            menuContent = { menuState ->
                DropdownMenuItem(
                    text = { Text(previousDayLabel) },
                    onClick = {
                        menuState.dismiss()
                        onPreviousDay()
                    },
                )
            },
        )

        customItem(
            buttonGroupContent = {
                if (isToday) {
                    Surface(
                        shape = middleShapes.shape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 40.dp)
                            .semantics(mergeDescendants = true) {},
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Today,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = centerLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                } else {
                    Button(
                        onClick = onToday,
                        shapes = ButtonDefaults.shapes(
                            shape = middleShapes.shape,
                            pressedShape = middleShapes.pressedShape,
                        ),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.primary,
                        ),
                        interactionSource = todayInteractionSource,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .animateWidth(
                                interactionSource = todayInteractionSource,
                                compressionLimit = 16.dp,
                            )
                            .pointerHoverIcon(PointerIcon.Hand),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Today,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = centerLabel,
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            },
            menuContent = { menuState ->
                if (!isToday) {
                    DropdownMenuItem(
                        text = { Text(todayMenuLabel) },
                        onClick = {
                            menuState.dismiss()
                            onToday()
                        },
                    )
                }
            },
        )

        customItem(
            buttonGroupContent = {
                AdaptivePlainTooltip(
                    tooltipText = nextDayLabel,
                    modifier = Modifier.animateWidth(
                        interactionSource = nextInteractionSource,
                        compressionLimit = 8.dp,
                    ),
                ) {
                    FilledTonalIconButton(
                        onClick = onNextDay,
                        shapes = IconButtonDefaults.shapes(
                            shape = trailingShapes.shape,
                            pressedShape = trailingShapes.pressedShape,
                        ),
                        interactionSource = nextInteractionSource,
                        modifier = Modifier.pointerHoverIcon(PointerIcon.Hand),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = nextDayLabel,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            },
            menuContent = { menuState ->
                DropdownMenuItem(
                    text = { Text(nextDayLabel) },
                    onClick = {
                        menuState.dismiss()
                        onNextDay()
                    },
                )
            },
        )
    }
}

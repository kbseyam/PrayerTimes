package com.kbseyam.prayertimes.core.ui.components

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.ButtonGroupMenuState
import androidx.compose.material3.ButtonGroupScope
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButtonShapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp

@Composable
fun ExpressiveStepperButtonGroup(
    previousLabel: String,
    nextLabel: String,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
    previousEnabled: Boolean = true,
    nextEnabled: Boolean = true,
    useConnectedEndShapes: Boolean = true,
    centerMenuContent: @Composable (ButtonGroupMenuState) -> Unit = {},
    centerContent: @Composable ButtonGroupScope.(middleShapes: ToggleButtonShapes) -> Unit,
) {
    val leadingShapes = defaultConnectedToggleButtonShapes(index = 0, count = 3)
    val middleShapes = defaultConnectedToggleButtonShapes(index = 1, count = 3)
    val trailingShapes = defaultConnectedToggleButtonShapes(index = 2, count = 3)
    val standaloneShapes = IconButtonDefaults.shapes()
    val prevInteractionSource = remember { MutableInteractionSource() }
    val nextInteractionSource = remember { MutableInteractionSource() }
    val disabledIconTint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
    val haptic = LocalHapticFeedback.current
    val handlePrevious = {
        haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
        onPrevious()
    }
    val handleNext = {
        haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
        onNext()
    }

    ExpressiveConnectedButtonGroup(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.fillMaxWidth(),
    ) {
        customItem(
            buttonGroupContent = {
                AdaptivePlainTooltip(
                    tooltipText = previousLabel,
                    modifier = Modifier.animateWidth(
                        interactionSource = prevInteractionSource,
                        compressionLimit = 8.dp,
                    ),
                ) {
                    FilledTonalIconButton(
                        onClick = handlePrevious,
                        enabled = previousEnabled,
                        shapes = if (useConnectedEndShapes) {
                            IconButtonDefaults.shapes(
                                shape = leadingShapes.shape,
                                pressedShape = leadingShapes.pressedShape,
                            )
                        } else {
                            standaloneShapes
                        },
                        interactionSource = prevInteractionSource,
                        modifier = if (previousEnabled) Modifier.pointerHoverIcon(PointerIcon.Hand) else Modifier,
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                            contentDescription = previousLabel,
                            tint = if (previousEnabled) MaterialTheme.colorScheme.primary else disabledIconTint,
                        )
                    }
                }
            },
            menuContent = { menuState ->
                DropdownMenuItem(
                    text = { Text(previousLabel) },
                    enabled = previousEnabled,
                    onClick = {
                        menuState.dismiss()
                        handlePrevious()
                    },
                )
            },
        )

        customItem(
            buttonGroupContent = {
                centerContent(middleShapes)
            },
            menuContent = centerMenuContent,
        )

        customItem(
            buttonGroupContent = {
                AdaptivePlainTooltip(
                    tooltipText = nextLabel,
                    modifier = Modifier.animateWidth(
                        interactionSource = nextInteractionSource,
                        compressionLimit = 8.dp,
                    ),
                ) {
                    FilledTonalIconButton(
                        onClick = handleNext,
                        enabled = nextEnabled,
                        shapes = if (useConnectedEndShapes) {
                            IconButtonDefaults.shapes(
                                shape = trailingShapes.shape,
                                pressedShape = trailingShapes.pressedShape,
                            )
                        } else {
                            standaloneShapes
                        },
                        interactionSource = nextInteractionSource,
                        modifier = if (nextEnabled) Modifier.pointerHoverIcon(PointerIcon.Hand) else Modifier,
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = nextLabel,
                            tint = if (nextEnabled) MaterialTheme.colorScheme.primary else disabledIconTint,
                        )
                    }
                }
            },
            menuContent = { menuState ->
                DropdownMenuItem(
                    text = { Text(nextLabel) },
                    enabled = nextEnabled,
                    onClick = {
                        menuState.dismiss()
                        handleNext()
                    },
                )
            },
        )
    }
}

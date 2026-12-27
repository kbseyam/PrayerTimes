package com.kbseyam.prayertimes.core.ui.prayer

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kbseyam.prayertimes.R
import com.kbseyam.prayertimes.core.ui.components.AdaptivePlainTooltip
import com.kbseyam.prayertimes.core.ui.components.AnimatedRollingText
import com.kbseyam.prayertimes.core.ui.components.ExpressiveConnectedButtonGroup
import com.kbseyam.prayertimes.core.ui.components.defaultConnectedToggleButtonShapes
import com.kbseyam.prayertimes.core.ui.theme.withTabularFigures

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
    val leadingShapes = defaultConnectedToggleButtonShapes(index = 0, count = 3)
    val middleShapes = defaultConnectedToggleButtonShapes(index = 1, count = 3)
    val trailingShapes = defaultConnectedToggleButtonShapes(index = 2, count = 3)
    val prevInteractionSource = remember { MutableInteractionSource() }
    val todayInteractionSource = remember { MutableInteractionSource() }
    val nextInteractionSource = remember { MutableInteractionSource() }
    val colorSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Color>()
    val centerContainerColor by animateColorAsState(
        targetValue = if (isToday) {
            MaterialTheme.colorScheme.surfaceContainerHigh
        } else {
            MaterialTheme.colorScheme.secondaryContainer
        },
        animationSpec = colorSpec,
        label = "DateNavCenterContainerColor",
    )
    val centerContentColor by animateColorAsState(
        targetValue = if (isToday) {
            MaterialTheme.colorScheme.onSurfaceVariant
        } else {
            MaterialTheme.colorScheme.primary
        },
        animationSpec = colorSpec,
        label = "DateNavCenterContentColor",
    )

    ExpressiveConnectedButtonGroup(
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
                Button(
                    onClick = onToday,
                    enabled = !isToday,
                    shapes = ButtonDefaults.shapes(
                        shape = middleShapes.shape,
                        pressedShape = middleShapes.pressedShape,
                    ),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = centerContainerColor,
                        contentColor = centerContentColor,
                        disabledContainerColor = centerContainerColor,
                        disabledContentColor = centerContentColor,
                    ),
                    interactionSource = todayInteractionSource,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 40.dp)
                        .animateWidth(
                            interactionSource = todayInteractionSource,
                            compressionLimit = 16.dp,
                        )
                        .pointerHoverIcon(if (isToday) PointerIcon.Default else PointerIcon.Hand),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Today,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    AnimatedRollingText(
                        text = centerLabel,
                        style = MaterialTheme.typography.labelLarge.withTabularFigures(),
                        color = centerContentColor,
                        overflow = TextOverflow.Ellipsis,
                        label = "DateNavCenterLabelAnimation",
                    )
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

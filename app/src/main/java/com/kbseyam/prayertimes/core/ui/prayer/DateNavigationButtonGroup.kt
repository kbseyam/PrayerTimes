package com.kbseyam.prayertimes.core.ui.prayer

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kbseyam.prayertimes.R
import com.kbseyam.prayertimes.core.ui.components.ExpressiveStepperButtonGroup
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
    val todayInteractionSource = remember { MutableInteractionSource() }
    val haptic = LocalHapticFeedback.current
    val handleToday = {
        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
        onToday()
    }
    val effectsSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    val spatialSpec = MaterialTheme.motionScheme.fastSpatialSpec<Float>()

    ExpressiveStepperButtonGroup(
        previousLabel = previousDayLabel,
        nextLabel = nextDayLabel,
        onPrevious = onPreviousDay,
        onNext = onNextDay,
        useConnectedEndShapes = !isToday,
        centerMenuContent = { menuState ->
            if (!isToday) {
                DropdownMenuItem(
                    text = { Text(todayMenuLabel) },
                    onClick = {
                        menuState.dismiss()
                        handleToday()
                    },
                )
            }
        },
        modifier = modifier,
    ) { middleShapes ->
        AnimatedContent(
            targetState = isToday,
            transitionSpec = {
                (
                    fadeIn(animationSpec = effectsSpec) +
                        scaleIn(initialScale = 0.94f, animationSpec = spatialSpec)
                    ) togetherWith (
                    fadeOut(animationSpec = effectsSpec) +
                        scaleOut(targetScale = 0.94f, animationSpec = spatialSpec)
                    )
            },
            contentAlignment = Alignment.Center,
            modifier = Modifier.weight(1f),
            label = "DateNavCenterStateAnimation",
        ) { viewingToday ->
            if (viewingToday) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 40.dp)
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                ) {
                    Text(
                        text = centerLabel,
                        style = MaterialTheme.typography.labelLargeEmphasized.withTabularFigures(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            } else {
                Button(
                    onClick = handleToday,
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
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 40.dp)
                        .pointerHoverIcon(PointerIcon.Hand),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Today,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = todayMenuLabel,
                        style = MaterialTheme.typography.labelLarge.withTabularFigures(),
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

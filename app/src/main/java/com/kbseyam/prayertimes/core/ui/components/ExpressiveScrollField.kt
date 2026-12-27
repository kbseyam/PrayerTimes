package com.kbseyam.prayertimes.core.ui.components

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.foundation.gestures.TargetedFlingBehavior
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material3.ScrollField
import androidx.compose.material3.ScrollFieldColors
import androidx.compose.material3.ScrollFieldDefaults
import androidx.compose.material3.ScrollFieldState
import androidx.compose.material3.rememberScrollFieldState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color

@Composable
fun expressiveScrollFieldColors(
    containerColor: Color = Color.Unspecified,
    contentColor: Color = Color.Unspecified,
    selectedContentColor: Color = Color.Unspecified,
): ScrollFieldColors = ScrollFieldDefaults.colors(
    containerColor = containerColor,
    contentColor = contentColor,
    selectedContentColor = selectedContentColor,
)

@Composable
fun rememberExpressiveScrollFieldState(
    itemCount: Int,
    initialIndex: Int = 0,
): ScrollFieldState = rememberScrollFieldState(
    itemCount = itemCount,
    index = initialIndex,
)

@Composable
fun ExpressiveScrollField(
    state: ScrollFieldState,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: ScrollFieldColors = ScrollFieldDefaults.colors(),
    fieldAccessibilityDescription: (index: Int) -> String = { index -> index.toString() },
    interactionSource: MutableInteractionSource? = null,
    selectionAnimationSpec: FiniteAnimationSpec<Float> = ScrollFieldDefaults.selectionAnimationSpec,
    flingBehavior: TargetedFlingBehavior = ScrollFieldDefaults.flingBehavior(
        state = state,
        maxFlingItems = 6,
    ),
    field: @Composable (index: Int, selected: Boolean, enabled: Boolean) -> Unit,
) {
    ScrollField(
        state = state,
        contentDescription = contentDescription,
        modifier = modifier,
        enabled = enabled,
        colors = colors,
        fieldAccessibilityDescription = fieldAccessibilityDescription,
        interactionSource = interactionSource,
        selectionAnimationSpec = selectionAnimationSpec,
        flingBehavior = flingBehavior,
        field = field,
    )
}

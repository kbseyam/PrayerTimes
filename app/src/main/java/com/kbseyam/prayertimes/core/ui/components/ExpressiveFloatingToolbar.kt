package com.kbseyam.prayertimes.core.ui.components

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.FloatingToolbarColors
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.FloatingToolbarExitDirection
import androidx.compose.material3.FloatingToolbarScrollBehavior
import androidx.compose.material3.FloatingToolbarState
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.rememberFloatingToolbarState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp

@Composable
fun rememberExpressiveFloatingToolbarState(
    initialOffsetLimit: Float = -Float.MAX_VALUE,
    initialOffset: Float = 0f,
    initialContentOffset: Float = 0f,
): FloatingToolbarState = rememberFloatingToolbarState(
    initialOffsetLimit = initialOffsetLimit,
    initialOffset = initialOffset,
    initialContentOffset = initialContentOffset,
)

@Composable
fun rememberExpressiveFloatingToolbarExitAlwaysScrollBehavior(
    exitDirection: FloatingToolbarExitDirection = FloatingToolbarExitDirection.Bottom,
    state: FloatingToolbarState = rememberExpressiveFloatingToolbarState(),
): FloatingToolbarScrollBehavior = FloatingToolbarDefaults.exitAlwaysScrollBehavior(
    exitDirection = exitDirection,
    state = state,
)

@Composable
fun expressiveFloatingToolbarColors(
    toolbarContainerColor: Color = Color.Unspecified,
    toolbarContentColor: Color = Color.Unspecified,
    fabContainerColor: Color = Color.Unspecified,
    fabContentColor: Color = Color.Unspecified,
): FloatingToolbarColors = FloatingToolbarDefaults.standardFloatingToolbarColors(
    toolbarContainerColor = toolbarContainerColor,
    toolbarContentColor = toolbarContentColor,
    fabContainerColor = fabContainerColor,
    fabContentColor = fabContentColor,
)

@Composable
fun ExpressiveHorizontalFloatingToolbar(
    expanded: Boolean,
    modifier: Modifier = Modifier,
    colors: FloatingToolbarColors = FloatingToolbarDefaults.standardFloatingToolbarColors(),
    contentPadding: PaddingValues = FloatingToolbarDefaults.ContentPadding,
    scrollBehavior: FloatingToolbarScrollBehavior? = null,
    shape: Shape = FloatingToolbarDefaults.ContainerShape,
    leadingContent: @Composable (RowScope.() -> Unit)? = null,
    trailingContent: @Composable (RowScope.() -> Unit)? = null,
    expandedShadowElevation: Dp = FloatingToolbarDefaults.ContainerExpandedElevation,
    collapsedShadowElevation: Dp = FloatingToolbarDefaults.ContainerCollapsedElevation,
    content: @Composable RowScope.() -> Unit,
) {
    HorizontalFloatingToolbar(
        expanded = expanded,
        modifier = modifier,
        colors = colors,
        contentPadding = contentPadding,
        scrollBehavior = scrollBehavior,
        shape = shape,
        leadingContent = leadingContent,
        trailingContent = trailingContent,
        expandedShadowElevation = expandedShadowElevation,
        collapsedShadowElevation = collapsedShadowElevation,
        content = content,
    )
}

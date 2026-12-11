package com.kbseyam.prayertimes.core.ui.components

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

private class CombinedPaddingValues(
    private val first: PaddingValues,
    private val second: PaddingValues,
) : PaddingValues {
    override fun calculateLeftPadding(layoutDirection: LayoutDirection): Dp =
        first.calculateLeftPadding(layoutDirection) + second.calculateLeftPadding(layoutDirection)

    override fun calculateTopPadding(): Dp =
        first.calculateTopPadding() + second.calculateTopPadding()

    override fun calculateRightPadding(layoutDirection: LayoutDirection): Dp =
        first.calculateRightPadding(layoutDirection) + second.calculateRightPadding(layoutDirection)

    override fun calculateBottomPadding(): Dp =
        first.calculateBottomPadding() + second.calculateBottomPadding()
}

private class FilteredPaddingValues(
    private val delegate: PaddingValues,
    private val includeStart: Boolean = true,
    private val includeTop: Boolean = true,
    private val includeEnd: Boolean = true,
    private val includeBottom: Boolean = true,
) : PaddingValues {
    override fun calculateLeftPadding(layoutDirection: LayoutDirection): Dp {
        val include = if (layoutDirection == LayoutDirection.Ltr) includeStart else includeEnd
        return if (include) delegate.calculateLeftPadding(layoutDirection) else 0.dp
    }

    override fun calculateTopPadding(): Dp =
        if (includeTop) delegate.calculateTopPadding() else 0.dp

    override fun calculateRightPadding(layoutDirection: LayoutDirection): Dp {
        val include = if (layoutDirection == LayoutDirection.Ltr) includeEnd else includeStart
        return if (include) delegate.calculateRightPadding(layoutDirection) else 0.dp
    }

    override fun calculateBottomPadding(): Dp =
        if (includeBottom) delegate.calculateBottomPadding() else 0.dp
}

operator fun PaddingValues.plus(other: PaddingValues): PaddingValues =
    CombinedPaddingValues(first = this, second = other)

fun PaddingValues.withoutEnd(): PaddingValues =
    FilteredPaddingValues(delegate = this, includeEnd = false)

fun PaddingValues.withoutStart(): PaddingValues =
    FilteredPaddingValues(delegate = this, includeStart = false)

@Composable
fun StatusBarProtection(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.background,
) {
    val statusBars = WindowInsets.statusBars
    Spacer(
        modifier = modifier
            .fillMaxWidth()
            .layout { measurable, constraints ->
                val heightPx = (statusBars.getTop(this) * 1.2f).roundToInt().coerceAtLeast(0)
                val placeable = measurable.measure(
                    constraints.copy(minHeight = heightPx, maxHeight = heightPx),
                )
                layout(placeable.width, placeable.height) {
                    placeable.placeRelative(0, 0)
                }
            }
            .drawWithCache {
                val brush = Brush.verticalGradient(
                    colors = listOf(
                        color.copy(alpha = 1f),
                        color.copy(alpha = 0.8f),
                        color.copy(alpha = 0f),
                    ),
                )
                onDrawBehind {
                    drawRect(brush = brush)
                }
            },
    )
}

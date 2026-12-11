package com.kbseyam.prayertimes.core.ui.components

import androidx.compose.foundation.layout.Grid
import androidx.compose.foundation.layout.GridScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Eager, non-lazy adaptive grid layout matching `GridCells.Adaptive(minCellWidth)` column sizing
 * without nested lazy-scrolling overhead. Intended for bounded item sets inside a vertically
 * scrolling container.
 */
@Composable
fun AdaptiveGrid(
    minCellWidth: Dp,
    modifier: Modifier = Modifier,
    rowGap: Dp = 0.dp,
    columnGap: Dp = 0.dp,
    content: @Composable GridScope.() -> Unit,
) {
    Grid(
        config = {
            val availableWidth = if (constraints.hasBoundedWidth) {
                constraints.maxWidth.toDp()
            } else {
                minCellWidth
            }
            val columnCount = ((availableWidth + columnGap) / (minCellWidth + columnGap))
                .toInt()
                .coerceAtLeast(1)
            repeat(columnCount) {
                column(minmax(0.dp, 1.fr))
            }
            gap(row = rowGap, column = columnGap)
        },
        modifier = modifier,
        content = content,
    )
}

package com.kbseyam.prayertimes.core.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.unit.dp

fun calculateAdaptiveColumnCount(
    availableWidth: Dp,
    minCellWidth: Dp,
    columnGap: Dp = 0.dp,
): Int {
    val safeMinCellWidth = minCellWidth.coerceAtLeast(1.dp)
    val safeColumnGap = columnGap.coerceAtLeast(0.dp)
    return ((availableWidth + safeColumnGap) / (safeMinCellWidth + safeColumnGap))
        .toInt()
        .coerceAtLeast(1)
}

/**
 * Eager, non-lazy adaptive grid layout matching `GridCells.Adaptive(minCellWidth)` column sizing
 * without nested lazy-scrolling overhead. Measures children directly so animated height changes
 * (such as expandable accordion cards) drive smooth frame-by-frame sibling positioning.
 */
@Composable
fun AdaptiveGrid(
    minCellWidth: Dp,
    modifier: Modifier = Modifier,
    rowGap: Dp = 0.dp,
    columnGap: Dp = 0.dp,
    equalizeRowHeights: Boolean = false,
    content: @Composable () -> Unit,
) {
    Layout(
        content = content,
        modifier = modifier,
    ) { measurables, constraints ->
        if (measurables.isEmpty()) {
            return@Layout layout(
                constraints.constrainWidth(0),
                constraints.constrainHeight(0),
            ) {}
        }

        val minCellWidthPx = minCellWidth.roundToPx().coerceAtLeast(1)
        val columnGapPx = columnGap.roundToPx().coerceAtLeast(0)
        val rowGapPx = rowGap.roundToPx().coerceAtLeast(0)

        val availableWidth = if (constraints.hasBoundedWidth) {
            constraints.maxWidth
        } else {
            minCellWidthPx
        }

        val columnCount = ((availableWidth + columnGapPx) / (minCellWidthPx + columnGapPx))
            .coerceAtLeast(1)

        val totalColumnGap = columnGapPx * (columnCount - 1)
        val trackWidthPool = (availableWidth - totalColumnGap).coerceAtLeast(0)
        val baseColumnWidth = trackWidthPool / columnCount
        val remainder = trackWidthPool % columnCount

        val columnWidths = IntArray(columnCount) { col ->
            baseColumnWidth + if (col < remainder) 1 else 0
        }
        val columnOffsets = IntArray(columnCount)
        var currentX = 0
        for (col in 0 until columnCount) {
            columnOffsets[col] = currentX
            currentX += columnWidths[col] + columnGapPx
        }

        val rowCount = (measurables.size + columnCount - 1) / columnCount
        val rowHeights = IntArray(rowCount)
        val placeables = arrayOfNulls<Placeable>(measurables.size)
        val childMaxHeight = if (constraints.hasBoundedHeight) {
            constraints.maxHeight
        } else {
            Constraints.Infinity
        }

        if (equalizeRowHeights && (columnCount > 1)) {
            val rowIntrinsicHeights = IntArray(rowCount)
            measurables.forEachIndexed { index, measurable ->
                val col = index % columnCount
                val row = index / columnCount
                val intrinsicHeight = measurable.maxIntrinsicHeight(columnWidths[col])
                if (intrinsicHeight > rowIntrinsicHeights[row]) {
                    rowIntrinsicHeights[row] = intrinsicHeight
                }
            }
            measurables.forEachIndexed { index, measurable ->
                val col = index % columnCount
                val row = index / columnCount
                val targetHeight = rowIntrinsicHeights[row].coerceAtMost(childMaxHeight)
                val placeable = measurable.measure(
                    Constraints(
                        minWidth = 0,
                        maxWidth = columnWidths[col],
                        minHeight = targetHeight,
                        maxHeight = childMaxHeight,
                    ),
                )
                placeables[index] = placeable
                if (placeable.height > rowHeights[row]) {
                    rowHeights[row] = placeable.height
                }
            }
        } else {
            measurables.forEachIndexed { index, measurable ->
                val col = index % columnCount
                val row = index / columnCount
                val childConstraints = Constraints(
                    minWidth = 0,
                    maxWidth = columnWidths[col],
                    minHeight = 0,
                    maxHeight = childMaxHeight,
                )
                val placeable = measurable.measure(childConstraints)
                placeables[index] = placeable
                if (placeable.height > rowHeights[row]) {
                    rowHeights[row] = placeable.height
                }
            }
        }

        val totalRowGap = rowGapPx * (rowCount - 1).coerceAtLeast(0)
        val contentHeight = rowHeights.sum() + totalRowGap
        val layoutWidth = constraints.constrainWidth(availableWidth)
        val layoutHeight = constraints.constrainHeight(contentHeight)

        layout(layoutWidth, layoutHeight) {
            var currentY = 0
            for (row in 0 until rowCount) {
                val rowStart = row * columnCount
                val rowEnd = minOf(rowStart + columnCount, placeables.size)
                for (index in rowStart until rowEnd) {
                    val col = index % columnCount
                    val placeable = placeables[index] ?: continue
                    placeable.placeRelative(
                        x = columnOffsets[col],
                        y = currentY,
                    )
                }
                currentY += rowHeights[row] + rowGapPx
            }
        }
    }
}

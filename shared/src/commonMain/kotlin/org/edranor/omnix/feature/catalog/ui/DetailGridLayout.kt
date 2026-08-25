package org.edranor.omnix.feature.catalog.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.max

@Composable
fun DetailGridLayout(
    modifier: Modifier = Modifier,
    columns: Int = 12,
    horizontalSpacing: Dp = 16.dp,
    verticalSpacing: Dp = 12.dp,
    columnSpans: List<Int>,
    content: @Composable () -> Unit,
) {
    Layout(
        modifier = modifier,
        content = content,
    ) { measurables, constraints ->
        val hSpacingPx = horizontalSpacing.roundToPx()
        val vSpacingPx = verticalSpacing.roundToPx()

        val totalAvailableWidth = constraints.maxWidth
        val columnWidth = (totalAvailableWidth - hSpacingPx * (columns - 1)) / columns

        val placeables =
            measurables.mapIndexed { index, measurable ->
                val span = columnSpans.getOrElse(index) { 12 }.coerceIn(1, columns)
                val exactWidth = (columnWidth * span) + (hSpacingPx * (span - 1))
                measurable.measure(
                    constraints.copy(
                        minWidth = exactWidth,
                        maxWidth = exactWidth,
                        minHeight = 0,
                        maxHeight = constraints.maxHeight,
                    ),
                )
            }

        // Y-coordinate of the bottom of each column
        val columnY = IntArray(columns) { 0 }

        // Store coordinates for each placeable
        val placeablePositions = mutableListOf<Pair<Int, Int>>() // x, y

        for ((index, placeable) in placeables.withIndex()) {
            val span = columnSpans.getOrElse(index) { 12 }.coerceIn(1, columns)

            // Find the best horizontal position (x) for this item
            // We want to place it as high as possible.
            var bestX = 0
            var bestY = Int.MAX_VALUE

            for (x in 0..columns - span) {
                var maxYInSpan = 0
                for (i in x until x + span) {
                    if (columnY[i] > maxYInSpan) {
                        maxYInSpan = columnY[i]
                    }
                }

                if (maxYInSpan < bestY) {
                    bestY = maxYInSpan
                    bestX = x
                }
            }

            val finalX = bestX
            val finalY = bestY

            placeablePositions.add(Pair(finalX, finalY))

            // Update the columnY for the columns this item spans
            val newY = finalY + placeable.height + vSpacingPx
            for (i in finalX until finalX + span) {
                columnY[i] = newY
            }
        }

        val totalHeight =
            (columnY.maxOrNull() ?: 0).let { max ->
                if (max > 0) max - vSpacingPx else 0
            }

        layout(totalAvailableWidth, totalHeight) {
            for (i in placeables.indices) {
                val placeable = placeables[i]
                val pos = placeablePositions[i]
                val xPx = pos.first * columnWidth + pos.first * hSpacingPx
                val yPx = pos.second
                placeable.placeRelative(x = xPx, y = yPx)
            }
        }
    }
}

/*
 * Copyright (C) 2026 Robert Scott
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package org.edranor.omnix.feature.valuation.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.edranor.omnix.feature.referencedata.domain.CategoryModel
import org.edranor.omnix.feature.valuation.domain.PortfolioSnapshotAnalytics
import org.edranor.omnix.feature.valuation.domain.PortfolioSnapshotDelta
import org.edranor.omnix.feature.valuation.domain.PortfolioValuationSnapshotModel
import org.edranor.omnix.feature.valuation.domain.SnapshotTimeRange
import org.edranor.omnix.theme.Dimens
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Interactive portfolio valuation trend chart card showing Resale, Replacement, and Cost Basis
 * across persisted [PortfolioValuationSnapshotModel] entries.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName")
fun PortfolioValuationTrendCard(
    snapshots: List<PortfolioValuationSnapshotModel>,
    categories: List<CategoryModel>,
    baseCurrency: String,
    todayIso: String?,
    onRecordSnapshot: (notes: String?) -> Unit,
    onDeleteSnapshot: (snapshotId: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedScopeKey by remember { mutableStateOf(PortfolioValuationSnapshotModel.SCOPE_ALL) }
    var selectedRange by remember { mutableStateOf(SnapshotTimeRange.ALL) }
    var showResale by remember { mutableStateOf(true) }
    var showReplacement by remember { mutableStateOf(true) }
    var showCostBasis by remember { mutableStateOf(true) }
    var showRecordDialog by remember { mutableStateOf(false) }

    val availableScopes =
        remember(snapshots, categories) {
            val scopeKeys = snapshots.map { it.scopeKey }.distinct()
            buildList {
                add(PortfolioValuationSnapshotModel.SCOPE_ALL to "All Categories")
                scopeKeys
                    .filter { it != PortfolioValuationSnapshotModel.SCOPE_ALL }
                    .forEach { catId ->
                        val catName = categories.firstOrNull { it.id == catId }?.name ?: catId
                        add(catId to catName)
                    }
            }
        }
    val effectiveScopeKey =
        if (availableScopes.any { it.first == selectedScopeKey }) {
            selectedScopeKey
        } else {
            PortfolioValuationSnapshotModel.SCOPE_ALL
        }

    val filtered =
        remember(snapshots, effectiveScopeKey, selectedRange, todayIso) {
            PortfolioSnapshotAnalytics.filterSnapshots(
                snapshots = snapshots,
                scopeKey = effectiveScopeKey,
                range = selectedRange,
                todayIso = todayIso,
            )
        }
    val delta = remember(filtered) { PortfolioSnapshotAnalytics.computeDelta(filtered) }

    var selectedIndex by remember(filtered.size, effectiveScopeKey, selectedRange) {
        mutableIntStateOf((filtered.size - 1).coerceAtLeast(0))
    }
    val safeIndex = selectedIndex.coerceIn(0, (filtered.size - 1).coerceAtLeast(0))
    val selectedSnapshot = filtered.getOrNull(safeIndex)

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
        modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(Dimens.paddingMedium),
            verticalArrangement = Arrangement.spacedBy(Dimens.paddingSmall),
        ) {
            TrendCardControlsRow(
                availableScopes = availableScopes,
                selectedScopeKey = effectiveScopeKey,
                onSelectScope = { selectedScopeKey = it },
                selectedRange = selectedRange,
                onSelectRange = { selectedRange = it },
                showResale = showResale,
                onToggleResale = { showResale = !showResale },
                showReplacement = showReplacement,
                onToggleReplacement = { showReplacement = !showReplacement },
                showCostBasis = showCostBasis,
                onToggleCostBasis = { showCostBasis = !showCostBasis },
                onClickRecordSnapshot = { showRecordDialog = true },
            )

            if (delta != null) {
                TrendDeltaSummaryRow(delta = delta)
            }

            if (filtered.isEmpty()) {
                Text(
                    text = "No portfolio snapshots in this range yet. Click Record Snapshot to capture today's totals.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 12.dp),
                )
            } else {
                PortfolioTrendChart(
                    snapshots = filtered,
                    selectedIndex = safeIndex,
                    showResale = showResale,
                    showReplacement = showReplacement,
                    showCostBasis = showCostBasis,
                    currencyCode = selectedSnapshot?.currencyCode ?: baseCurrency,
                    onSelectIndex = { selectedIndex = it },
                )
                if (filtered.size == 1) {
                    Text(
                        text = "1 snapshot recorded (${filtered.first().snapshotDate}). Snapshots are captured automatically on future dates and after batch valuation updates.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (selectedSnapshot != null) {
                    SelectedSnapshotDetailBar(
                        snapshot = selectedSnapshot,
                        index = safeIndex,
                        totalCount = filtered.size,
                        onPrevious = { if (safeIndex > 0) selectedIndex = safeIndex - 1 },
                        onNext = { if (safeIndex < filtered.lastIndex) selectedIndex = safeIndex + 1 },
                        onDelete = { onDeleteSnapshot(selectedSnapshot.id) },
                    )
                }
            }
        }
    }

    if (showRecordDialog) {
        RecordSnapshotDialog(
            todayIso = todayIso,
            onDismiss = { showRecordDialog = false },
            onConfirm = { notes ->
                showRecordDialog = false
                onRecordSnapshot(notes)
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName", "LongParameterList")
private fun TrendCardControlsRow(
    availableScopes: List<Pair<String, String>>,
    selectedScopeKey: String,
    onSelectScope: (String) -> Unit,
    selectedRange: SnapshotTimeRange,
    onSelectRange: (SnapshotTimeRange) -> Unit,
    showResale: Boolean,
    onToggleResale: () -> Unit,
    showReplacement: Boolean,
    onToggleReplacement: () -> Unit,
    showCostBasis: Boolean,
    onToggleCostBasis: () -> Unit,
    onClickRecordSnapshot: () -> Unit,
) {
    var scopeMenuExpanded by remember { mutableStateOf(false) }
    val activeScopeLabel = availableScopes.firstOrNull { it.first == selectedScopeKey }?.second ?: "All Categories"

    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (availableScopes.size > 1) {
            Box {
                OutlinedButton(onClick = { scopeMenuExpanded = true }) {
                    Text(activeScopeLabel, style = MaterialTheme.typography.labelMedium)
                }
                DropdownMenu(
                    expanded = scopeMenuExpanded,
                    onDismissRequest = { scopeMenuExpanded = false },
                ) {
                    availableScopes.forEach { (key, label) ->
                        DropdownMenuItem(
                            text = { Text(label) },
                            onClick = {
                                scopeMenuExpanded = false
                                onSelectScope(key)
                            },
                        )
                    }
                }
            }
        }

        SnapshotTimeRange.entries.forEach { range ->
            FilterChip(
                selected = selectedRange == range,
                onClick = { onSelectRange(range) },
                label = { Text(range.displayLabel, style = MaterialTheme.typography.labelSmall) },
            )
        }

        FilterChip(
            selected = showResale,
            onClick = onToggleResale,
            label = { Text("Resale", style = MaterialTheme.typography.labelSmall) },
        )
        FilterChip(
            selected = showReplacement,
            onClick = onToggleReplacement,
            label = { Text("Replacement", style = MaterialTheme.typography.labelSmall) },
        )
        FilterChip(
            selected = showCostBasis,
            onClick = onToggleCostBasis,
            label = { Text("Cost Basis", style = MaterialTheme.typography.labelSmall) },
        )

        OutlinedButton(onClick = onClickRecordSnapshot) {
            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("Record Snapshot", style = MaterialTheme.typography.labelMedium)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName")
private fun TrendDeltaSummaryRow(delta: PortfolioSnapshotDelta) {
    val curr = delta.currencyCode
    val pctText = delta.resaleDeltaPercent?.let { " (${formatSignedPercent(it)})" }.orEmpty()
    val itemsSign = if (delta.ownedCountDelta >= 0) "+" else ""

    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = "${delta.startDate} → ${delta.endDate}",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = "Resale ${formatSignedMoney(delta.resaleDelta, curr)}$pctText",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color =
                when {
                    delta.resaleDelta > 0.0 -> MaterialTheme.colorScheme.primary
                    delta.resaleDelta < 0.0 -> MaterialTheme.colorScheme.error
                    else -> MaterialTheme.colorScheme.onSurface
                },
        )
        Text(
            text = "Replacement ${formatSignedMoney(delta.replacementDelta, curr)}",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.tertiary,
        )
        Text(
            text = "Cost Basis ${formatSignedMoney(delta.costBasisDelta, curr)}",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = "Items $itemsSign${delta.ownedCountDelta}",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName", "LongParameterList")
private fun PortfolioTrendChart(
    snapshots: List<PortfolioValuationSnapshotModel>,
    selectedIndex: Int,
    showResale: Boolean,
    showReplacement: Boolean,
    showCostBasis: Boolean,
    currencyCode: String,
    onSelectIndex: (Int) -> Unit,
) {
    val resaleColor = MaterialTheme.colorScheme.primary
    val replacementColor = MaterialTheme.colorScheme.tertiary
    val costColor = MaterialTheme.colorScheme.secondary
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
    val guideColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
    val surfaceBg = MaterialTheme.colorScheme.surface

    val maxValue =
        remember(snapshots, showResale, showReplacement, showCostBasis) {
            val maxMetric =
                snapshots.maxOfOrNull { snap ->
                    max(
                        if (showResale) snap.totalResaleValue else 0.0,
                        max(
                            if (showReplacement) snap.totalReplacementValue else 0.0,
                            if (showCostBasis) snap.totalCostBasis else 0.0,
                        ),
                    )
                } ?: 0.0
            if (maxMetric <= 0.0) 1.0 else maxMetric * 1.1
        }

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().height(150.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.width(78.dp).height(150.dp).padding(end = 6.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End,
            ) {
                Text(
                    text = "$currencyCode ${formatTwoDecimals(maxValue)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = "$currencyCode ${formatTwoDecimals(maxValue / 2.0)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = "$currencyCode 0.00",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Canvas(
                modifier =
                    Modifier
                        .weight(1f)
                        .height(150.dp)
                        .pointerInput(snapshots) {
                            detectTapGestures { offset ->
                                if (snapshots.isEmpty()) return@detectTapGestures
                                val idx =
                                    if (snapshots.size == 1) {
                                        0
                                    } else {
                                        val padX = 12f
                                        val plotW = (size.width - padX * 2f).coerceAtLeast(1f)
                                        val frac = ((offset.x - padX) / plotW).coerceIn(0f, 1f)
                                        (frac * (snapshots.size - 1)).roundToInt()
                                    }
                                onSelectIndex(idx.coerceIn(0, snapshots.lastIndex))
                            }
                        },
            ) {
                val padX = 12.dp.toPx()
                val padY = 10.dp.toPx()
                val plotWidth = (size.width - padX * 2f).coerceAtLeast(1f)
                val plotHeight = (size.height - padY * 2f).coerceAtLeast(1f)

                // Horizontal grid lines
                listOf(0f, 0.5f, 1f).forEach { frac ->
                    val y = padY + plotHeight * frac
                    drawLine(
                        color = gridColor,
                        start = Offset(padX, y),
                        end = Offset(padX + plotWidth, y),
                        strokeWidth = 1.dp.toPx(),
                    )
                }

                fun xFor(index: Int): Float =
                    if (snapshots.size <= 1) {
                        padX + plotWidth / 2f
                    } else {
                        padX + (plotWidth * index / (snapshots.size - 1).toFloat())
                    }

                fun yFor(value: Double): Float {
                    val ratio = (value / maxValue).coerceIn(0.0, 1.0).toFloat()
                    return padY + plotHeight * (1f - ratio)
                }

                // Vertical selection guide
                val selX = xFor(selectedIndex.coerceIn(0, snapshots.lastIndex))
                drawLine(
                    color = guideColor,
                    start = Offset(selX, padY),
                    end = Offset(selX, padY + plotHeight),
                    strokeWidth = 1.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f)),
                )

                if (showCostBasis) {
                    drawSeriesLine(
                        points = snapshots.mapIndexed { i, s -> Offset(xFor(i), yFor(s.totalCostBasis)) },
                        color = costColor,
                        selectedIndex = selectedIndex,
                        surfaceBg = surfaceBg,
                        dashed = true,
                    )
                }
                if (showReplacement) {
                    drawSeriesLine(
                        points = snapshots.mapIndexed { i, s -> Offset(xFor(i), yFor(s.totalReplacementValue)) },
                        color = replacementColor,
                        selectedIndex = selectedIndex,
                        surfaceBg = surfaceBg,
                        dashed = false,
                    )
                }
                if (showResale) {
                    val resalePts = snapshots.mapIndexed { i, s -> Offset(xFor(i), yFor(s.totalResaleValue)) }
                    if (resalePts.size >= 2) {
                        val fillPath =
                            Path().apply {
                                moveTo(resalePts.first().x, padY + plotHeight)
                                resalePts.forEach { lineTo(it.x, it.y) }
                                lineTo(resalePts.last().x, padY + plotHeight)
                                close()
                            }
                        drawPath(fillPath, color = resaleColor.copy(alpha = 0.12f))
                    }
                    drawSeriesLine(
                        points = resalePts,
                        color = resaleColor,
                        selectedIndex = selectedIndex,
                        surfaceBg = surfaceBg,
                        dashed = false,
                    )
                }
            }
        }

        // X-axis date labels
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 78.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = snapshots.first().snapshotDate,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (snapshots.size >= 3) {
                Text(
                    text = snapshots[snapshots.size / 2].snapshotDate,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (snapshots.size >= 2) {
                Text(
                    text = snapshots.last().snapshotDate,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

private fun DrawScope.drawSeriesLine(
    points: List<Offset>,
    color: Color,
    selectedIndex: Int,
    surfaceBg: Color,
    dashed: Boolean,
) {
    if (points.isEmpty()) return
    if (points.size >= 2) {
        val path =
            Path().apply {
                moveTo(points.first().x, points.first().y)
                points.drop(1).forEach { lineTo(it.x, it.y) }
            }
        drawPath(
            path = path,
            color = color,
            style =
                Stroke(
                    width = 2.dp.toPx(),
                    cap = StrokeCap.Round,
                    pathEffect = if (dashed) PathEffect.dashPathEffect(floatArrayOf(8f, 6f)) else null,
                ),
        )
    }
    points.forEachIndexed { idx, pt ->
        val isSelected = idx == selectedIndex
        if (isSelected) {
            drawCircle(color = surfaceBg, radius = 6.dp.toPx(), center = pt)
            drawCircle(color = color, radius = 4.5.dp.toPx(), center = pt)
        } else if (points.size <= 31) {
            drawCircle(color = color, radius = 2.5.dp.toPx(), center = pt)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName")
private fun SelectedSnapshotDetailBar(
    snapshot: PortfolioValuationSnapshotModel,
    index: Int,
    totalCount: Int,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onDelete: () -> Unit,
) {
    val curr = snapshot.currencyCode
    val gainLoss = snapshot.unrealizedGainLoss
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = snapshot.snapshotDate,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(4.dp),
                    ) {
                        Text(
                            text = snapshot.triggerSource.displayLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                        )
                    }
                    val noteText = snapshot.notes
                    if (!noteText.isNullOrBlank()) {
                        Text(
                            text = noteText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    val resaleFormatted = formatTwoDecimals(snapshot.totalResaleValue)
                    val keyFormatted = formatTwoDecimals(snapshot.keyResaleValue)
                    val bulkFormatted = formatTwoDecimals(snapshot.bulkResaleValue)
                    Text(
                        text = "Resale: $curr $resaleFormatted (Key $keyFormatted / Bulk $bulkFormatted)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = "Replacement: $curr ${formatTwoDecimals(snapshot.totalReplacementValue)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.tertiary,
                    )
                    Text(
                        text = "Cost: $curr ${formatTwoDecimals(snapshot.totalCostBasis)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "Unrealized: ${formatSignedMoney(gainLoss, curr)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (gainLoss >= 0.0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                    )
                    Text(
                        text = "Items: ${snapshot.valuedCount}/${snapshot.ownedCount} (${snapshot.coveragePercent}%)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                if (totalCount > 1) {
                    IconButton(onClick = onPrevious, enabled = index > 0, modifier = Modifier.size(30.dp)) {
                        Icon(
                            Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                            contentDescription = "Previous snapshot",
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Text(
                        text = "${index + 1}/$totalCount",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    IconButton(onClick = onNext, enabled = index < totalCount - 1, modifier = Modifier.size(30.dp)) {
                        Icon(
                            Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                            contentDescription = "Next snapshot",
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(30.dp)) {
                    Icon(
                        Icons.Outlined.Delete,
                        contentDescription = "Delete snapshot",
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }
}

@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName")
private fun RecordSnapshotDialog(
    todayIso: String?,
    onDismiss: () -> Unit,
    onConfirm: (notes: String?) -> Unit,
) {
    var notesText by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Record Portfolio Snapshot") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Save today's (${todayIso ?: "current"}) portfolio Resale, Replacement, and Cost Basis totals to your trend history.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = notesText,
                    onValueChange = { notesText = it },
                    label = { Text("Note (optional)") },
                    placeholder = { Text("e.g. After SG 2026 update") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(notesText.trim().takeIf { it.isNotEmpty() }) }) {
                Text("Save Snapshot")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

private fun formatSignedMoney(
    amount: Double,
    currencyCode: String,
): String {
    val sign = if (amount >= 0.0) "+" else "-"
    return "$sign$currencyCode ${formatTwoDecimals(abs(amount))}"
}

private fun formatSignedPercent(percent: Double): String {
    val sign = if (percent >= 0.0) "+" else ""
    return "$sign$percent%"
}

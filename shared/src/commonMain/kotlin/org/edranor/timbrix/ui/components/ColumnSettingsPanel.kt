package org.edranor.timbrix.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FormatAlignLeft
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DragIndicator
import androidx.compose.material.icons.filled.FormatAlignCenter
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.edranor.timbrix.presentation.CatalogColumn
import org.edranor.timbrix.presentation.ColumnAlignment
import org.edranor.timbrix.theme.Dimens
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

/**
 * A dialog allowing users to select which columns to display in the Catalog Table.
 *
 * @param visibleColumns The list of currently active columns.
 * @param availableColumns The list of all available columns to select from.
 * @param onColumnToggle Callback invoked when a column's visibility is toggled.
 * @param onColumnReorder Callback invoked when a column is dragged to reorder.
 * @param onDismiss Callback invoked to close the dialog.
 */
data class ColumnSettingsState(
    val visibleColumns: List<CatalogColumn>,
    val availableColumns: List<CatalogColumn>,
    val columnAlignments: Map<String, ColumnAlignment> = emptyMap(),
    val columnWeights: Map<String, Float> = emptyMap(),
)

data class ColumnSettingsEvents(
    val onToggle: (CatalogColumn) -> Unit,
    val onAlignmentToggle: (CatalogColumn) -> Unit,
    val onWeightChange: (CatalogColumn, Float) -> Unit,
    val onReorder: (from: Int, to: Int) -> Unit,
    val onToggleSide: () -> Unit,
    val onClose: () -> Unit,
)

@Suppress("FunctionName", "ktlint:standard:function-naming")
@Composable
fun ColumnSettingsPanel(
    state: ColumnSettingsState,
    events: ColumnSettingsEvents,
) {
    Card(
        modifier = Modifier.width(350.dp).fillMaxHeight(),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
        shape = androidx.compose.foundation.shape.RoundedCornerShape(0.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(modifier = Modifier.padding(Dimens.paddingMedium)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = Dimens.paddingMedium),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Select Columns",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = events.onToggleSide) {
                    Icon(imageVector = Icons.Default.SwapHoriz, contentDescription = "Switch Sides")
                }
                IconButton(onClick = events.onClose) {
                    Icon(imageVector = Icons.Default.Close, contentDescription = "Close")
                }
            }

            val lazyListState = rememberLazyListState()
            val reorderableState =
                rememberReorderableLazyListState(lazyListState) { from, to ->
                    events.onReorder(from.index, to.index)
                }

            Text(
                text = "Drag to reorder. Scroll to view more.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = Dimens.paddingSmall),
            )

            LazyColumn(
                state = lazyListState,
                modifier = Modifier.weight(1f),
            ) {
                items(state.availableColumns, key = { it.id }) { column ->
                    ReorderableItem(reorderableState, key = column.id) { isDragging ->
                        val isChecked = state.visibleColumns.contains(column)
                        val weight = state.columnWeights[column.id] ?: column.weight
                        val align = state.columnAlignments[column.id] ?: column.alignment

                        ColumnSettingsRow(
                            column = column,
                            isChecked = isChecked,
                            weight = weight,
                            align = align,
                            isDragging = isDragging,
                            dragHandleModifier = Modifier.draggableHandle(),
                            onColumnToggle = events.onToggle,
                            onColumnWeightChange = events.onWeightChange,
                            onColumnAlignmentToggle = events.onAlignmentToggle,
                        )
                    }
                }
            }
        }
    }
}

@Suppress("FunctionName", "ktlint:standard:function-naming")
@Composable
private fun ColumnSettingsRow(
    column: CatalogColumn,
    isChecked: Boolean,
    weight: Float,
    align: ColumnAlignment,
    isDragging: Boolean,
    dragHandleModifier: Modifier,
    onColumnToggle: (CatalogColumn) -> Unit,
    onColumnWeightChange: (CatalogColumn, Float) -> Unit,
    onColumnAlignmentToggle: (CatalogColumn) -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .background(if (isDragging) MaterialTheme.colorScheme.surfaceVariant else Color.Transparent)
                .toggleable(
                    value = isChecked,
                    role = Role.Checkbox,
                    onValueChange = { onColumnToggle(column) },
                )
                .padding(vertical = Dimens.paddingSmall),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Default.DragIndicator,
            contentDescription = "Drag to reorder",
            modifier = dragHandleModifier.padding(end = Dimens.paddingSmall),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Checkbox(
            checked = isChecked,
            onCheckedChange = null,
        )
        Text(
            text = column.title,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f).padding(start = Dimens.paddingSmall, end = Dimens.paddingSmall),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )

        if (isChecked) {
            androidx.compose.material3.Slider(
                value = weight,
                onValueChange = { onColumnWeightChange(column, it) },
                valueRange = 0.2f..3.0f,
                modifier = Modifier.width(80.dp).height(24.dp).padding(end = Dimens.paddingSmall),
            )
        }

        IconButton(onClick = { onColumnAlignmentToggle(column) }) {
            if (align == ColumnAlignment.Center) {
                Icon(
                    imageVector = Icons.Default.FormatAlignCenter,
                    contentDescription = "Center Aligned",
                    tint = MaterialTheme.colorScheme.primary,
                )
            } else {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.FormatAlignLeft,
                    contentDescription = "Left Aligned",
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

package org.edranor.timbrix.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DragIndicator
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import org.edranor.timbrix.presentation.CatalogColumn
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
@Suppress("FunctionName", "ktlint:standard:function-naming")
@Composable
fun ColumnSelectionDialog(
    visibleColumns: List<CatalogColumn>,
    availableColumns: List<CatalogColumn>,
    onColumnToggle: (CatalogColumn) -> Unit,
    onColumnReorder: (from: Int, to: Int) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Select Columns", style = MaterialTheme.typography.titleLarge) },
        text = {
            val lazyListState = rememberLazyListState()
            val reorderableState =
                rememberReorderableLazyListState(lazyListState) { from, to ->
                    onColumnReorder(from.index, to.index)
                }

            Column {
                Text(
                    text = "Drag to reorder. Scroll to view more.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = Dimens.paddingSmall),
                )

                LazyColumn(
                    state = lazyListState,
                    modifier = Modifier.fillMaxWidth().heightIn(max = 400.dp),
                ) {
                    items(availableColumns, key = { it.id }) { column ->
                        ReorderableItem(reorderableState, key = column.id) { isDragging ->
                            val isChecked = visibleColumns.contains(column)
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
                                    modifier = Modifier.draggableHandle().padding(end = Dimens.paddingSmall),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Checkbox(
                                    checked = isChecked,
                                    onCheckedChange = null,
                                )
                                Text(
                                    text = column.title,
                                    style = MaterialTheme.typography.bodyLarge,
                                    modifier = Modifier.padding(start = Dimens.paddingSmall),
                                )
                            } // closes Row
                        } // closes ReorderableItem
                    } // closes items
                } // closes LazyColumn
            } // closes Column
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Done")
            }
        },
    )
}

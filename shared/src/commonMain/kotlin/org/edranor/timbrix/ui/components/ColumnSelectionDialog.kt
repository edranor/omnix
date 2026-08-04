package org.edranor.timbrix.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import org.edranor.timbrix.presentation.CatalogColumn
import org.edranor.timbrix.theme.Dimens

/**
 * A dialog allowing users to select which columns to display in the Catalog Table.
 *
 * @param visibleColumns The list of currently active columns.
 * @param availableColumns The list of all available columns to select from.
 * @param onColumnToggle Callback invoked when a column's visibility is toggled.
 * @param onDismiss Callback invoked to close the dialog.
 */
@Suppress("FunctionName", "ktlint:standard:function-naming")
@Composable
fun ColumnSelectionDialog(
    visibleColumns: List<CatalogColumn>,
    availableColumns: List<CatalogColumn>,
    onColumnToggle: (CatalogColumn) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Select Columns", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                for (column in availableColumns) {
                    val isChecked = visibleColumns.contains(column)
                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .toggleable(
                                    value = isChecked,
                                    role = Role.Checkbox,
                                    onValueChange = { onColumnToggle(column) },
                                )
                                .padding(vertical = Dimens.paddingSmall),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(
                            checked = isChecked,
                            onCheckedChange = null,
                        )
                        Text(
                            text = column.title,
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.padding(start = Dimens.paddingSmall),
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Done")
            }
        },
    )
}

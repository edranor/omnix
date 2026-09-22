package org.edranor.omnix.feature.catalog.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.edranor.omnix.feature.catalog.ui.FormulaEditorDialog
import org.edranor.omnix.theme.Dimens
import org.edranor.omnix.ui.components.TooltipIconButton
import org.edranor.omnix.ui.components.table.TableColumn

/**
 * Dropdown selector and formula editor trigger for a single gallery caption slot.
 *
 * @param label The label for the caption (e.g. "Primary Caption").
 * @param currentFieldId The ID of the currently selected column or custom expression.
 * @param availableColumns The list of available columns to select from.
 * @param onFieldIdChange Callback when a new column ID or expression is selected.
 * @param modifier The layout modifier.
 */
@Composable
fun GalleryCaptionSelector(
    label: String,
    currentFieldId: String?,
    availableColumns: List<TableColumn>,
    onFieldIdChange: (String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    var showFormulaEditor by remember { mutableStateOf(false) }

    val currentCaptionCol = availableColumns.find { it.id == currentFieldId }
    val captionText = currentCaptionCol?.title ?: currentFieldId ?: "None"

    Column(modifier = modifier.fillMaxWidth()) {
        Text(label, style = MaterialTheme.typography.bodyMedium)

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Dimens.paddingSmall),
        ) {
            Box(modifier = Modifier.weight(1f)) {
                OutlinedButton(
                    onClick = { expanded = true },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(captionText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                DropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false },
                    modifier = Modifier.heightIn(max = 400.dp),
                ) {
                    DropdownMenuItem(
                        text = { Text("None") },
                        onClick = {
                            onFieldIdChange(null)
                            expanded = false
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("Custom Expression...") },
                        onClick = {
                            expanded = false
                            showFormulaEditor = true
                        },
                        leadingIcon = {
                            Icon(
                                Icons.Outlined.Code,
                                contentDescription = null,
                            )
                        },
                    )
                    HorizontalDivider()
                    val sortedCols =
                        remember(availableColumns) {
                            availableColumns.sortedBy { it.title.lowercase() }
                        }
                    sortedCols.forEach { col ->
                        DropdownMenuItem(
                            text = { Text(col.title) },
                            onClick = {
                                onFieldIdChange(col.id)
                                expanded = false
                            },
                        )
                    }
                }
            }

            TooltipIconButton(
                text = "Expression Builder",
                onClick = { showFormulaEditor = true },
            ) {
                Icon(
                    Icons.Outlined.Code,
                    contentDescription = "Expression Builder",
                )
            }
        }

        if (showFormulaEditor) {
            FormulaEditorDialog(
                initialTemplate = currentFieldId ?: "",
                availableFields = availableColumns.map { it.title }.sortedBy { it.lowercase() },
                title = "$label Expression Builder",
                onDismissRequest = { showFormulaEditor = false },
                onSave = { newFormula ->
                    onFieldIdChange(newFormula.takeIf { it.isNotBlank() })
                    showFormulaEditor = false
                },
            )
        }
    }
}

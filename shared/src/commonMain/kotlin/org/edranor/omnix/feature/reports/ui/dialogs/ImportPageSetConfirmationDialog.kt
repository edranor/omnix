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

package org.edranor.omnix.feature.reports.ui.dialogs

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import org.edranor.omnix.feature.reports.domain.PageSetImportPreview
import org.edranor.omnix.theme.Dimens

/**
 * Confirmation dialog presenting page set preview details before importing into the database.
 *
 * @param preview Metadata preview including name collision adjustments and item counts.
 * @param onDismiss Callback invoked when the user cancels the import.
 * @param onConfirm Callback invoked with the decision to import missing catalog items.
 */
@Composable
fun ImportPageSetConfirmationDialog(
    preview: PageSetImportPreview,
    onDismiss: () -> Unit,
    onConfirm: (importMissingCatalogItems: Boolean) -> Unit,
) {
    var importMissingCatalogItems by remember { mutableStateOf(preview.hasEmbeddedItems) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Import Page Set") },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = preview.proposedName,
                    style = MaterialTheme.typography.titleMedium,
                )
                if (preview.proposedName != preview.originalName) {
                    Spacer(modifier = Modifier.height(Dimens.spacingSmall))
                    Text(
                        text = "Renamed from \"${preview.originalName}\" to prevent collision.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }

                Spacer(modifier = Modifier.height(Dimens.spacingSmall))
                Text(
                    text = "${preview.pageCount} pages, ${preview.totalItemsCount} visual elements",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                if (preview.hasEmbeddedItems) {
                    Spacer(modifier = Modifier.height(Dimens.spacingMedium))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Checkbox(
                            checked = importMissingCatalogItems,
                            onCheckedChange = { importMissingCatalogItems = it },
                        )
                        Text(
                            text = "Import missing catalog items (${preview.embeddedItemsCount} items bundled)",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(start = Dimens.spacingSmall),
                        )
                    }
                    Spacer(modifier = Modifier.height(Dimens.spacingSmall))
                    Text(
                        text = "Adds bundled catalog items and deduplicated images to your local catalog.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(importMissingCatalogItems) }) {
                Text("Import")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}

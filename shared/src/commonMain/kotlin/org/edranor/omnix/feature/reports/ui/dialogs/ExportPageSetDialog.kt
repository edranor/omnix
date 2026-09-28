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
import org.edranor.omnix.feature.reports.domain.PageSetExportSummary
import org.edranor.omnix.theme.Dimens

/**
 * Dialog allowing users to export a page set with optional bundled catalog items and images.
 *
 * @param summary High-level summary of the page set being exported.
 * @param onDismiss Callback invoked when the user cancels the dialog.
 * @param onExport Callback invoked with the user's choice to bundle items & images.
 */
@Composable
fun ExportPageSetDialog(
    summary: PageSetExportSummary,
    onDismiss: () -> Unit,
    onExport: (includeBundle: Boolean) -> Unit,
) {
    var includeBundle by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Export Page Set") },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = summary.pageSetName,
                    style = MaterialTheme.typography.titleMedium,
                )
                Spacer(modifier = Modifier.height(Dimens.spacingSmall))
                Text(
                    text = "${summary.pageCount} pages, ${summary.itemCount} visual items",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(Dimens.spacingMedium))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Checkbox(
                        checked = includeBundle,
                        onCheckedChange = { includeBundle = it },
                    )
                    Text(
                        text = "Include catalog items & images in export bundle",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(start = Dimens.spacingSmall),
                    )
                }

                Spacer(modifier = Modifier.height(Dimens.spacingSmall))
                Text(
                    text =
                        if (includeBundle) {
                            "Generates a standalone .omnix-pageset-bundle.json archive containing catalog items and deduplicated images for standalone portability."
                        } else {
                            "Generates a lightweight .omnix-pageset.json layout using portable catalog item locators."
                        },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            Button(onClick = { onExport(includeBundle) }) {
                Text("Export")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}

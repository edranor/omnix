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

package org.edranor.omnix.feature.catalog.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.edranor.omnix.feature.catalog.presentation.AddToAlbumViewModel
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddToAlbumDialog(
    referenceItemId: String,
    inventoryItemId: String? = null,
    onDismiss: () -> Unit,
    onSuccess: () -> Unit,
    viewModel: AddToAlbumViewModel = koinViewModel(),
) {
    val albums by viewModel.albums.collectAsState()
    val pages by viewModel.pages.collectAsState()
    val selectedAlbum by viewModel.selectedAlbum.collectAsState()
    val selectedPage by viewModel.selectedPage.collectAsState()
    val isConfirmMode by viewModel.isConfirmMode.collectAsState()

    var albumDropdownExpanded by remember { mutableStateOf(false) }
    var pageDropdownExpanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add to Album") },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                val currentAlbum = selectedAlbum
                val currentPage = selectedPage
                if (isConfirmMode && currentAlbum != null && currentPage != null) {
                    val pTitle = currentPage.title.takeUnless { it.isNullOrBlank() } ?: "Page ${currentPage.sequence}"
                    Text("Add item to:")
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Album: ${currentAlbum.name}\nPage: $pTitle",
                        style = androidx.compose.material3.MaterialTheme.typography.bodyLarge,
                        fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                    )
                } else {
                    Text("Select an album and a page to add this item to.")
                    Spacer(modifier = Modifier.height(16.dp))

                    ExposedDropdownMenuBox(
                        expanded = albumDropdownExpanded,
                        onExpandedChange = { albumDropdownExpanded = it },
                    ) {
                        OutlinedTextField(
                            value = selectedAlbum?.name ?: "Select Album",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Album") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = albumDropdownExpanded) },
                            modifier =
                                Modifier.menuAnchor(
                                    type = androidx.compose.material3.ExposedDropdownMenuAnchorType.PrimaryNotEditable,
                                ).fillMaxWidth(),
                        )
                        ExposedDropdownMenu(
                            expanded = albumDropdownExpanded,
                            onDismissRequest = { albumDropdownExpanded = false },
                        ) {
                            albums.forEach { album ->
                                DropdownMenuItem(
                                    text = { Text(album.name) },
                                    onClick = {
                                        viewModel.selectAlbum(album.id)
                                        albumDropdownExpanded = false
                                    },
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    ExposedDropdownMenuBox(
                        expanded = pageDropdownExpanded,
                        onExpandedChange = { pageDropdownExpanded = it },
                    ) {
                        val selPageTitle = selectedPage?.title.takeUnless { it.isNullOrBlank() } ?: "Page ${selectedPage?.sequence ?: ""}"
                        OutlinedTextField(
                            value = if (selectedPage != null) selPageTitle else "Select Page",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Page") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = pageDropdownExpanded) },
                            modifier =
                                Modifier.menuAnchor(
                                    type = androidx.compose.material3.ExposedDropdownMenuAnchorType.PrimaryNotEditable,
                                ).fillMaxWidth(),
                            enabled = pages.isNotEmpty(),
                        )
                        ExposedDropdownMenu(
                            expanded = pageDropdownExpanded,
                            onDismissRequest = { pageDropdownExpanded = false },
                        ) {
                            pages.forEach { page ->
                                val pTitle = page.title.takeUnless { it.isNullOrBlank() } ?: "Page ${page.sequence}"
                                DropdownMenuItem(
                                    text = { Text(pTitle) },
                                    onClick = {
                                        viewModel.selectPage(page.id)
                                        pageDropdownExpanded = false
                                    },
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (isConfirmMode) {
                Button(
                    onClick = {
                        viewModel.addReferenceItemToPage(referenceItemId, inventoryItemId) {
                            onSuccess()
                            onDismiss()
                        }
                    },
                ) {
                    Text("Add")
                }
            } else {
                Button(
                    onClick = {
                        viewModel.addReferenceItemToPage(referenceItemId, inventoryItemId) {
                            onSuccess()
                            onDismiss()
                        }
                    },
                    enabled = selectedAlbum != null && selectedPage != null,
                ) {
                    Text("Add")
                }
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (isConfirmMode) {
                    OutlinedButton(onClick = { viewModel.enterSelectionMode() }) {
                        Text("Change Album/Page")
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text("Cancel")
                }
            }
        },
    )
}

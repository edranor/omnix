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
import org.edranor.omnix.feature.catalog.presentation.AddToPageSetViewModel
import org.koin.compose.viewmodel.koinViewModel

/**
 * Dialog allowing users to select a page set and page to place one or multiple catalog items on.
 *
 * @param referenceItemId The ID of a single reference item to add, if not using batch items.
 * @param referenceItemIds Optional list of reference item IDs for batch additions.
 * @param onDismiss Callback invoked when the user cancels or dismisses the dialog.
 * @param onSuccess Callback invoked when the item(s) are successfully added to the page.
 * @param viewModel The view model managing page set and page selection state.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddToPageSetDialog(
    referenceItemId: String = "",
    referenceItemIds: List<String>? = null,
    onDismiss: () -> Unit,
    onSuccess: () -> Unit,
    viewModel: AddToPageSetViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val pageSets = state.pageSets
    val pages = state.pages
    val selectedPageSet = state.selectedPageSet
    val selectedPage = state.selectedPage
    val isConfirmMode = state.isConfirmMode

    var pageSetDropdownExpanded by remember { mutableStateOf(false) }
    var pageDropdownExpanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add to Page Set") },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                val currentPageSet = selectedPageSet
                val currentPage = selectedPage
                if (isConfirmMode && currentPageSet != null && currentPage != null) {
                    val pTitle = currentPage.title.takeUnless { it.isNullOrBlank() } ?: "Page ${currentPage.sequence}"
                    val promptText = if (referenceItemIds != null) "Add ${referenceItemIds.size} items to:" else "Add item to:"
                    Text(promptText)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Page Set: ${currentPageSet.name}\nPage: $pTitle",
                        style = androidx.compose.material3.MaterialTheme.typography.bodyLarge,
                        fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                    )
                } else {
                    val helpText =
                        if (referenceItemIds != null) {
                            "Select a page set and a page to add ${referenceItemIds.size} items to."
                        } else {
                            "Select a page set and a page to add this item to."
                        }
                    Text(helpText)
                    Spacer(modifier = Modifier.height(16.dp))

                    ExposedDropdownMenuBox(
                        expanded = pageSetDropdownExpanded,
                        onExpandedChange = { pageSetDropdownExpanded = it },
                    ) {
                        OutlinedTextField(
                            value = selectedPageSet?.name ?: "Select Page Set",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Page Set") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = pageSetDropdownExpanded) },
                            modifier =
                                Modifier.menuAnchor(
                                    type = androidx.compose.material3.ExposedDropdownMenuAnchorType.PrimaryNotEditable,
                                ).fillMaxWidth(),
                        )
                        ExposedDropdownMenu(
                            expanded = pageSetDropdownExpanded,
                            onDismissRequest = { pageSetDropdownExpanded = false },
                        ) {
                            pageSets.forEach { pageSet ->
                                DropdownMenuItem(
                                    text = { Text(pageSet.name) },
                                    onClick = {
                                        viewModel.selectPageSet(pageSet.id)
                                        pageSetDropdownExpanded = false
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
            val onAddAction = {
                if (referenceItemIds != null) {
                    viewModel.addMultipleItemsToPage(referenceItemIds) {
                        onSuccess()
                        onDismiss()
                    }
                } else {
                    viewModel.addReferenceItemToPage(referenceItemId) {
                        onSuccess()
                        onDismiss()
                    }
                }
            }
            if (isConfirmMode) {
                Button(onClick = onAddAction) {
                    Text("Add")
                }
            } else {
                Button(
                    onClick = onAddAction,
                    enabled = selectedPageSet != null && selectedPage != null,
                ) {
                    Text("Add")
                }
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (isConfirmMode) {
                    OutlinedButton(onClick = { viewModel.enterSelectionMode() }) {
                        Text("Change Page Set/Page")
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text("Cancel")
                }
            }
        },
    )
}

/**
 * Deprecated alias for backwards compatibility.
 */
@Deprecated("Use AddToPageSetDialog instead")
@Composable
fun AddToAlbumDialog(
    referenceItemId: String = "",
    inventoryItemId: String? = null,
    itemsToAdd: List<Pair<String, String?>>? = null,
    onDismiss: () -> Unit,
    onSuccess: () -> Unit,
    viewModel: AddToPageSetViewModel = koinViewModel(),
) {
    AddToPageSetDialog(
        referenceItemId = referenceItemId,
        referenceItemIds = itemsToAdd?.map { it.first },
        onDismiss = onDismiss,
        onSuccess = onSuccess,
        viewModel = viewModel,
    )
}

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

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import org.edranor.omnix.feature.catalog.presentation.AddToPageSetViewModel
import org.edranor.omnix.theme.Dimens
import org.edranor.omnix.ui.components.DesktopDropdownField
import org.edranor.omnix.ui.components.TooltipIconButton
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

    val itemCount = referenceItemIds?.size ?: 1
    val subtitleText =
        if (itemCount > 1) {
            "Place $itemCount items on album page"
        } else {
            "Place item on album page"
        }

    Dialog(
        onDismissRequest = onDismiss,
        properties =
            DialogProperties(
                usePlatformDefaultWidth = false,
                dismissOnClickOutside = false,
            ),
    ) {
        Surface(
            modifier =
                Modifier
                    .width(500.dp)
                    .heightIn(max = 600.dp)
                    .padding(16.dp),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 8.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Header
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Add to Page Set",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = subtitleText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    TooltipIconButton(
                        text = "Close",
                        onClick = onDismiss,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Close",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                // Content Body
                Column(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState())
                            .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    val currentPageSet = selectedPageSet
                    val currentPage = selectedPage
                    if (isConfirmMode && currentPageSet != null && currentPage != null) {
                        val pName =
                            currentPage.name.takeUnless { it.isNullOrBlank() }
                                ?: "Page ${currentPage.sequence}"

                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier.size(36.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Outlined.AutoStories,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.width(12.dp))

                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    val promptText =
                                        if (referenceItemIds != null) {
                                            "Add ${referenceItemIds.size} items to:"
                                        } else {
                                            "Add item to:"
                                        }
                                    Text(
                                        text = promptText,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Text(
                                        text = "Page Set: ${currentPageSet.name}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Text(
                                        text = "Page: $pName",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Medium,
                                    )
                                }
                            }
                        }
                    } else {
                        val helpText =
                            if (referenceItemIds != null) {
                                "Select a target page set and page to place ${referenceItemIds.size} items."
                            } else {
                                "Select a target page set and page to place this item."
                            }
                        Text(
                            text = helpText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )

                        DesktopDropdownField(
                            label = "Page Set *",
                            value = selectedPageSet?.name ?: "Select Page Set",
                            expanded = pageSetDropdownExpanded,
                            onExpandedChange = { pageSetDropdownExpanded = it },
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

                        val selPageName =
                            selectedPage?.name.takeUnless { it.isNullOrBlank() }
                                ?: if (selectedPage != null) "Page ${selectedPage?.sequence ?: ""}" else "Select Page"

                        DesktopDropdownField(
                            label = "Page *",
                            value = selPageName,
                            expanded = pageDropdownExpanded,
                            onExpandedChange = { pageDropdownExpanded = it },
                            readOnly = pages.isEmpty(),
                            helperText =
                                if (pages.isEmpty() && selectedPageSet != null) {
                                    "This page set has no pages yet."
                                } else {
                                    null
                                },
                        ) {
                            pages.forEach { page ->
                                val pName = page.name.takeUnless { it.isNullOrBlank() } ?: "Page ${page.sequence}"
                                DropdownMenuItem(
                                    text = { Text(pName) },
                                    onClick = {
                                        viewModel.selectPage(page.id)
                                        pageDropdownExpanded = false
                                    },
                                )
                            }
                        }
                    }
                }

                // Pinned Footer
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (isConfirmMode) {
                            OutlinedButton(
                                onClick = { viewModel.enterSelectionMode() },
                                shape = RoundedCornerShape(8.dp),
                            ) {
                                Text("Change Page")
                            }
                            Spacer(modifier = Modifier.width(Dimens.paddingSmall))
                        }

                        OutlinedButton(
                            onClick = onDismiss,
                            shape = RoundedCornerShape(8.dp),
                        ) {
                            Text("Cancel")
                        }

                        Spacer(modifier = Modifier.width(Dimens.paddingSmall))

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

                        Button(
                            onClick = onAddAction,
                            enabled = isConfirmMode || (selectedPageSet != null && selectedPage != null),
                            shape = RoundedCornerShape(8.dp),
                        ) {
                            Text("Add")
                        }
                    }
                }
            }
        }
    }
}

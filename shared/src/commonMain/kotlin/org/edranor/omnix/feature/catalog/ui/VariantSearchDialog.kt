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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.ui.components.pageUpDownScroll

/**
 * A dialog that allows users to search the catalog for a specific reference item to set as a variant parent.
 *
 * @param onSearch A suspend function that executes the search query and returns matching reference items.
 * @param onItemSelected Callback invoked when a search result is selected, providing its source ID and reference.
 * @param onDismissRequest Callback invoked when the dialog is dismissed or canceled.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VariantSearchDialog(
    onSearch: suspend (String) -> List<ReferenceItemModel>,
    onItemSelected: (sourceId: String, sourceRef: String) -> Unit,
    onDismissRequest: () -> Unit,
) {
    var searchQuery by remember { mutableStateOf("") }
    var searchResults by remember { mutableStateOf<List<ReferenceItemModel>>(emptyList()) }
    var isSearching by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()

    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = {
            Text("Search Catalog for Variant Parent")
        },
        text = {
            Column(modifier = Modifier.fillMaxSize()) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = {
                        searchQuery = it
                        coroutineScope.launch {
                            isSearching = true
                            searchResults = onSearch(it)
                            isSearching = false
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Search by title, catalog code, or ID") },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = "Search") },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = {
                                searchQuery = ""
                                searchResults = emptyList()
                            }) {
                                Icon(Icons.Outlined.Close, contentDescription = "Clear")
                            }
                        }
                    },
                    singleLine = true,
                )

                Spacer(modifier = Modifier.height(16.dp))

                if (isSearching) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                } else if (searchResults.isEmpty() && searchQuery.isNotEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("No results found.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } else {
                    val listState = rememberLazyListState()
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize().pageUpDownScroll(listState, autoFocus = false),
                    ) {
                        items(searchResults) { item ->
                            ListItem(
                                headlineContent = { Text(item.displayTitle) },
                                supportingContent = {
                                    val variantNote = item.details["Variant Note"]?.takeIf { it.isNotBlank() }
                                    val minorVariant = item.details["Minor Variant"]?.takeIf { it.isNotBlank() }

                                    val extraInfo =
                                        buildString {
                                            if (variantNote != null) append(" • Note: $variantNote")
                                            if (minorVariant != null) append(" • Minor Var: $minorVariant")
                                        }
                                    Text(
                                        "Year: ${item.issueYear ?: "N/A"}$extraInfo • ID: ${item.dataSourceItemId} • Source: ${item.dataSourceId?.value}",
                                    )
                                },
                                modifier =
                                    Modifier.clickable {
                                        onItemSelected(
                                            item.dataSourceId?.value ?: "",
                                            item.dataSourceItemId ?: "",
                                        )
                                    },
                            )
                            HorizontalDivider()
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismissRequest) {
                Text("Cancel")
            }
        },
    )
}

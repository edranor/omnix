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

@file:Suppress("FunctionName", "ktlint:standard:function-naming")

package org.edranor.omnix.feature.catalog.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Inventory
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.edranor.omnix.feature.catalog.domain.CollectibleSetItemModel
import org.edranor.omnix.feature.catalog.domain.CollectibleSetModel
import org.edranor.omnix.feature.catalog.domain.CollectibleSetValuationModel
import org.edranor.omnix.feature.catalog.domain.SavedDatasetModel
import org.edranor.omnix.feature.catalog.domain.SetCompletenessEvaluator
import org.edranor.omnix.feature.catalog.domain.SetCompletenessResult
import org.edranor.omnix.feature.catalog.domain.SuggestedSetCandidate
import org.edranor.omnix.feature.catalog.presentation.SetsViewModel
import org.edranor.omnix.feature.referencedata.domain.CategoryModel
import org.koin.compose.viewmodel.koinViewModel

/**
 * Screen displaying collectible sets, series, completeness indicators,
 * valuations, and auto-discovery review queue.
 *
 * @param onBack Callback invoked to navigate back to the previous screen.
 * @param initialCategoryId Optional initial category ID to filter sets by.
 * @param onViewInCatalog Optional callback to view set items in Catalog.
 * @param onViewInInventory Optional callback to view set items in Inventory.
 * @param viewModel Injected [SetsViewModel].
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SetsScreen(
    onBack: () -> Unit,
    initialCategoryId: String? = null,
    onViewInCatalog: ((CollectibleSetModel) -> Unit)? = null,
    onViewInInventory: ((CollectibleSetModel) -> Unit)? = null,
    viewModel: SetsViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val onLoadImageBlob: suspend (String) -> ByteArray? =
        remember(viewModel) {
            { id -> viewModel.loadImageBlob(id) }
        }

    androidx.compose.runtime.LaunchedEffect(Unit) {
        viewModel.onIntent(SetsViewModel.Intent.Refresh)
    }

    androidx.compose.runtime.LaunchedEffect(initialCategoryId) {
        if (initialCategoryId != null) {
            viewModel.onIntent(SetsViewModel.Intent.SelectCategory(initialCategoryId))
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text("Sets")
                        CategoryFilterSelector(
                            categories = state.categories,
                            selectedCategoryId = state.selectedCategoryId,
                            onCategorySelected = { viewModel.onIntent(SetsViewModel.Intent.SelectCategory(it)) },
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                        )
                    }
                },
                actions = {
                    Button(
                        onClick = { viewModel.onIntent(SetsViewModel.Intent.RunDiscovery) },
                        enabled = !state.isRunningDiscovery,
                    ) {
                        if (state.isRunningDiscovery) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary,
                            )
                            Spacer(Modifier.width(6.dp))
                        } else {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                        }
                        Text("Discover Sets")
                    }
                    Spacer(Modifier.width(8.dp))
                    OutlinedButton(
                        onClick = {
                            viewModel.onIntent(
                                SetsViewModel.Intent.SetEditingSet(
                                    CollectibleSetModel(
                                        id = "",
                                        categoryId = state.selectedCategoryId ?: state.categories.firstOrNull()?.id ?: "",
                                        name = "",
                                    ),
                                ),
                            )
                        },
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("New Set")
                    }
                    Spacer(Modifier.width(8.dp))
                },
            )
        },
    ) { paddingValues ->
        Box(
            modifier = Modifier.fillMaxSize().padding(paddingValues),
        ) {
            var setToDelete by remember { mutableStateOf<CollectibleSetModel?>(null) }

            if (state.isLoading) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            } else if (state.sets.isEmpty()) {
                EmptySetsPlaceholder(
                    onDiscover = { viewModel.onIntent(SetsViewModel.Intent.RunDiscovery) },
                    modifier = Modifier.align(Alignment.Center),
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(state.sets, key = { it.set.id }) { completenessResult ->
                        SetCard(
                            result = completenessResult,
                            onClick = { viewModel.onIntent(SetsViewModel.Intent.SelectSet(completenessResult.set.id)) },
                            onViewInCatalog = onViewInCatalog,
                            onViewInInventory = onViewInInventory,
                            onEdit = { viewModel.onIntent(SetsViewModel.Intent.SetEditingSet(completenessResult.set)) },
                            onDelete = { setToDelete = completenessResult.set },
                        )
                    }
                }
            }

            // Error snackbar / alert
            state.appError?.let { err ->
                AlertDialog(
                    onDismissRequest = { viewModel.onIntent(SetsViewModel.Intent.ClearError) },
                    title = { Text("Error") },
                    text = { Text(err) },
                    confirmButton = {
                        TextButton(onClick = { viewModel.onIntent(SetsViewModel.Intent.ClearError) }) {
                            Text("OK")
                        }
                    },
                )
            }

            // Discovered Sets Review Sheet
            if (state.isDiscoveryQueueOpen) {
                DiscoveryQueueDialog(
                    queue = state.discoveryQueue,
                    onConfirm = { candidate, items ->
                        viewModel.onIntent(SetsViewModel.Intent.ConfirmCandidate(candidate, items))
                    },
                    onDismissCandidate = { candidate ->
                        viewModel.onIntent(SetsViewModel.Intent.DismissCandidate(candidate))
                    },
                    onClose = { viewModel.onIntent(SetsViewModel.Intent.CloseDiscoveryQueue) },
                    onLoadImageBlob = onLoadImageBlob,
                )
            }

            // Selected Set Details Sheet
            state.selectedSet?.let { selSet ->
                SetDetailsDialog(
                    set = selSet,
                    items = state.selectedSetItems,
                    valuations = state.selectedSetValuations,
                    allocatedValues = state.allocatedValues,
                    onClose = { viewModel.onIntent(SetsViewModel.Intent.SelectSet(null)) },
                    onEdit = { viewModel.onIntent(SetsViewModel.Intent.SetEditingSet(selSet)) },
                    onDelete = { setToDelete = selSet },
                    onAddValuation = { viewModel.onIntent(SetsViewModel.Intent.SetAddingValuation(true)) },
                    onDeleteValuation = { viewModel.onIntent(SetsViewModel.Intent.DeleteValuation(it)) },
                    onRemoveItem = { viewModel.onIntent(SetsViewModel.Intent.RemoveItemFromSet(selSet.id, it)) },
                    onOpenAddFromDataset = {
                        viewModel.onIntent(SetsViewModel.Intent.SetAddingFromDataset(true))
                    },
                    onLoadImageBlob = onLoadImageBlob,
                    onViewInCatalog = onViewInCatalog,
                    onViewInInventory = onViewInInventory,
                )
            }

            // Delete Set Confirmation Dialog
            setToDelete?.let { set ->
                AlertDialog(
                    onDismissRequest = { setToDelete = null },
                    title = { Text("Delete Set") },
                    text = {
                        Text(
                            "Are you sure you want to delete \"${set.name}\"? " +
                                "This removes the set definition, but will not delete any items from your catalog.",
                        )
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                viewModel.onIntent(SetsViewModel.Intent.DeleteSet(set.id))
                                if (state.selectedSet?.id == set.id) {
                                    viewModel.onIntent(SetsViewModel.Intent.SelectSet(null))
                                }
                                setToDelete = null
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                        ) {
                            Text("Delete")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { setToDelete = null }) {
                            Text("Cancel")
                        }
                    },
                )
            }

            // Create / Edit Set Dialog
            if (state.isEditingSet && state.editingSet != null) {
                EditSetDialog(
                    set = state.editingSet!!,
                    categories = state.categories,
                    countries = state.countries,
                    onSave = { updatedSet ->
                        viewModel.onIntent(SetsViewModel.Intent.SaveSet(updatedSet))
                    },
                    onDismiss = { viewModel.onIntent(SetsViewModel.Intent.SetEditingSet(null)) },
                )
            }

            // Add Valuation Dialog
            if (state.isAddingValuation && state.selectedSet != null) {
                AddValuationDialog(
                    setId = state.selectedSet!!.id,
                    defaultCurrency = state.baseCurrency,
                    onSave = { valModel, publish ->
                        viewModel.onIntent(SetsViewModel.Intent.SaveValuation(valModel, publish))
                    },
                    onDismiss = { viewModel.onIntent(SetsViewModel.Intent.SetAddingValuation(false)) },
                )
            }

            // Add Items from Dataset Dialog
            if (state.isAddFromDatasetDialogOpen && state.selectedSet != null) {
                val targetCategory = state.selectedSet!!.categoryId
                val filteredDatasets =
                    state.savedDatasets.filter { it.categoryId.isBlank() || it.categoryId == targetCategory }
                        .ifEmpty { state.savedDatasets }
                AddFromDatasetDialog(
                    datasets = filteredDatasets,
                    onSelectDataset = { ds ->
                        viewModel.onIntent(SetsViewModel.Intent.AddItemsFromDataset(state.selectedSet!!.id, ds))
                    },
                    onDismiss = { viewModel.onIntent(SetsViewModel.Intent.SetAddingFromDataset(false)) },
                )
            }

            // Status message dialog
            state.statusMessage?.let { msg ->
                AlertDialog(
                    onDismissRequest = { viewModel.onIntent(SetsViewModel.Intent.ClearStatusMessage) },
                    title = { Text("Update Successful") },
                    text = { Text(msg) },
                    confirmButton = {
                        TextButton(onClick = { viewModel.onIntent(SetsViewModel.Intent.ClearStatusMessage) }) {
                            Text("OK")
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun SetCard(
    result: SetCompletenessResult,
    onClick: () -> Unit,
    onViewInCatalog: ((CollectibleSetModel) -> Unit)? = null,
    onViewInInventory: ((CollectibleSetModel) -> Unit)? = null,
    onEdit: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
) {
    val set = result.set
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f, fill = false)) {
                    Text(set.name, style = MaterialTheme.typography.titleMedium)
                    val subtitle =
                        buildList {
                            set.categoryName?.let { add(it) }
                            set.countryName?.let { add(it) }
                            if (set.startYear != null && set.endYear != null) {
                                add("${set.startYear}–${set.endYear}")
                            } else if (set.startYear != null) {
                                add("${set.startYear}")
                            }
                        }.joinToString(" • ")
                    if (subtitle.isNotEmpty()) {
                        Text(
                            subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                result.effectiveValuation?.let { effectiveVal ->
                    val isFull = result.isComplete && result.setValuation != null
                    val valLabel =
                        if (isFull) {
                            "Set Value: ${formatPrice(effectiveVal, result.currency)}"
                        } else {
                            "Effective: ${formatPrice(effectiveVal, result.currency)}"
                        }
                    Text(
                        text = valLabel,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                } ?: run {
                    Text(
                        text = "Unvalued",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            CompletenessProgressBar(result)

            Spacer(Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (onViewInCatalog != null) {
                    TextButton(
                        onClick = { onViewInCatalog(set) },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        modifier = Modifier.defaultMinSize(minHeight = 28.dp),
                    ) {
                        Icon(Icons.Outlined.MenuBook, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Catalog", style = MaterialTheme.typography.labelMedium)
                    }
                }
                if (onViewInInventory != null) {
                    TextButton(
                        onClick = { onViewInInventory(set) },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        modifier = Modifier.defaultMinSize(minHeight = 28.dp),
                    ) {
                        Icon(Icons.Outlined.Inventory, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Inventory", style = MaterialTheme.typography.labelMedium)
                    }
                }
                if (onEdit != null) {
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier.size(28.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Edit Set",
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (onDelete != null) {
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.size(28.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Delete Set",
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CompletenessProgressBar(
    result: SetCompletenessResult,
    modifier: Modifier = Modifier,
    showDetails: Boolean = true,
) {
    val total = result.totalItemsCount
    val owned = result.ownedItemsCount
    val pct = result.completenessPercentage
    val progress = if (total > 0) (owned.toFloat() / total).coerceIn(0f, 1f) else 0f
    val isComplete = result.isComplete

    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val progressColor =
        if (isComplete) {
            Color(0xFF2E7D32)
        } else if (progress >= 0.5f) {
            MaterialTheme.colorScheme.primary
        } else if (progress > 0f) {
            MaterialTheme.colorScheme.tertiary
        } else {
            MaterialTheme.colorScheme.outlineVariant
        }

    Column(modifier = modifier.fillMaxWidth()) {
        if (showDetails) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (isComplete) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = Color(0xFF2E7D32),
                            modifier = Modifier.size(14.dp),
                        )
                    }
                    Text(
                        text = if (isComplete) "Complete" else "Completeness",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isComplete) Color(0xFF2E7D32) else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "•",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outline,
                    )
                    Text(
                        text = "$owned of $total owned",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                Text(
                    text = "$pct%",
                    style = MaterialTheme.typography.titleSmall,
                    color = if (isComplete) Color(0xFF2E7D32) else MaterialTheme.colorScheme.primary,
                )
            }
            Spacer(Modifier.height(4.dp))
        }

        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .background(trackColor, RoundedCornerShape(4.dp)),
            contentAlignment = Alignment.CenterStart,
        ) {
            if (progress > 0f) {
                Box(
                    modifier =
                        Modifier
                            .fillMaxWidth(progress)
                            .height(8.dp)
                            .background(progressColor, RoundedCornerShape(4.dp)),
                )
            }
        }
    }
}

@Composable
private fun EmptySetsPlaceholder(
    onDiscover: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = Icons.Default.AutoAwesome,
            contentDescription = null,
            modifier = Modifier.size(48.dp),
            tint = MaterialTheme.colorScheme.primary,
        )
        Spacer(Modifier.height(16.dp))
        Text("No Collectible Sets Defined", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        Text(
            "Omnix can automatically discover series and commemorative issues from your imported catalog.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(16.dp))
        Button(onClick = onDiscover) {
            Text("Discover Sets Now")
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CategoryFilterSelector(
    categories: List<CategoryModel>,
    selectedCategoryId: String?,
    onCategorySelected: (String?) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val selectedName = categories.firstOrNull { it.id == selectedCategoryId }?.name ?: "All Categories"

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it },
    ) {
        OutlinedTextField(
            value = selectedName,
            onValueChange = {},
            readOnly = true,
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier.width(180.dp).menuAnchor(MenuAnchorType.PrimaryNotEditable),
            textStyle = MaterialTheme.typography.bodyMedium,
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier =
                Modifier
                    .shadow(8.dp, RoundedCornerShape(8.dp))
                    .border(
                        BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                        shape = RoundedCornerShape(8.dp),
                    ),
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            DropdownMenuItem(
                text = { Text("All Categories") },
                onClick = {
                    onCategorySelected(null)
                    expanded = false
                },
            )
            categories.forEach { cat ->
                DropdownMenuItem(
                    text = { Text(cat.name) },
                    onClick = {
                        onCategorySelected(cat.id)
                        expanded = false
                    },
                )
            }
        }
    }
}

@Composable
private fun DiscoveryQueueDialog(
    queue: List<SuggestedSetCandidate>,
    onConfirm: (SuggestedSetCandidate, List<String>) -> Unit,
    onDismissCandidate: (SuggestedSetCandidate) -> Unit,
    onClose: () -> Unit,
    onLoadImageBlob: (suspend (String) -> ByteArray?)? = null,
) {
    AlertDialog(
        onDismissRequest = onClose,
        modifier = Modifier.fillMaxWidth(0.92f).heightIn(max = 850.dp),
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Discovered Candidate Sets (${queue.size})",
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onClose) {
                    Icon(Icons.Default.Close, contentDescription = "Close")
                }
            }
        },
        text = {
            if (queue.isEmpty()) {
                Text("No candidate sets found. Your catalog sets are up-to-date!")
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 680.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    items(queue, key = { it.name + it.setType + it.items.size }) { candidate ->
                        CandidateReviewCard(
                            candidate = candidate,
                            onConfirm = { items -> onConfirm(candidate, items) },
                            onDismiss = { onDismissCandidate(candidate) },
                            onLoadImageBlob = onLoadImageBlob,
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onClose) {
                Text("Done")
            }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CandidateReviewCard(
    candidate: SuggestedSetCandidate,
    onConfirm: (List<String>) -> Unit,
    onDismiss: () -> Unit,
    onLoadImageBlob: (suspend (String) -> ByteArray?)? = null,
) {
    val selectedItemIds =
        remember(candidate) {
            mutableStateMapOf<String, Boolean>().apply {
                candidate.items.forEach { put(it.id, true) }
            }
        }
    var lightboxItemIndex by remember { mutableStateOf<Int?>(null) }
    val candidateReferenceItems = remember(candidate.items) { candidate.items.map { it.toReferenceItemModel() } }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = candidate.name,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f, fill = false),
                )
                candidate.description?.takeIf { it.isNotBlank() }?.let { desc ->
                    Spacer(Modifier.width(6.dp))
                    val candTooltipState = rememberTooltipState()
                    val candTooltipScope = rememberCoroutineScope()
                    TooltipBox(
                        positionProvider =
                            TooltipDefaults.rememberTooltipPositionProvider(
                                positioning = androidx.compose.material3.TooltipAnchorPosition.Above,
                            ),
                        tooltip = {
                            PlainTooltip {
                                Text(desc)
                            }
                        },
                        state = candTooltipState,
                    ) {
                        Box(
                            modifier =
                                Modifier
                                    .size(20.dp)
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                    ) {
                                        candTooltipScope.launch { candTooltipState.show() }
                                    },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Info,
                                contentDescription = desc,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))

            Text("Members (${candidate.items.size} items):", style = MaterialTheme.typography.labelMedium)
            candidate.items.forEachIndexed { index, item ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    androidx.compose.material3.Checkbox(
                        checked = selectedItemIds[item.id] == true,
                        onCheckedChange = { isChecked ->
                            selectedItemIds[item.id] = isChecked
                        },
                    )
                    Spacer(Modifier.width(4.dp))
                    val candidateRefItem = candidateReferenceItems[index]
                    CatalogItemImage(
                        item = candidateRefItem,
                        imagePath = item.primaryImage,
                        onLoadImageBlob = onLoadImageBlob,
                        modifier = Modifier.size(36.dp),
                        enableHoverZoom = false,
                        enableLightbox = false,
                        onImageClick = { lightboxItemIndex = index },
                    )
                    Spacer(Modifier.width(8.dp))
                    if (!item.catalogCode.isNullOrBlank()) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(4.dp),
                        ) {
                            Text(
                                text = item.catalogCode,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                            )
                        }
                        Spacer(Modifier.width(6.dp))
                    }
                    Text(
                        text = "${item.title} ${item.displayFaceValue?.let { "($it)" } ?: ""}".trim(),
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = onDismiss) {
                    Text("Dismiss")
                }
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = {
                        val chosen = candidate.items.filter { selectedItemIds[it.id] == true }.map { it.id }
                        onConfirm(chosen)
                    },
                    enabled = selectedItemIds.values.any { it },
                ) {
                    Text("Confirm Set")
                }
            }
        }
    }

    if (lightboxItemIndex != null) {
        CatalogLightbox(
            items = candidateReferenceItems,
            initialItemIndex = lightboxItemIndex!!,
            onDismissRequest = { lightboxItemIndex = null },
            onNextPage = {},
            onLoadImageBlob = onLoadImageBlob,
            lightboxBackgroundColor = Color.White,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Suppress("LongParameterList")
@Composable
private fun SetDetailsDialog(
    set: CollectibleSetModel,
    items: List<CollectibleSetItemModel>,
    valuations: List<CollectibleSetValuationModel>,
    allocatedValues: Map<String, Double>,
    onClose: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onAddValuation: () -> Unit,
    onDeleteValuation: (String) -> Unit,
    onRemoveItem: (String) -> Unit,
    onOpenAddFromDataset: () -> Unit,
    onLoadImageBlob: (suspend (String) -> ByteArray?)? = null,
    onViewInCatalog: ((CollectibleSetModel) -> Unit)? = null,
    onViewInInventory: ((CollectibleSetModel) -> Unit)? = null,
) {
    var lightboxItemIndex by remember { mutableStateOf<Int?>(null) }
    val memberReferenceItems = remember(items) { items.map { it.toReferenceItemModel() } }
    val completeness =
        remember(set, items) {
            SetCompletenessEvaluator.evaluate(set, items)
        }
    var selectedTabIndex by remember { mutableStateOf(0) }

    AlertDialog(
        onDismissRequest = onClose,
        modifier = Modifier.fillMaxWidth(0.92f).heightIn(max = 850.dp),
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                ) {
                    val descriptionText =
                        set.description?.takeIf { it.isNotBlank() }
                            ?: if (set.isAutoDiscovered) "Auto-discovered set" else null

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = set.name,
                            style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (descriptionText != null) {
                            Spacer(Modifier.width(6.dp))
                            val tooltipState = rememberTooltipState()
                            val tooltipScope = rememberCoroutineScope()
                            TooltipBox(
                                positionProvider =
                                    TooltipDefaults.rememberTooltipPositionProvider(
                                        positioning = androidx.compose.material3.TooltipAnchorPosition.Above,
                                    ),
                                tooltip = {
                                    PlainTooltip {
                                        Text(descriptionText)
                                    }
                                },
                                state = tooltipState,
                            ) {
                                Box(
                                    modifier =
                                        Modifier
                                            .size(24.dp)
                                            .clickable(
                                                interactionSource = remember { MutableInteractionSource() },
                                                indication = null,
                                            ) {
                                                tooltipScope.launch { tooltipState.show() }
                                            },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Info,
                                        contentDescription = descriptionText,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                    val categoryPrefix =
                        set.categoryName
                            ?.takeIf { it.isNotBlank() && !it.equals("Catalog", ignoreCase = true) }
                            ?.let { "$it • " } ?: ""
                    val itemWord = if (completeness.totalItemsCount == 1) "item" else "items"
                    val statsText =
                        "${categoryPrefix}${completeness.totalItemsCount} $itemWord • " +
                            "${completeness.ownedItemsCount} owned (${completeness.completenessPercentage}%)"
                    val valText =
                        completeness.effectiveValuation?.let { effectiveVal ->
                            val isFull = completeness.isComplete && completeness.setValuation != null
                            if (isFull) {
                                "Set Value: ${formatPrice(effectiveVal, completeness.currency)}"
                            } else {
                                "Effective: ${formatPrice(effectiveVal, completeness.currency)}"
                            }
                        }

                    Text(
                        text =
                            buildAnnotatedString {
                                append(statsText)
                                if (valText != null) {
                                    append(" • ")
                                    withStyle(SpanStyle(color = MaterialTheme.colorScheme.primary)) {
                                        append(valText)
                                    }
                                }
                            },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(6.dp))
                    CompletenessProgressBar(completeness, showDetails = false)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit Set")
                    }
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete Set")
                    }
                    IconButton(onClick = onClose) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().height(480.dp),
            ) {
                PrimaryTabRow(
                    selectedTabIndex = selectedTabIndex,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                ) {
                    Tab(
                        selected = selectedTabIndex == 0,
                        onClick = { selectedTabIndex = 0 },
                        text = { Text("Member Items (${items.size})") },
                    )
                    Tab(
                        selected = selectedTabIndex == 1,
                        onClick = { selectedTabIndex = 1 },
                        text = { Text("Valuation Snapshots (${valuations.size})") },
                    )
                }

                Box(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                ) {
                    if (selectedTabIndex == 0) {
                        // Member Items Tab
                        if (items.isEmpty()) {
                            if (set.memberItemsCount > 0) {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(28.dp), strokeWidth = 2.5.dp)
                                }
                            } else {
                                Column(modifier = Modifier.fillMaxSize()) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text("Member Reference Items", style = MaterialTheme.typography.titleMedium)
                                        TextButton(onClick = onOpenAddFromDataset) {
                                            Icon(
                                                Icons.Outlined.CollectionsBookmark,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp),
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text("Add from Dataset")
                                        }
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        "No member items in this set yet. Use 'Add from Dataset' to populate members.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(vertical = 8.dp),
                                    )
                                }
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                item {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text("Member Reference Items", style = MaterialTheme.typography.titleMedium)
                                        TextButton(onClick = onOpenAddFromDataset) {
                                            Icon(
                                                Icons.Outlined.CollectionsBookmark,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp),
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text("Add from Dataset")
                                        }
                                    }
                                    Spacer(Modifier.height(4.dp))
                                }
                                itemsIndexed(items, key = { _, item -> item.referenceItemId }) { index, item ->
                                    val isOwned = item.ownedQuantity > 0
                                    val allocated = allocatedValues[item.referenceItemId]
                                    val refItem = memberReferenceItems.getOrNull(index) ?: item.toReferenceItemModel()

                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        CatalogItemImage(
                                            item = refItem,
                                            imagePath = item.primaryImage,
                                            onLoadImageBlob = onLoadImageBlob,
                                            enableHoverZoom = true,
                                            enableLightbox = false,
                                            onImageClick = { lightboxItemIndex = index },
                                            modifier = Modifier.size(48.dp),
                                        )
                                        Spacer(Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                if (isOwned) {
                                                    Icon(
                                                        Icons.Default.CheckCircle,
                                                        contentDescription = "Owned",
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(16.dp),
                                                    )
                                                    Spacer(Modifier.width(4.dp))
                                                    Text(
                                                        text = "Owned",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.primary,
                                                    )
                                                } else {
                                                    Text(
                                                        text = "Missing",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.error,
                                                    )
                                                }
                                                Spacer(Modifier.width(8.dp))
                                                if (!item.catalogCode.isNullOrBlank()) {
                                                    Surface(
                                                        color = MaterialTheme.colorScheme.primaryContainer,
                                                        shape = RoundedCornerShape(4.dp),
                                                    ) {
                                                        Text(
                                                            text = item.catalogCode,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                                        )
                                                    }
                                                    Spacer(Modifier.width(6.dp))
                                                }
                                                Text(item.title, style = MaterialTheme.typography.bodyMedium)
                                            }
                                            val subInfo =
                                                buildList {
                                                    item.displayFaceValue?.let { add("Face: $it") }
                                                    item.catalogPrice?.let {
                                                        add(
                                                            "Cat: ${formatPrice(it, item.catalogCurrency ?: "USD")}",
                                                        )
                                                    }
                                                    allocated?.let {
                                                        add("Pro-rata Share: ${formatPrice(it, set.latestValuationCurrency ?: "USD")}")
                                                    }
                                                }.joinToString(" • ")
                                            if (subInfo.isNotEmpty()) {
                                                Text(
                                                    subInfo,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                        }

                                        IconButton(onClick = { onRemoveItem(item.referenceItemId) }) {
                                            Icon(
                                                Icons.Default.Delete,
                                                contentDescription = "Remove item from set",
                                                modifier = Modifier.size(16.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        // Valuations Tab
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            item {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text("Valuation Snapshots", style = MaterialTheme.typography.titleMedium)
                                    TextButton(onClick = onAddValuation) {
                                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Add Valuation")
                                    }
                                }
                                Spacer(Modifier.height(4.dp))
                            }

                            if (valuations.isEmpty()) {
                                item {
                                    Text(
                                        "No set valuations recorded. Click 'Add Valuation' to record a snapshot.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(vertical = 8.dp),
                                    )
                                }
                            } else {
                                items(valuations, key = { it.id }) { valModel ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column {
                                            Text(
                                                "${formatPrice(valModel.price, valModel.currency)} (${valModel.valuationType})",
                                                style = MaterialTheme.typography.bodyMedium,
                                            )
                                            Text(
                                                "${valModel.valuationDate} • Mode: ${valModel.distributionMode}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        IconButton(onClick = { onDeleteValuation(valModel.id) }) {
                                            Icon(
                                                Icons.Default.Delete,
                                                contentDescription = "Delete Valuation",
                                                modifier = Modifier.size(16.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (onViewInCatalog != null) {
                    OutlinedButton(onClick = {
                        onViewInCatalog(set)
                        onClose()
                    }) {
                        Icon(Icons.Outlined.MenuBook, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("View in Catalog")
                    }
                }
                if (onViewInInventory != null) {
                    OutlinedButton(onClick = {
                        onViewInInventory(set)
                        onClose()
                    }) {
                        Icon(Icons.Outlined.Inventory, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("View in Inventory")
                    }
                }
                TextButton(onClick = onClose) {
                    Text("Close")
                }
            }
        },
    )

    if (lightboxItemIndex != null) {
        CatalogLightbox(
            items = memberReferenceItems,
            initialItemIndex = lightboxItemIndex!!,
            onDismissRequest = { lightboxItemIndex = null },
            onNextPage = {},
            onLoadImageBlob = onLoadImageBlob,
            lightboxBackgroundColor = Color.White,
        )
    }
}

@Composable
private fun AddFromDatasetDialog(
    datasets: List<SavedDatasetModel>,
    onSelectDataset: (SavedDatasetModel) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Items from Dataset") },
        text = {
            if (datasets.isEmpty()) {
                Text(
                    "No saved datasets found. Save a search filter in Catalog to add items from it.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 400.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        "Select a saved dataset to add its catalog items to this set:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    datasets.forEach { ds ->
                        Card(
                            modifier = Modifier.fillMaxWidth().clickable { onSelectDataset(ds) },
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(ds.name, style = MaterialTheme.typography.titleSmall)
                                }
                                Icon(
                                    Icons.Outlined.Add,
                                    contentDescription = "Add",
                                    modifier = Modifier.size(20.dp),
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        },
    )
}

@Composable
private fun EditSetDialog(
    set: CollectibleSetModel,
    categories: List<CategoryModel>,
    countries: List<org.edranor.omnix.feature.referencedata.domain.CountryModel>,
    onSave: (CollectibleSetModel) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by remember { mutableStateOf(set.name) }
    var code by remember { mutableStateOf(set.code ?: "") }
    var selectedCategoryId by remember { mutableStateOf(set.categoryId.ifBlank { categories.firstOrNull()?.id ?: "" }) }
    var selectedCountryId by remember { mutableStateOf(set.countryId ?: "") }
    var setType by remember { mutableStateOf(set.setType) }
    var description by remember { mutableStateOf(set.description ?: "") }
    var startYearText by remember { mutableStateOf(set.startYear?.toString() ?: "") }
    var endYearText by remember { mutableStateOf(set.endYear?.toString() ?: "") }
    var expectedCountText by remember { mutableStateOf(set.expectedItemsCount?.toString() ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (set.id.isBlank()) "Create Set" else "Edit Set") },
        text = {
            Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Set Name") },
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it },
                    label = { Text("Code / Catalog Ref") },
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = setType,
                    onValueChange = { setType = it },
                    label = { Text("Set Type (SERIES, COMMEMORATIVE, etc.)") },
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = expectedCountText,
                    onValueChange = { expectedCountText = it },
                    label = { Text("Expected Items Count") },
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = startYearText,
                        onValueChange = { startYearText = it },
                        label = { Text("Start Year") },
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = endYearText,
                        onValueChange = { endYearText = it },
                        label = { Text("End Year") },
                        modifier = Modifier.weight(1f),
                    )
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2,
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        set.copy(
                            name = name,
                            code = code.takeIf { it.isNotBlank() },
                            categoryId = selectedCategoryId,
                            countryId = selectedCountryId.takeIf { it.isNotBlank() },
                            setType = setType,
                            description = description.takeIf { it.isNotBlank() },
                            startYear = startYearText.toLongOrNull(),
                            endYear = endYearText.toLongOrNull(),
                            expectedItemsCount = expectedCountText.toLongOrNull(),
                        ),
                    )
                },
                enabled = name.isNotBlank(),
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}

@Composable
private fun AddValuationDialog(
    setId: String,
    defaultCurrency: String = "USD",
    onSave: (CollectibleSetValuationModel, Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    var priceText by remember { mutableStateOf("") }
    var currency by remember { mutableStateOf(defaultCurrency) }
    var valuationType by remember { mutableStateOf("CATALOG") }
    var distributionMode by remember { mutableStateOf("AUTO") }
    var dateText by remember { mutableStateOf("2026-09-27") }
    var notes by remember { mutableStateOf("") }
    var publishToPriceHistory by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Set Valuation") },
        text = {
            Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                OutlinedTextField(
                    value = priceText,
                    onValueChange = { priceText = it },
                    label = { Text("Price / Valuation Amount") },
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = currency,
                    onValueChange = { currency = it },
                    label = { Text("Currency (e.g. USD, GBP, EUR)") },
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = dateText,
                    onValueChange = { dateText = it },
                    label = { Text("Valuation Date (YYYY-MM-DD)") },
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = distributionMode,
                    onValueChange = { distributionMode = it },
                    label = { Text("Distribution Mode (AUTO, CATALOG_RATIO, FACE_VALUE_RATIO, EQUAL_SPLIT)") },
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes") },
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().clickable { publishToPriceHistory = !publishToPriceHistory },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    androidx.compose.material3.Checkbox(
                        checked = publishToPriceHistory,
                        onCheckedChange = { publishToPriceHistory = it },
                    )
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text("Publish to item price history", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "Allocates pro-rata estimate prices to member items in price history",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val p = priceText.toDoubleOrNull() ?: 0.0
                    onSave(
                        CollectibleSetValuationModel(
                            id = "",
                            setId = setId,
                            price = p,
                            currency = currency.trim().uppercase(),
                            valuationDate = dateText,
                            valuationType = valuationType,
                            distributionMode = distributionMode,
                            notes = notes.takeIf { it.isNotBlank() },
                        ),
                        publishToPriceHistory,
                    )
                },
                enabled = priceText.toDoubleOrNull() != null && priceText.toDouble() >= 0.0,
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}

private fun formatPrice(
    price: Double,
    currency: String,
): String {
    val totalCents = kotlin.math.round(price * 100.0).toLong()
    val isNeg = totalCents < 0
    val absTotalCents = kotlin.math.abs(totalCents)
    val whole = absTotalCents / 100
    val cents = absTotalCents % 100
    val centsStr = if (cents < 10) "0$cents" else "$cents"
    val sign = if (isNeg) "-" else ""
    val sym =
        when (currency.trim().uppercase()) {
            "GBP" -> "£"
            "USD" -> "$"
            "EUR" -> "€"
            "CAD" -> "$"
            "AUD" -> "$"
            "JPY" -> "¥"
            "CHF" -> "Fr"
            "NZD" -> "$"
            "ZAR" -> "R"
            else -> ""
        }
    return "$currency $sym$sign$whole.$centsStr"
}

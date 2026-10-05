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

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.List
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Inventory
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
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
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.launch
import org.edranor.omnix.feature.catalog.domain.CatalogSectionModel
import org.edranor.omnix.feature.catalog.domain.CollectibleSetItemModel
import org.edranor.omnix.feature.catalog.domain.CollectibleSetModel
import org.edranor.omnix.feature.catalog.domain.CollectibleSetValuationModel
import org.edranor.omnix.feature.catalog.domain.QueryChipHelper
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.catalog.domain.SavedDatasetModel
import org.edranor.omnix.feature.catalog.domain.SetCompletenessEvaluator
import org.edranor.omnix.feature.catalog.domain.SetCompletenessResult
import org.edranor.omnix.feature.catalog.domain.SuggestedSetCandidate
import org.edranor.omnix.feature.catalog.presentation.SetsViewModel
import org.edranor.omnix.feature.catalog.ui.components.CatalogSearchBar
import org.edranor.omnix.feature.catalog.ui.components.CatalogSortBar
import org.edranor.omnix.feature.referencedata.domain.CategoryModel
import org.edranor.omnix.feature.referencedata.domain.CountryModel
import org.edranor.omnix.ui.components.CategorySelectorChip
import org.edranor.omnix.ui.components.CountrySelectorChip
import org.edranor.omnix.ui.components.CreateEditSectionDialog
import org.edranor.omnix.ui.components.SectionSelectorChip
import org.edranor.omnix.ui.components.pageUpDownScroll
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
    var editingSection by remember { mutableStateOf<CatalogSectionModel?>(null) }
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
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "Sets",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                        )
                        if (state.categories.size > 1) {
                            CategorySelectorChip(
                                categories = state.categories,
                                activeCategoryId = state.selectedCategoryId,
                                onSelectCategory = { catId ->
                                    viewModel.onIntent(SetsViewModel.Intent.SelectCategory(catId))
                                },
                            )
                        }
                        if (state.countries.size + state.countryGroups.size > 1) {
                            CountrySelectorChip(
                                countries = state.countries,
                                countryGroups = state.countryGroups,
                                selectedCountryId = state.selectedCountryId,
                                selectedCountryGroupId = state.selectedCountryGroupId,
                                onSelectCountry = { country ->
                                    viewModel.onIntent(SetsViewModel.Intent.SelectCountry(country))
                                },
                                onSelectCountryGroup = { group ->
                                    viewModel.onIntent(SetsViewModel.Intent.SelectCountryGroup(group))
                                },
                            )
                        }
                        if (state.catalogSections.isNotEmpty()) {
                            val activeCat = state.categories.find { it.id == state.selectedCategoryId }
                            val activeCatName = activeCat?.displayName?.takeIf { it.isNotBlank() } ?: activeCat?.name
                            SectionSelectorChip(
                                catalogSections = state.catalogSections,
                                selectedCountryId = state.selectedCountryId,
                                selectedSectionId = state.selectedSectionId,
                                categoryId = state.selectedCategoryId,
                                categoryName = activeCatName,
                                countries = state.countries,
                                countryGroups = state.countryGroups,
                                onSelectSection = { section ->
                                    viewModel.onIntent(SetsViewModel.Intent.SelectSection(section))
                                },
                                onSaveSection = { section ->
                                    viewModel.saveSection(section)
                                },
                            )
                        }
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
                                        countryId = state.selectedCountryId,
                                        sectionId = state.selectedSectionId,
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
                val expandedSections = remember { mutableStateMapOf<String, Boolean>() }
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (state.selectedCountryId != null && state.selectedSectionId == null && state.setsBySection.isNotEmpty()) {
                        state.setsBySection.forEach { (section, setsInSection) ->
                            val sectionKey = section?.id ?: "unassigned"
                            val isExpanded = expandedSections[sectionKey] ?: true
                            item(key = "section_header_$sectionKey") {
                                SectionHeader(
                                    section = section,
                                    count = setsInSection.size,
                                    isExpanded = isExpanded,
                                    onToggleExpand = {
                                        expandedSections[sectionKey] = !isExpanded
                                    },
                                    onEditSection = { sec -> editingSection = sec },
                                    onAddSetToSection = { sec ->
                                        viewModel.onIntent(
                                            SetsViewModel.Intent.SetEditingSet(
                                                CollectibleSetModel(
                                                    id = "",
                                                    categoryId = sec.categoryId.ifBlank { state.selectedCategoryId ?: "" },
                                                    countryId = sec.countryId.takeIf { !it.isNullOrBlank() } ?: state.selectedCountryId,
                                                    sectionId = sec.id,
                                                    name = "",
                                                ),
                                            ),
                                        )
                                    },
                                )
                            }
                            if (isExpanded) {
                                items(setsInSection, key = { it.set.id }) { completenessResult ->
                                    SetCard(
                                        result = completenessResult,
                                        onClick = { viewModel.onIntent(SetsViewModel.Intent.SelectSet(completenessResult.set.id)) },
                                        onManageMembers = {
                                            viewModel.onIntent(SetsViewModel.Intent.SelectSet(completenessResult.set.id))
                                        },
                                        onViewInCatalog = onViewInCatalog,
                                        onViewInInventory = onViewInInventory,
                                        onEdit = { viewModel.onIntent(SetsViewModel.Intent.SetEditingSet(completenessResult.set)) },
                                        onDelete = { setToDelete = completenessResult.set },
                                    )
                                }
                            }
                        }
                    } else {
                        items(state.sets, key = { it.set.id }) { completenessResult ->
                            SetCard(
                                result = completenessResult,
                                onClick = { viewModel.onIntent(SetsViewModel.Intent.SelectSet(completenessResult.set.id)) },
                                onManageMembers = {
                                    viewModel.onIntent(SetsViewModel.Intent.SelectSet(completenessResult.set.id))
                                },
                                onViewInCatalog = onViewInCatalog,
                                onViewInInventory = onViewInInventory,
                                onEdit = { viewModel.onIntent(SetsViewModel.Intent.SetEditingSet(completenessResult.set)) },
                                onDelete = { setToDelete = completenessResult.set },
                            )
                        }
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

            if (editingSection != null) {
                val activeCat = state.categories.find { it.id == (editingSection?.categoryId ?: state.selectedCategoryId) }
                val activeCatName = activeCat?.displayName?.takeIf { it.isNotBlank() } ?: activeCat?.name
                CreateEditSectionDialog(
                    initialSection = editingSection,
                    categoryId = state.selectedCategoryId ?: "",
                    categoryName = activeCatName,
                    countryId = state.selectedCountryId ?: "",
                    countries = state.countries,
                    countryGroups = state.countryGroups,
                    categories = state.categories,
                    onDismissRequest = { editingSection = null },
                    onSave = { updatedSection ->
                        viewModel.saveSection(updatedSection)
                        editingSection = null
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

            // Selected Set Members Dialog
            state.selectedSet?.let { selSet ->
                SetMembersDialog(
                    set = selSet,
                    items = state.selectedSetItems,
                    allocatedValues = state.allocatedValues,
                    onClose = { viewModel.onIntent(SetsViewModel.Intent.SelectSet(null)) },
                    onRemoveItem = { viewModel.onIntent(SetsViewModel.Intent.RemoveItemFromSet(selSet.id, it)) },
                    onOpenAddItems = {
                        viewModel.onIntent(SetsViewModel.Intent.SetAddingItems(true))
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
                    allSections = state.allSections,
                    onSave = { updatedSet, openMembers ->
                        viewModel.onIntent(
                            SetsViewModel.Intent.SaveSet(
                                set = updatedSet,
                                openMembers = openMembers,
                            ),
                        )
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

            // Add Items to Set Dialog (Unified Item Picker with Search & Saved Filters)
            if (state.isAddItemsDialogOpen && state.selectedSet != null) {
                val selSet = state.selectedSet!!
                val existingMemberItemIds =
                    remember(state.selectedSetItems) {
                        state.selectedSetItems.map { it.referenceItemId }.toSet()
                    }
                val targetCatId = selSet.categoryId.ifBlank { state.selectedCategoryId }
                val dynamicDetailFields =
                    remember(state.candidateItems) {
                        state.candidateItems.flatMap { it.details.keys }.distinct().sorted()
                    }
                AddItemsToSetDialog(
                    setName = selSet.name,
                    targetCategoryId = targetCatId,
                    candidateItems = state.candidateItems,
                    isLoadingCandidates = state.isLoadingCandidates,
                    savedFilters = state.savedDatasets,
                    existingMemberItemIds = existingMemberItemIds,
                    onFilterChanged = { filterQuery, sortQuery ->
                        viewModel.onIntent(
                            SetsViewModel.Intent.LoadCandidateItems(
                                categoryId = targetCatId,
                                filterQuery = filterQuery,
                                sortQuery = sortQuery,
                            ),
                        )
                    },
                    onAddSelected = { itemIds ->
                        viewModel.onIntent(SetsViewModel.Intent.AddItemsToSet(selSet.id, itemIds))
                    },
                    onDismiss = { viewModel.onIntent(SetsViewModel.Intent.SetAddingItems(false)) },
                    onLoadImageBlob = onLoadImageBlob,
                    fetchSuggestions = { field, prefix ->
                        viewModel.fetchFieldSuggestions(field, prefix, targetCatId)
                    },
                    fetchMatchCount = { query ->
                        viewModel.fetchMatchCount(query, targetCatId)
                    },
                    dynamicDetailFields = dynamicDetailFields,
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
    onManageMembers: (() -> Unit)? = null,
    onViewInCatalog: ((CollectibleSetModel) -> Unit)? = null,
    onViewInInventory: ((CollectibleSetModel) -> Unit)? = null,
    onEdit: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
) {
    val set = result.set
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        shape = RoundedCornerShape(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f, fill = false)) {
                Text(
                    text = set.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.height(2.dp))
                val subtitle =
                    buildList {
                        set.categoryName?.let { add(it) }
                        set.countryName?.let { add(it) }
                        set.sectionName?.let { add(it) }
                        if (set.startYear != null && set.endYear != null) {
                            add("${set.startYear}–${set.endYear}")
                        } else if (set.startYear != null) {
                            add("${set.startYear}")
                        }
                        result.effectiveValuation?.let { effectiveVal ->
                            val isFull = result.isComplete && result.setValuation != null
                            val valLabel =
                                if (isFull) {
                                    "Set Value: ${formatPrice(effectiveVal, result.currency)}"
                                } else {
                                    "Effective: ${formatPrice(effectiveVal, result.currency)}"
                                }
                            add(valLabel)
                        }
                    }.joinToString(" • ")
                if (subtitle.isNotEmpty()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Spacer(Modifier.width(12.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                InlineCompletenessMeter(result)

                if (onManageMembers != null) {
                    IconButton(
                        onClick = onManageMembers,
                        modifier = Modifier.size(32.dp),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.List,
                            contentDescription = "Manage Set Members",
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
                if (onViewInCatalog != null) {
                    IconButton(
                        onClick = { onViewInCatalog(set) },
                        modifier = Modifier.size(32.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.MenuBook,
                            contentDescription = "View in Catalog",
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
                if (onViewInInventory != null) {
                    IconButton(
                        onClick = { onViewInInventory(set) },
                        modifier = Modifier.size(32.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Inventory,
                            contentDescription = "View in Inventory",
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
                if (onEdit != null) {
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier.size(32.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = "Edit Set",
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (onDelete != null) {
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.size(32.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Delete,
                            contentDescription = "Delete Set",
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun InlineCompletenessMeter(result: SetCompletenessResult) {
    val total = result.totalItemsCount
    val owned = result.ownedItemsCount
    val pct = result.completenessPercentage
    val progress = if (total > 0) (owned.toFloat() / total).coerceIn(0f, 1f) else 0f
    val isComplete = result.isComplete

    val progressColor = if (isComplete) Color(0xFF2E7D32) else MaterialTheme.colorScheme.primary
    val trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (isComplete) {
            Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = "Complete",
                tint = Color(0xFF2E7D32),
                modifier = Modifier.size(16.dp),
            )
        }

        Column(
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.Center,
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "$pct%",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = progressColor,
                )
                Text(
                    text = "($owned/$total)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(3.dp))
            Box(
                modifier =
                    Modifier
                        .width(72.dp)
                        .height(4.dp)
                        .background(trackColor, RoundedCornerShape(2.dp)),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (progress > 0f) {
                    Box(
                        modifier =
                            Modifier
                                .fillMaxWidth(progress)
                                .height(4.dp)
                                .background(progressColor, RoundedCornerShape(2.dp)),
                    )
                }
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

@Composable
private fun SectionHeader(
    section: CatalogSectionModel?,
    count: Int,
    isExpanded: Boolean = true,
    onToggleExpand: (() -> Unit)? = null,
    onEditSection: ((CatalogSectionModel) -> Unit)? = null,
    onAddSetToSection: ((CatalogSectionModel) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        shape = RoundedCornerShape(8.dp),
        modifier =
            modifier
                .fillMaxWidth()
                .padding(top = 8.dp, bottom = 4.dp)
                .then(
                    if (onToggleExpand != null) {
                        Modifier.clickable { onToggleExpand() }
                    } else {
                        Modifier
                    },
                ),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            val title = section?.name ?: "Other Sets"
            val subtitle =
                when {
                    section?.startYear != null && section.endYear != null ->
                        "${section.startYear}–${section.endYear}"
                    section?.startYear != null ->
                        "From ${section.startYear}"
                    else -> null
                }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f, fill = false),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (subtitle != null) {
                    Text(
                        text = "($subtitle)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (section != null && onAddSetToSection != null) {
                    IconButton(
                        onClick = { onAddSetToSection(section) },
                        modifier = Modifier.size(24.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = "Add set to section",
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (section != null && onEditSection != null) {
                    IconButton(
                        onClick = { onEditSection(section) },
                        modifier = Modifier.size(24.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = "Edit section",
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Text(
                    text = "$count ${if (count == 1) "set" else "sets"}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                )
                if (onToggleExpand != null) {
                    Icon(
                        imageVector = if (isExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                        contentDescription = if (isExpanded) "Collapse section" else "Expand section",
                        modifier = Modifier.size(20.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                    )
                }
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
private fun SetMembersDialog(
    set: CollectibleSetModel,
    items: List<CollectibleSetItemModel>,
    allocatedValues: Map<String, Double>,
    onClose: () -> Unit,
    onRemoveItem: (String) -> Unit,
    onOpenAddItems: () -> Unit,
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
                }
                IconButton(onClick = onClose) {
                    Icon(Icons.Default.Close, contentDescription = "Close")
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().height(480.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Member Reference Items (${items.size})",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    TextButton(onClick = onOpenAddItems) {
                        Icon(
                            Icons.Outlined.Add,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Add Items")
                    }
                }

                if (items.isEmpty()) {
                    if (set.memberItemsCount > 0) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(28.dp), strokeWidth = 2.5.dp)
                        }
                    } else {
                        Box(
                            modifier = Modifier.fillMaxSize().padding(vertical = 16.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    "No member items in this set yet.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Spacer(Modifier.height(8.dp))
                                Button(onClick = onOpenAddItems) {
                                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Add Items")
                                }
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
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

@OptIn(ExperimentalMaterial3Api::class)
@Suppress("LongParameterList")
@Composable
private fun AddItemsToSetDialog(
    setName: String,
    targetCategoryId: String?,
    candidateItems: List<ReferenceItemModel>,
    isLoadingCandidates: Boolean,
    savedFilters: List<SavedDatasetModel>,
    existingMemberItemIds: Set<String>,
    onFilterChanged: (filterQuery: String?, sortQuery: String?) -> Unit,
    onAddSelected: (List<String>) -> Unit,
    onDismiss: () -> Unit,
    onLoadImageBlob: (suspend (String) -> ByteArray?)? = null,
    fetchSuggestions: (suspend (String, String) -> List<String>)? = null,
    fetchMatchCount: (suspend (String) -> Long)? = null,
    dynamicDetailFields: List<String> = emptyList(),
) {
    var searchQuery by remember { mutableStateOf("") }
    var sortQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf<SavedDatasetModel?>(null) }
    var filterDropdownExpanded by remember { mutableStateOf(false) }

    var showSearchBar by remember { mutableStateOf(true) }
    var showSortBar by remember { mutableStateOf(false) }
    var searchModeRawText by remember { mutableStateOf(true) }
    var sortModeRawText by remember { mutableStateOf(true) }
    var showAdvancedSearch by remember { mutableStateOf(false) }
    var showAdvancedSort by remember { mutableStateOf(false) }

    val selectedIds = remember { mutableStateListOf<String>() }

    val applicableSavedFilters =
        remember(savedFilters, targetCategoryId) {
            savedFilters.filter { it.categoryId.isBlank() || it.categoryId == targetCategoryId }
        }

    val searchChips =
        remember(searchQuery) {
            QueryChipHelper.parseSearchChips(searchQuery)
        }
    val sortChips =
        remember(sortQuery) {
            QueryChipHelper.parseSortChips(sortQuery)
        }
    val effectiveDynamicDetails =
        remember(candidateItems, dynamicDetailFields) {
            (dynamicDetailFields + candidateItems.flatMap { it.details.keys }).distinct().sorted()
        }

    val displayedCandidates =
        remember(candidateItems, existingMemberItemIds) {
            candidateItems.filter { it.id !in existingMemberItemIds }
        }

    val selectedCount = selectedIds.size

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(0.92f).fillMaxHeight(0.90f),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
        ) {
            Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f).padding(end = 8.dp),
                    ) {
                        IconButton(onClick = onDismiss) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = "Close",
                            )
                        }
                        Column {
                            Text(
                                text = "Add Items to $setName",
                                style = MaterialTheme.typography.titleLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "Search or filter catalog items to add as set members",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        TooltipBox(
                            positionProvider =
                                TooltipDefaults.rememberTooltipPositionProvider(
                                    positioning = TooltipAnchorPosition.Above,
                                ),
                            tooltip = { PlainTooltip { Text("Toggle Search Bar") } },
                            state = rememberTooltipState(),
                        ) {
                            IconButton(onClick = { showSearchBar = !showSearchBar }) {
                                Icon(
                                    imageVector = Icons.Outlined.Search,
                                    contentDescription = "Toggle Search Bar",
                                    tint =
                                        if (showSearchBar) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                )
                            }
                        }

                        TooltipBox(
                            positionProvider =
                                TooltipDefaults.rememberTooltipPositionProvider(
                                    positioning = TooltipAnchorPosition.Above,
                                ),
                            tooltip = { PlainTooltip { Text("Toggle Sort Bar") } },
                            state = rememberTooltipState(),
                        ) {
                            IconButton(onClick = { showSortBar = !showSortBar }) {
                                Icon(
                                    imageVector = Icons.Outlined.SwapVert,
                                    contentDescription = "Toggle Sort Bar",
                                    tint =
                                        if (showSortBar) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                )
                            }
                        }

                        if (applicableSavedFilters.isNotEmpty()) {
                            Spacer(modifier = Modifier.width(4.dp))
                            Box {
                                OutlinedButton(
                                    onClick = { filterDropdownExpanded = true },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                                ) {
                                    Text(
                                        text = "Filter: ${selectedFilter?.name ?: "All Items"}",
                                        style = MaterialTheme.typography.labelLarge,
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Icon(
                                        imageVector =
                                            if (filterDropdownExpanded) {
                                                Icons.Outlined.ExpandLess
                                            } else {
                                                Icons.Outlined.ExpandMore
                                            },
                                        contentDescription = "Select Saved Filter",
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                DropdownMenu(
                                    expanded = filterDropdownExpanded,
                                    onDismissRequest = { filterDropdownExpanded = false },
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("All Items") },
                                        onClick = {
                                            filterDropdownExpanded = false
                                            selectedFilter = null
                                            searchQuery = ""
                                            onFilterChanged("", sortQuery)
                                        },
                                    )
                                    applicableSavedFilters.forEach { sf ->
                                        DropdownMenuItem(
                                            text = { Text(sf.name) },
                                            onClick = {
                                                filterDropdownExpanded = false
                                                selectedFilter = sf
                                                searchQuery = sf.queryString
                                                val newSort = sf.sortQuery ?: sortQuery
                                                sortQuery = newSort
                                                onFilterChanged(sf.queryString, newSort)
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                AnimatedVisibility(visible = showSearchBar) {
                    CatalogSearchBar(
                        searchQuery = searchQuery,
                        searchChips = searchChips,
                        searchModeRawText = searchModeRawText,
                        onSearchModeRawTextChange = { searchModeRawText = it },
                        onSearchQueryChange = { newQuery ->
                            searchQuery = newQuery
                            selectedFilter = applicableSavedFilters.find { it.queryString == newQuery }
                            onFilterChanged(newQuery, sortQuery)
                        },
                        onShowAdvancedSearch = { showAdvancedSearch = true },
                        onClose = {
                            searchQuery = ""
                            selectedFilter = null
                            onFilterChanged("", sortQuery)
                        },
                    )
                }

                AnimatedVisibility(visible = showSortBar) {
                    CatalogSortBar(
                        sortQuery = sortQuery,
                        sortChips = sortChips,
                        sortModeRawText = sortModeRawText,
                        onSortModeRawTextChange = { sortModeRawText = it },
                        onSortQueryChange = { newSort ->
                            sortQuery = newSort
                            onFilterChanged(searchQuery, newSort)
                        },
                        onShowAdvancedSort = { showAdvancedSort = true },
                        onClose = {
                            sortQuery = ""
                            onFilterChanged(searchQuery, "")
                        },
                    )
                }

                if (showAdvancedSearch) {
                    AdvancedSearchDialog(
                        initialQuery = searchQuery,
                        onDismissRequest = { showAdvancedSearch = false },
                        onApplyQuery = { queryStr ->
                            searchQuery = queryStr
                            showAdvancedSearch = false
                            selectedFilter = applicableSavedFilters.find { it.queryString == queryStr }
                            onFilterChanged(queryStr, sortQuery)
                        },
                        fetchSuggestions = fetchSuggestions,
                        fetchMatchCount = fetchMatchCount,
                        dynamicDetailFields = effectiveDynamicDetails,
                        showInventoryFields = false,
                        savedFilters = applicableSavedFilters,
                    )
                }

                if (showAdvancedSort) {
                    AdvancedSortDialog(
                        initialSortQuery = sortQuery,
                        onDismissRequest = { showAdvancedSort = false },
                        onApplySort = { sortStr ->
                            sortQuery = sortStr
                            showAdvancedSort = false
                            showSortBar = true
                            onFilterChanged(searchQuery, sortStr)
                        },
                        dynamicDetailFields = effectiveDynamicDetails,
                    )
                }

                // Selection status & Select All / Deselect All
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Available: ${displayedCandidates.size} • Selected: $selectedCount",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (displayedCandidates.isNotEmpty()) {
                            TextButton(
                                onClick = {
                                    displayedCandidates.forEach { item ->
                                        if (!selectedIds.contains(item.id)) {
                                            selectedIds.add(item.id)
                                        }
                                    }
                                },
                            ) {
                                Text("Select All")
                            }
                        }
                        if (selectedCount > 0) {
                            TextButton(onClick = { selectedIds.clear() }) {
                                Text("Deselect All")
                            }
                        }
                    }
                }

                // Candidate items grid
                if (isLoadingCandidates) {
                    Box(
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(36.dp), strokeWidth = 3.dp)
                    }
                } else if (displayedCandidates.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text =
                                if (candidateItems.isEmpty()) {
                                    "No catalog items found in this category."
                                } else {
                                    "No items match your search or filter."
                                },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    val gridState = rememberLazyGridState()
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 220.dp),
                        state = gridState,
                        modifier =
                            Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .pageUpDownScroll(gridState, autoFocus = false),
                        contentPadding = PaddingValues(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(displayedCandidates, key = { it.id }) { item ->
                            val isSelected = selectedIds.contains(item.id)
                            Card(
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            if (isSelected) selectedIds.remove(item.id) else selectedIds.add(item.id)
                                        },
                                colors =
                                    CardDefaults.cardColors(
                                        containerColor =
                                            if (isSelected) {
                                                MaterialTheme.colorScheme.primaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                            },
                                    ),
                                border =
                                    if (isSelected) {
                                        BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                                    } else {
                                        BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
                                    },
                                shape = RoundedCornerShape(8.dp),
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp).fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    androidx.compose.material3.Checkbox(
                                        checked = isSelected,
                                        onCheckedChange = { checked ->
                                            if (checked) selectedIds.add(item.id) else selectedIds.remove(item.id)
                                        },
                                        modifier = Modifier.size(28.dp).padding(end = 4.dp),
                                    )
                                    CatalogItemImage(
                                        item = item,
                                        imagePath = item.primaryImage,
                                        onLoadImageBlob = onLoadImageBlob,
                                        modifier = Modifier.size(48.dp).padding(end = 8.dp),
                                        enableHoverZoom = false,
                                        enableLightbox = false,
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        if (!item.catalogCode.isNullOrBlank()) {
                                            Surface(
                                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                                                shape = RoundedCornerShape(4.dp),
                                            ) {
                                                Text(
                                                    text = item.catalogCode,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                                                )
                                            }
                                            Spacer(modifier = Modifier.height(2.dp))
                                        }
                                        Text(
                                            text = item.title,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        val subMeta =
                                            buildList {
                                                item.displayFaceValue.takeIf { !it.isNullOrBlank() && it != "Unknown" }?.let { add(it) }
                                                (item.issueDate?.takeIf { it.isNotBlank() } ?: item.issueYear?.toString())?.let { add(it) }
                                                item.displayCountry?.takeIf { it.isNotBlank() }?.let { add(it) }
                                            }.joinToString(" • ")
                                        if (subMeta.isNotEmpty()) {
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = subMeta,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Bottom Action Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { onAddSelected(selectedIds.toList()) },
                        enabled = selectedCount > 0,
                    ) {
                        Text(if (selectedCount > 0) "Add Selected ($selectedCount)" else "Add Selected")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditSetDialog(
    set: CollectibleSetModel,
    categories: List<CategoryModel>,
    countries: List<CountryModel>,
    allSections: List<CatalogSectionModel> = emptyList(),
    onSave: (CollectibleSetModel, Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by remember { mutableStateOf(set.name) }
    var code by remember { mutableStateOf(set.code ?: "") }
    var selectedCategoryId by remember { mutableStateOf(set.categoryId.ifBlank { categories.firstOrNull()?.id ?: "" }) }
    var selectedCountryId by remember { mutableStateOf(set.countryId ?: "") }
    var selectedSectionId by remember { mutableStateOf(set.sectionId) }
    var setType by remember { mutableStateOf(set.setType) }
    var description by remember { mutableStateOf(set.description ?: "") }
    var startYearText by remember { mutableStateOf(set.startYear?.toString() ?: "") }
    var endYearText by remember { mutableStateOf(set.endYear?.toString() ?: "") }
    var expectedCountText by remember { mutableStateOf(set.expectedItemsCount?.toString() ?: "") }

    var categoryDropdownExpanded by remember { mutableStateOf(false) }
    var countryDropdownExpanded by remember { mutableStateOf(false) }
    var sectionDropdownExpanded by remember { mutableStateOf(false) }

    val availableSectionsForSet =
        remember(allSections, selectedCountryId, selectedCategoryId) {
            allSections.filter { sec ->
                val matchesCountry =
                    selectedCountryId.isBlank() ||
                        sec.appliesToAllCountries ||
                        sec.countryId.isNullOrBlank() ||
                        sec.countryId == selectedCountryId ||
                        sec.countryIds.contains(selectedCountryId)
                val matchesCategory =
                    selectedCategoryId.isBlank() ||
                        sec.categoryId.isBlank() ||
                        sec.categoryId == selectedCategoryId
                matchesCountry && matchesCategory
            }
        }

    val buildUpdatedSet = {
        set.copy(
            name = name,
            code = code.takeIf { it.isNotBlank() },
            categoryId = selectedCategoryId,
            countryId = selectedCountryId.takeIf { it.isNotBlank() },
            sectionId = selectedSectionId,
            setType = setType,
            description = description.takeIf { it.isNotBlank() },
            startYear = startYearText.toLongOrNull(),
            endYear = endYearText.toLongOrNull(),
            expectedItemsCount = expectedCountText.toLongOrNull(),
        )
    }

    val isNew = set.id.isBlank()
    val isSaveEnabled = name.isNotBlank()

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.widthIn(min = 480.dp, max = 560.dp),
        title = { Text(if (isNew) "Create Set" else "Edit Set") },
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

                // Category selector
                if (categories.isNotEmpty()) {
                    val selectedCategory = categories.firstOrNull { it.id == selectedCategoryId }
                    ExposedDropdownMenuBox(
                        expanded = categoryDropdownExpanded,
                        onExpandedChange = { categoryDropdownExpanded = it },
                    ) {
                        OutlinedTextField(
                            value = selectedCategory?.name ?: "Select Category",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Category") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryDropdownExpanded) },
                            modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable),
                        )
                        ExposedDropdownMenu(
                            expanded = categoryDropdownExpanded,
                            onDismissRequest = { categoryDropdownExpanded = false },
                        ) {
                            categories.forEach { cat ->
                                DropdownMenuItem(
                                    text = { Text(cat.name) },
                                    onClick = {
                                        selectedCategoryId = cat.id
                                        categoryDropdownExpanded = false
                                    },
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }

                // Country selector
                val selectedCountry = countries.firstOrNull { it.id == selectedCountryId }
                ExposedDropdownMenuBox(
                    expanded = countryDropdownExpanded,
                    onExpandedChange = { countryDropdownExpanded = it },
                ) {
                    OutlinedTextField(
                        value = selectedCountry?.name ?: "None / Unassigned",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Country") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = countryDropdownExpanded) },
                        modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable),
                    )
                    ExposedDropdownMenu(
                        expanded = countryDropdownExpanded,
                        onDismissRequest = { countryDropdownExpanded = false },
                    ) {
                        DropdownMenuItem(
                            text = { Text("None / Unassigned") },
                            onClick = {
                                selectedCountryId = ""
                                selectedSectionId = null
                                countryDropdownExpanded = false
                            },
                        )
                        countries.forEach { country ->
                            DropdownMenuItem(
                                text = { Text(country.name) },
                                onClick = {
                                    if (selectedCountryId != country.id) {
                                        selectedCountryId = country.id
                                        selectedSectionId = null
                                    }
                                    countryDropdownExpanded = false
                                },
                            )
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))

                // Section selector
                val selectedSection = availableSectionsForSet.firstOrNull { it.id == selectedSectionId }
                val sectionDisplayTitle =
                    when {
                        selectedSectionId == null -> "Auto-resolve by year"
                        selectedSection != null -> selectedSection.name
                        else -> "Auto-resolve by year"
                    }
                ExposedDropdownMenuBox(
                    expanded = sectionDropdownExpanded,
                    onExpandedChange = { if (selectedCountryId.isNotBlank()) sectionDropdownExpanded = it },
                ) {
                    OutlinedTextField(
                        value = if (selectedCountryId.isBlank()) "Select Country first" else sectionDisplayTitle,
                        onValueChange = {},
                        readOnly = true,
                        enabled = selectedCountryId.isNotBlank(),
                        label = { Text("Catalog Section") },
                        trailingIcon = {
                            if (selectedCountryId.isNotBlank()) {
                                ExposedDropdownMenuDefaults.TrailingIcon(expanded = sectionDropdownExpanded)
                            }
                        },
                        modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable),
                    )
                    ExposedDropdownMenu(
                        expanded = sectionDropdownExpanded,
                        onDismissRequest = { sectionDropdownExpanded = false },
                    ) {
                        DropdownMenuItem(
                            text = { Text("Auto-resolve by year") },
                            onClick = {
                                selectedSectionId = null
                                sectionDropdownExpanded = false
                            },
                        )
                        availableSectionsForSet.forEach { sec ->
                            val range =
                                when {
                                    sec.startYear != null && sec.endYear != null -> " (${sec.startYear} - ${sec.endYear})"
                                    sec.startYear != null -> " (From ${sec.startYear})"
                                    else -> ""
                                }
                            DropdownMenuItem(
                                text = { Text("${sec.name}$range") },
                                onClick = {
                                    selectedSectionId = sec.id
                                    sectionDropdownExpanded = false
                                },
                            )
                        }
                    }
                }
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedButton(
                    onClick = { onSave(buildUpdatedSet(), true) },
                    enabled = isSaveEnabled,
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.List,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(if (isNew) "Save & Add Members" else "Save & Open Members")
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel")
                    }
                    Button(
                        onClick = { onSave(buildUpdatedSet(), false) },
                        enabled = isSaveEnabled,
                    ) {
                        Text("Save")
                    }
                }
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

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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.List
import androidx.compose.material.icons.automirrored.outlined.MergeType
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Inventory
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.edranor.omnix.feature.catalog.domain.CatalogSectionModel
import org.edranor.omnix.feature.catalog.domain.CollectibleSetModel
import org.edranor.omnix.feature.catalog.domain.SetCompletenessResult
import org.edranor.omnix.feature.catalog.presentation.SetsViewModel
import org.edranor.omnix.feature.catalog.ui.dialogs.AddItemsToSetDialog
import org.edranor.omnix.feature.catalog.ui.dialogs.AddValuationDialog
import org.edranor.omnix.feature.catalog.ui.dialogs.DiscoveryQueueDialog
import org.edranor.omnix.feature.catalog.ui.dialogs.EditSetDialog
import org.edranor.omnix.feature.catalog.ui.dialogs.MergeSetDialog
import org.edranor.omnix.feature.catalog.ui.dialogs.SetMembersDialog
import org.edranor.omnix.ui.components.CategorySelectorChip
import org.edranor.omnix.ui.components.CountrySelectorChip
import org.edranor.omnix.ui.components.CreateEditSectionDialog
import org.edranor.omnix.ui.components.SectionSelectorChip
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
    var setForMerging by remember { mutableStateOf<CollectibleSetModel?>(null) }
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
                val hierarchicalSetsBySection =
                    remember(state.setsBySection) {
                        state.setsBySection.mapValues { (_, setsInSection) ->
                            org.edranor.omnix.feature.catalog.domain.CollectibleSetUtils.buildHierarchicalList(
                                setsInSection,
                            ) { it.set }
                        }
                    }
                val hierarchicalSets =
                    remember(state.sets) {
                        org.edranor.omnix.feature.catalog.domain.CollectibleSetUtils.buildHierarchicalList(
                            state.sets,
                        ) { it.set }
                    }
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
                                val sets = hierarchicalSetsBySection[section] ?: emptyList()
                                items(sets, key = { it.set.id }) { completenessResult ->
                                    SetCard(
                                        result = completenessResult,
                                        onClick = { viewModel.onIntent(SetsViewModel.Intent.SelectSet(completenessResult.set.id)) },
                                        onManageMembers = {
                                            viewModel.onIntent(SetsViewModel.Intent.SelectSet(completenessResult.set.id))
                                        },
                                        onViewInCatalog = onViewInCatalog,
                                        onViewInInventory = onViewInInventory,
                                        onEdit = { viewModel.onIntent(SetsViewModel.Intent.SetEditingSet(completenessResult.set)) },
                                        onMerge = { setForMerging = completenessResult.set },
                                        onDelete = { setToDelete = completenessResult.set },
                                    )
                                }
                            }
                        }
                    } else {
                        items(hierarchicalSets, key = { it.set.id }) { completenessResult ->
                            SetCard(
                                result = completenessResult,
                                onClick = { viewModel.onIntent(SetsViewModel.Intent.SelectSet(completenessResult.set.id)) },
                                onManageMembers = {
                                    viewModel.onIntent(SetsViewModel.Intent.SelectSet(completenessResult.set.id))
                                },
                                onViewInCatalog = onViewInCatalog,
                                onViewInInventory = onViewInInventory,
                                onEdit = { viewModel.onIntent(SetsViewModel.Intent.SetEditingSet(completenessResult.set)) },
                                onMerge = { setForMerging = completenessResult.set },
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
                    availableSections = state.catalogSections,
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
                    onConfirmAll = {
                        viewModel.onIntent(SetsViewModel.Intent.ConfirmAllCandidates)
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
                val hasSubSets = state.sets.any { it.set.parentSetId == set.id }
                val deleteWarning =
                    if (hasSubSets) {
                        "Are you sure you want to delete \"${set.name}\"? Warning: This set has child sub-sets which will also be deleted. (Catalog items will remain intact)."
                    } else {
                        "Are you sure you want to delete \"${set.name}\"? This removes the set definition, but will not delete any items from your catalog."
                    }
                AlertDialog(
                    onDismissRequest = { setToDelete = null },
                    title = { Text("Delete Set") },
                    text = { Text(deleteWarning) },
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
            if (state.isEditingSet) {
                state.editingSet?.let { editingSet ->
                    EditSetDialog(
                        set = editingSet,
                        categories = state.categories,
                        countries = state.countries,
                        allSections = state.allSections,
                        allSets = state.sets.map { it.set },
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
            }

            // Add Valuation Dialog
            if (state.isAddingValuation) {
                state.selectedSet?.let { selSet ->
                    AddValuationDialog(
                        setId = selSet.id,
                        defaultCurrency = state.baseCurrency,
                        onSave = { valModel, publish ->
                            viewModel.onIntent(SetsViewModel.Intent.SaveValuation(valModel, publish))
                        },
                        onDismiss = { viewModel.onIntent(SetsViewModel.Intent.SetAddingValuation(false)) },
                    )
                }
            }

            // Add Items to Set Dialog (Unified Item Picker with Search & Saved Filters)
            if (state.isAddItemsDialogOpen) {
                state.selectedSet?.let { selSet ->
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

            if (setForMerging != null) {
                val source = setForMerging!!
                MergeSetDialog(
                    sourceSet = source,
                    allSets = state.allSets.map { it.set },
                    onDismissRequest = { setForMerging = null },
                    onConfirmMerge = { targetSetId, sourceSetId, preserveTargetMetadata ->
                        viewModel.onIntent(
                            SetsViewModel.Intent.MergeSets(
                                targetSetId = targetSetId,
                                sourceSetId = sourceSetId,
                                preserveTargetMetadata = preserveTargetMetadata,
                            ),
                        )
                        setForMerging = null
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
    onMerge: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
) {
    val set = result.set
    val isChild = !set.parentSetId.isNullOrBlank()
    Card(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(start = if (isChild) 20.dp else 0.dp)
                .clickable(onClick = onClick),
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = if (isChild) "↳ ${set.name}" else set.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    if (set.isImported) {
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                        ) {
                            Text(
                                text = "Imported",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                            )
                        }
                    } else if (set.isAutoDiscovered) {
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                        ) {
                            Text(
                                text = "Auto",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                            )
                        }
                    }
                }
                Spacer(Modifier.height(2.dp))
                val subtitle =
                    buildList {
                        if (isChild && !set.parentSetName.isNullOrBlank()) {
                            add("Sub-set of ${set.parentSetName}")
                        }
                        set.categoryName?.let { add(it) }
                        set.displayCountry?.takeIf { it.isNotBlank() }?.let { add(it) }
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
                if (onMerge != null) {
                    IconButton(
                        onClick = onMerge,
                        modifier = Modifier.size(32.dp),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.MergeType,
                            contentDescription = "Merge Set",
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

internal fun formatPrice(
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

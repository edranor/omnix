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
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.automirrored.outlined.ViewSidebar
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Inventory
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.VerticalDivider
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import org.edranor.omnix.feature.catalog.domain.CatalogSectionModel
import org.edranor.omnix.feature.catalog.domain.CollectibleSetModel
import org.edranor.omnix.feature.catalog.domain.SetCompletenessResult
import org.edranor.omnix.feature.catalog.presentation.SetsViewModel
import org.edranor.omnix.feature.catalog.presentation.SetsViewState
import org.edranor.omnix.feature.catalog.ui.components.SetsNavigationSidebar
import org.edranor.omnix.feature.catalog.ui.dialogs.AddItemsToSetDialog
import org.edranor.omnix.feature.catalog.ui.dialogs.AddValuationDialog
import org.edranor.omnix.feature.catalog.ui.dialogs.DiscoveryQueueDialog
import org.edranor.omnix.feature.catalog.ui.dialogs.EditSetDialog
import org.edranor.omnix.feature.catalog.ui.dialogs.MergeSetDialog
import org.edranor.omnix.feature.catalog.ui.dialogs.SetMembersDialog
import org.edranor.omnix.feature.referencedata.domain.CountryModel
import org.edranor.omnix.ui.components.CategorySelectorChip
import org.edranor.omnix.ui.components.CreateEditSectionDialog
import org.edranor.omnix.ui.components.formatSectionYears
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

    var isSidebarVisible by remember { mutableStateOf(true) }
    var isDrawerOpen by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWideScreen = maxWidth >= 720.dp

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
                        }
                    },
                    navigationIcon = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = onBack) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Back",
                                )
                            }
                            val isSidebarActive = if (isWideScreen) isSidebarVisible else isDrawerOpen
                            IconButton(
                                onClick = {
                                    if (isWideScreen) {
                                        isSidebarVisible = !isSidebarVisible
                                    } else {
                                        isDrawerOpen = !isDrawerOpen
                                    }
                                },
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.ViewSidebar,
                                    contentDescription = if (isSidebarActive) "Hide Sections sidebar" else "Show Sections sidebar",
                                    tint = if (isSidebarActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    },
                    actions = {
                        Button(
                            onClick = { viewModel.onIntent(SetsViewModel.Intent.RunDiscovery) },
                            enabled = !state.isRunningDiscovery,
                            modifier = Modifier.height(36.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                        ) {
                            if (state.isRunningDiscovery) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("Discovering...", style = MaterialTheme.typography.labelMedium)
                            } else {
                                Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Discover Sets", style = MaterialTheme.typography.labelMedium)
                            }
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
                if (state.isRunningDiscovery) {
                    Surface(
                        modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shadowElevation = 4.dp,
                    ) {
                        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = state.discoveryProgressMessage ?: "Discovering collectible sets...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            LinearProgressIndicator(
                                modifier = Modifier.fillMaxWidth().height(3.dp),
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.2f),
                            )
                        }
                    }
                }

                var setToDelete by remember { mutableStateOf<CollectibleSetModel?>(null) }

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

                if (isWideScreen) {
                    Row(modifier = Modifier.fillMaxSize()) {
                        if (isSidebarVisible) {
                            SetsNavigationSidebar(
                                countries = state.countries,
                                countryGroups = state.countryGroups,
                                selectedCountryId = state.selectedCountryId,
                                selectedCountryGroupId = state.selectedCountryGroupId,
                                selectedSectionId = state.selectedSectionId,
                                allSets = state.allSets,
                                allSections = state.allSections.ifEmpty { state.catalogSections },
                                onSelectAll = { viewModel.selectCountryAndSection(null, null) },
                                onSelectCountry = { country -> viewModel.selectCountry(country) },
                                onSelectCountryGroup = { group -> viewModel.selectCountryGroup(group) },
                                onSelectSection = { country, section -> viewModel.selectCountryAndSection(country, section) },
                                onCloseSidebar = { isSidebarVisible = false },
                                modifier = Modifier.width(280.dp).fillMaxHeight(),
                            )
                            VerticalDivider(
                                modifier = Modifier.fillMaxHeight(),
                                thickness = 1.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                            )
                        } else {
                            Surface(
                                onClick = { isSidebarVisible = true },
                                modifier = Modifier.width(36.dp).fillMaxHeight(),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                            ) {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.TopCenter,
                                ) {
                                    IconButton(
                                        onClick = { isSidebarVisible = true },
                                        modifier = Modifier.padding(top = 8.dp).size(28.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Outlined.ViewSidebar,
                                            contentDescription = "Show Sections sidebar",
                                            modifier = Modifier.size(18.dp),
                                            tint = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                }
                            }
                            VerticalDivider(
                                modifier = Modifier.fillMaxHeight(),
                                thickness = 1.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                            )
                        }
                        Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                            SetsListContent(
                                state = state,
                                hierarchicalSets = hierarchicalSets,
                                hierarchicalSetsBySection = hierarchicalSetsBySection,
                                expandedSections = expandedSections,
                                searchQuery = searchQuery,
                                onSearchQueryChange = { searchQuery = it },
                                onViewInCatalog = onViewInCatalog,
                                onViewInInventory = onViewInInventory,
                                onSelectSet = { id -> viewModel.onIntent(SetsViewModel.Intent.SelectSet(id)) },
                                onEditSet = { set -> viewModel.onIntent(SetsViewModel.Intent.SetEditingSet(set)) },
                                onMergeSet = { set -> setForMerging = set },
                                onDeleteSet = { set -> setToDelete = set },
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
                                onClearSection = { viewModel.onIntent(SetsViewModel.Intent.SelectSection(null)) },
                                onSelectCountry = { country -> viewModel.selectCountry(country) },
                                onClearCountry = { viewModel.selectCountryAndSection(null, null) },
                                onDiscover = { viewModel.onIntent(SetsViewModel.Intent.RunDiscovery) },
                            )
                        }
                    }
                } else {
                    Box(modifier = Modifier.fillMaxSize()) {
                        SetsListContent(
                            state = state,
                            hierarchicalSets = hierarchicalSets,
                            hierarchicalSetsBySection = hierarchicalSetsBySection,
                            expandedSections = expandedSections,
                            searchQuery = searchQuery,
                            onSearchQueryChange = { searchQuery = it },
                            onViewInCatalog = onViewInCatalog,
                            onViewInInventory = onViewInInventory,
                            onSelectSet = { id -> viewModel.onIntent(SetsViewModel.Intent.SelectSet(id)) },
                            onEditSet = { set -> viewModel.onIntent(SetsViewModel.Intent.SetEditingSet(set)) },
                            onMergeSet = { set -> setForMerging = set },
                            onDeleteSet = { set -> setToDelete = set },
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
                            onClearSection = { viewModel.onIntent(SetsViewModel.Intent.SelectSection(null)) },
                            onSelectCountry = { country -> viewModel.selectCountry(country) },
                            onClearCountry = { viewModel.selectCountryAndSection(null, null) },
                            onDiscover = { viewModel.onIntent(SetsViewModel.Intent.RunDiscovery) },
                            onOpenDrawer = { isDrawerOpen = true },
                        )

                        if (isDrawerOpen) {
                            Dialog(
                                onDismissRequest = { isDrawerOpen = false },
                                properties = DialogProperties(usePlatformDefaultWidth = false),
                            ) {
                                Box(
                                    modifier =
                                        Modifier
                                            .fillMaxSize()
                                            .background(Color.Black.copy(alpha = 0.45f))
                                            .clickable { isDrawerOpen = false },
                                ) {
                                    Surface(
                                        modifier =
                                            Modifier
                                                .width(300.dp)
                                                .fillMaxHeight()
                                                .clickable(enabled = false) {},
                                        color = MaterialTheme.colorScheme.surface,
                                        shadowElevation = 8.dp,
                                    ) {
                                        SetsNavigationSidebar(
                                            countries = state.countries,
                                            countryGroups = state.countryGroups,
                                            selectedCountryId = state.selectedCountryId,
                                            selectedCountryGroupId = state.selectedCountryGroupId,
                                            selectedSectionId = state.selectedSectionId,
                                            allSets = state.allSets,
                                            allSections = state.allSections.ifEmpty { state.catalogSections },
                                            onSelectAll = {
                                                viewModel.selectCountryAndSection(null, null)
                                                isDrawerOpen = false
                                            },
                                            onSelectCountry = { country ->
                                                viewModel.selectCountry(country)
                                                isDrawerOpen = false
                                            },
                                            onSelectCountryGroup = { group ->
                                                viewModel.selectCountryGroup(group)
                                                isDrawerOpen = false
                                            },
                                            onSelectSection = { country, section ->
                                                viewModel.selectCountryAndSection(country, section)
                                                isDrawerOpen = false
                                            },
                                            onCloseSidebar = { isDrawerOpen = false },
                                            modifier = Modifier.fillMaxSize(),
                                        )
                                    }
                                }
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
    isDiscovering: Boolean = false,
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
        Button(
            onClick = onDiscover,
            enabled = !isDiscovering,
            modifier = Modifier.height(36.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
        ) {
            if (isDiscovering) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onPrimary,
                )
                Spacer(Modifier.width(6.dp))
                Text("Discovering sets...", style = MaterialTheme.typography.labelMedium)
            } else {
                Text("Discover Sets Now", style = MaterialTheme.typography.labelMedium)
            }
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
    customTitle: String? = null,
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
            val title = customTitle ?: section?.name ?: "Other Sets"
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
                Icon(
                    imageVector = if (isExpanded) Icons.Outlined.FolderOpen else Icons.Outlined.Folder,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.primary,
                )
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
private fun SetsListContent(
    state: SetsViewState,
    hierarchicalSets: List<SetCompletenessResult>,
    hierarchicalSetsBySection: Map<CatalogSectionModel?, List<SetCompletenessResult>>,
    expandedSections: androidx.compose.runtime.snapshots.SnapshotStateMap<String, Boolean>,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onViewInCatalog: ((CollectibleSetModel) -> Unit)?,
    onViewInInventory: ((CollectibleSetModel) -> Unit)?,
    onSelectSet: (String) -> Unit,
    onEditSet: (CollectibleSetModel) -> Unit,
    onMergeSet: (CollectibleSetModel) -> Unit,
    onDeleteSet: (CollectibleSetModel) -> Unit,
    onEditSection: (CatalogSectionModel) -> Unit,
    onAddSetToSection: (CatalogSectionModel) -> Unit,
    onClearSection: () -> Unit,
    onSelectCountry: (CountryModel) -> Unit,
    onClearCountry: () -> Unit,
    onDiscover: () -> Unit,
    onOpenDrawer: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (onOpenDrawer != null) {
                OutlinedButton(
                    onClick = onOpenDrawer,
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                    modifier = Modifier.height(40.dp),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ViewSidebar,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Sections", style = MaterialTheme.typography.labelMedium)
                }
            }
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                placeholder = { Text("Filter sets by name or code...", style = MaterialTheme.typography.bodySmall) },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, modifier = Modifier.size(16.dp)) },
                trailingIcon = {
                    if (searchQuery.isNotBlank()) {
                        IconButton(onClick = { onSearchQueryChange("") }, modifier = Modifier.size(20.dp)) {
                            Icon(Icons.Outlined.Clear, contentDescription = "Clear search", modifier = Modifier.size(14.dp))
                        }
                    }
                },
                singleLine = true,
                modifier = Modifier.weight(1f),
                textStyle = MaterialTheme.typography.bodySmall,
                shape = RoundedCornerShape(8.dp),
            )
        }

        if (state.isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else if (state.sets.isEmpty() && state.selectedCountryId == null && state.selectedCountryGroupId == null) {
            EmptySetsPlaceholder(
                onDiscover = onDiscover,
                isDiscovering = state.isRunningDiscovery,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
        } else {
            val displayedHierarchicalSets =
                remember(hierarchicalSets, searchQuery) {
                    if (searchQuery.isBlank()) {
                        hierarchicalSets
                    } else {
                        hierarchicalSets.filter {
                            it.set.name.contains(searchQuery, ignoreCase = true) ||
                                it.set.code?.contains(searchQuery, ignoreCase = true) == true
                        }
                    }
                }

            val hasCountryFilter = state.selectedCountryId != null || state.selectedCountryGroupId != null
            val isGroupedBySection = hasCountryFilter && state.selectedSectionId == null && state.setsBySection.isNotEmpty()

            val selectedCountry =
                when {
                    state.selectedCountryId == SetsViewModel.UNIVERSAL_COUNTRY_ID -> SetsViewModel.UniversalCountry
                    state.selectedCountryId != null -> state.countries.find { it.id == state.selectedCountryId }
                    else -> null
                }
            val selectedCountryGroup =
                state.selectedCountryGroupId?.let { gid -> state.countryGroups.find { it.id == gid } }
            val selectedCountryKey = state.selectedCountryId ?: state.selectedCountryGroupId ?: "__selected_country__"
            val isSelectedCountryExpanded = expandedSections[selectedCountryKey] ?: true

            val totalCountrySetsCount =
                remember(state.allSets, state.allSections, state.selectedCountryId, state.selectedCountryGroupId) {
                    if (state.selectedCountryId != null) {
                        val cid = state.selectedCountryId
                        state.allSets.count { result ->
                            if (cid == SetsViewModel.UNIVERSAL_COUNTRY_ID) {
                                result.set.countryId == null &&
                                    (
                                        result.set.sectionId == null ||
                                            state.allSections.none {
                                                    s ->
                                                s.id == result.set.sectionId && s.countryId != null
                                            }
                                    )
                            } else {
                                result.set.countryId == cid ||
                                    (
                                        result.set.countryId == null &&
                                            state.allSections.any {
                                                    s ->
                                                s.id == result.set.sectionId && s.countryId == cid
                                            }
                                    )
                            }
                        }
                    } else if (state.selectedCountryGroupId != null) {
                        val group = state.countryGroups.find { it.id == state.selectedCountryGroupId }
                        val memberIds = group?.memberCountryIds?.toSet() ?: emptySet()
                        state.allSets.count { result ->
                            result.set.countryId in memberIds ||
                                (
                                    result.set.countryId == null &&
                                        state.allSections.any {
                                                s ->
                                            s.id == result.set.sectionId && s.countryId in memberIds
                                        }
                                )
                        }
                    } else {
                        0
                    }
                }

            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (hasCountryFilter) {
                    item(key = "selected_country_header") {
                        CountryHeader(
                            country = selectedCountry,
                            customTitle = selectedCountryGroup?.name,
                            count = if (searchQuery.isNotBlank()) displayedHierarchicalSets.size else totalCountrySetsCount,
                            isExpanded = isSelectedCountryExpanded,
                            onToggleExpand = { expandedSections[selectedCountryKey] = !isSelectedCountryExpanded },
                            onClearCountry = onClearCountry,
                        )
                    }
                }

                if (!hasCountryFilter || isSelectedCountryExpanded) {
                    if (displayedHierarchicalSets.isEmpty()) {
                        item(key = "no_sets_found") {
                            Box(
                                modifier = Modifier.fillMaxWidth().padding(32.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = if (searchQuery.isNotBlank()) "No sets match \"$searchQuery\"" else "No sets found for this selection.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    } else {
                        if (state.selectedSectionId != null) {
                            val activeSection =
                                state.catalogSections.find { it.id == state.selectedSectionId }
                                    ?: state.allSections.find { it.id == state.selectedSectionId }
                            if (activeSection != null) {
                                item(key = "__active_section_banner__") {
                                    ActiveSectionBanner(
                                        section = activeSection,
                                        onClearSection = onClearSection,
                                        onEditSection = onEditSection,
                                        onAddSetToSection = onAddSetToSection,
                                    )
                                }
                            }
                        }

                        if (searchQuery.isNotBlank()) {
                            items(displayedHierarchicalSets, key = { it.set.id }) { completenessResult ->
                                SetCard(
                                    result = completenessResult,
                                    onClick = { onSelectSet(completenessResult.set.id) },
                                    onManageMembers = { onSelectSet(completenessResult.set.id) },
                                    onViewInCatalog = onViewInCatalog,
                                    onViewInInventory = onViewInInventory,
                                    onEdit = { onEditSet(completenessResult.set) },
                                    onMerge = { onMergeSet(completenessResult.set) },
                                    onDelete = { onDeleteSet(completenessResult.set) },
                                )
                            }
                        } else if (isGroupedBySection) {
                            val isUniversal = state.selectedCountryId == SetsViewModel.UNIVERSAL_COUNTRY_ID
                            state.setsBySection.forEach { (section, setsInSection) ->
                                val sectionKey = section?.id ?: "unassigned"
                                val isExpanded = expandedSections[sectionKey] ?: true
                                item(key = "section_header_$sectionKey") {
                                    SectionHeader(
                                        section = section,
                                        count = setsInSection.size,
                                        isExpanded = isExpanded,
                                        onToggleExpand = { expandedSections[sectionKey] = !isExpanded },
                                        onEditSection = onEditSection,
                                        onAddSetToSection = onAddSetToSection,
                                        customTitle = if (section == null && isUniversal) "Other / Universal Sets" else null,
                                    )
                                }
                                if (isExpanded) {
                                    val sets = hierarchicalSetsBySection[section] ?: emptyList()
                                    items(sets, key = { it.set.id }) { completenessResult ->
                                        SetCard(
                                            result = completenessResult,
                                            onClick = { onSelectSet(completenessResult.set.id) },
                                            onManageMembers = { onSelectSet(completenessResult.set.id) },
                                            onViewInCatalog = onViewInCatalog,
                                            onViewInInventory = onViewInInventory,
                                            onEdit = { onEditSet(completenessResult.set) },
                                            onMerge = { onMergeSet(completenessResult.set) },
                                            onDelete = { onDeleteSet(completenessResult.set) },
                                        )
                                    }
                                }
                            }
                        } else if (state.selectedSectionId != null || hasCountryFilter) {
                            items(displayedHierarchicalSets, key = { it.set.id }) { completenessResult ->
                                SetCard(
                                    result = completenessResult,
                                    onClick = { onSelectSet(completenessResult.set.id) },
                                    onManageMembers = { onSelectSet(completenessResult.set.id) },
                                    onViewInCatalog = onViewInCatalog,
                                    onViewInInventory = onViewInInventory,
                                    onEdit = { onEditSet(completenessResult.set) },
                                    onMerge = { onMergeSet(completenessResult.set) },
                                    onDelete = { onDeleteSet(completenessResult.set) },
                                )
                            }
                        } else {
                            val setsByCountry =
                                linkedMapOf<CountryModel?, MutableList<SetCompletenessResult>>()
                            for (item in displayedHierarchicalSets) {
                                val country =
                                    state.countries.find { it.id == item.set.countryId }
                                        ?: run {
                                            val sec = state.allSections.find { it.id == item.set.sectionId }
                                            state.countries.find { it.id == sec?.countryId }
                                        }
                                setsByCountry.getOrPut(country) { mutableListOf() }.add(item)
                            }

                            setsByCountry.forEach { (country, countrySets) ->
                                val countryKey = country?.id ?: "__unassigned_country__"
                                val isCountryExpanded = expandedSections[countryKey] ?: true
                                item(key = "country_header_$countryKey") {
                                    CountryHeader(
                                        country = country,
                                        count = countrySets.size,
                                        isExpanded = isCountryExpanded,
                                        onToggleExpand = { expandedSections[countryKey] = !isCountryExpanded },
                                        onSelectCountry = { onSelectCountry(country ?: SetsViewModel.UniversalCountry) },
                                    )
                                }
                                if (isCountryExpanded) {
                                    items(countrySets, key = { it.set.id }) { completenessResult ->
                                        SetCard(
                                            result = completenessResult,
                                            onClick = { onSelectSet(completenessResult.set.id) },
                                            onManageMembers = { onSelectSet(completenessResult.set.id) },
                                            onViewInCatalog = onViewInCatalog,
                                            onViewInInventory = onViewInInventory,
                                            onEdit = { onEditSet(completenessResult.set) },
                                            onMerge = { onMergeSet(completenessResult.set) },
                                            onDelete = { onDeleteSet(completenessResult.set) },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ActiveSectionBanner(
    section: CatalogSectionModel,
    onClearSection: () -> Unit,
    onEditSection: (CatalogSectionModel) -> Unit,
    onAddSetToSection: (CatalogSectionModel) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f, fill = false)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Folder,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = section.displayName?.takeIf { it.isNotBlank() } ?: section.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    val years = formatSectionYears(section)
                    if (years.isNotBlank()) {
                        Text(
                            text = "($years)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                section.description?.takeIf { it.isNotBlank() }?.let { desc ->
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = desc,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                IconButton(
                    onClick = { onAddSetToSection(section) },
                    modifier = Modifier.size(28.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = "Add set to section",
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
                IconButton(
                    onClick = { onEditSection(section) },
                    modifier = Modifier.size(28.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = "Edit section",
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                OutlinedButton(
                    onClick = onClearSection,
                    modifier = Modifier.height(28.dp),
                ) {
                    Text("All Sections", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

@Composable
private fun CountryHeader(
    country: CountryModel?,
    count: Int,
    isExpanded: Boolean = true,
    onToggleExpand: (() -> Unit)? = null,
    onSelectCountry: (() -> Unit)? = null,
    onClearCountry: (() -> Unit)? = null,
    customTitle: String? = null,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
        shape = RoundedCornerShape(8.dp),
        modifier =
            modifier
                .fillMaxWidth()
                .padding(top = 10.dp, bottom = 4.dp)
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
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f, fill = false),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Public,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = customTitle ?: country?.displayName?.takeIf { it.isNotBlank() } ?: country?.name ?: "Universal / Other Countries",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (onClearCountry != null) {
                    OutlinedButton(
                        onClick = onClearCountry,
                        modifier = Modifier.height(28.dp),
                    ) {
                        Text("All Countries", style = MaterialTheme.typography.labelSmall)
                    }
                } else if (onSelectCountry != null) {
                    TextButton(
                        onClick = onSelectCountry,
                        modifier = Modifier.height(28.dp),
                    ) {
                        Text("Focus Country", style = MaterialTheme.typography.labelSmall)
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
                        contentDescription = if (isExpanded) "Collapse" else "Expand",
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

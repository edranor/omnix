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

package org.edranor.omnix.feature.referencedata.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import omnix.shared.generated.resources.*
import org.edranor.omnix.feature.catalog.presentation.PublishersViewModel
import org.edranor.omnix.feature.catalog.ui.CatalogEditor
import org.edranor.omnix.feature.referencedata.presentation.CategoriesViewModel
import org.edranor.omnix.feature.referencedata.presentation.ConditionsViewModel
import org.edranor.omnix.feature.referencedata.presentation.CountriesViewModel
import org.edranor.omnix.feature.referencedata.presentation.DataSourcesViewModel
import org.edranor.omnix.feature.referencedata.presentation.DenominationsViewModel
import org.edranor.omnix.theme.Dimens
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/**
 * The screen for managing application reference data.
 *
 * It provides a split-pane layout with a list of tables on the left and
 * an editor for the selected table on the right. Supported editors include
 * Catalogs, Countries, Denominations, Categories, and Conditions.
 *
 * @param onBack Callback invoked when the user navigates back.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName")
fun ReferenceDataScreen(onBack: () -> Unit) {
    val tables = listOf("Publishers", "Categories", "Conditions", "Countries", "Data Sources", "Denominations", "Locations").sorted()
    var selectedTable by remember { mutableStateOf(tables.first()) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(Res.string.reference_data)) },
                actions = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Close",
                        )
                    }
                },
                modifier =
                    Modifier.background(
                        androidx.compose.ui.graphics.Brush.horizontalGradient(
                            colors =
                                listOf(
                                    MaterialTheme.colorScheme.primaryContainer,
                                    MaterialTheme.colorScheme.surfaceVariant,
                                ),
                        ),
                    ),
                colors =
                    TopAppBarDefaults.topAppBarColors(
                        containerColor = androidx.compose.ui.graphics.Color.Transparent,
                        titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        actionIconContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
            )
        },
    ) { padding ->
        Row(modifier = Modifier.fillMaxSize().padding(padding)) {
            // Master Pane (Left)
            Column(modifier = Modifier.width(Dimens.sidePanelWidth).fillMaxHeight().padding(Dimens.paddingMedium)) {
                Text(
                    stringResource(Res.string.tables),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(bottom = Dimens.paddingMedium),
                )
                tables.forEach { table ->
                    TextButton(
                        onClick = { selectedTable = table },
                        modifier = Modifier.fillMaxWidth().padding(vertical = Dimens.paddingExtraSmall),
                    ) {
                        Text(
                            table,
                            color = if (selectedTable == table) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.fillMaxWidth(),
                            textAlign = androidx.compose.ui.text.style.TextAlign.Start,
                        )
                    }
                }
            }

            // Divider
            Box(
                modifier =
                    Modifier.width(
                        Dimens.dividerThickness,
                    ).fillMaxHeight().background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f)),
            )

            // Detail Pane (Right)
            Box(modifier = Modifier.weight(1f).fillMaxHeight().padding(Dimens.paddingMedium)) {
                when (selectedTable) {
                    "Publishers" -> {
                        val vm: PublishersViewModel = koinViewModel()
                        val catalogs by vm.catalogs.collectAsState(initial = emptyList())
                        val editingCatalog by vm.editingCatalog.collectAsState()
                        val deletingCatalog by vm.deletingCatalog.collectAsState()
                        val isAdding by vm.isAddingCatalog.collectAsState()
                        val appError by vm.appError.collectAsState()

                        CatalogEditor(
                            catalogs = catalogs,
                            editingCatalog = editingCatalog,
                            deletingCatalog = deletingCatalog,
                            isAdding = isAdding,
                            appError = appError,
                            onSetAdding = vm::setAddingPublisher,
                            onSetEditing = vm::setEditingPublisher,
                            onAttemptDelete = vm::attemptDeletePublisher,
                            onConfirmDelete = vm::confirmDeletePublisher,
                            onCancelDelete = vm::cancelDeletePublisher,
                            onSave = vm::savePublisher,
                            onClearError = vm::clearError,
                        )
                    }
                    "Data Sources" -> {
                        val vm: DataSourcesViewModel = koinViewModel()
                        val dataSources by vm.dataSources.collectAsState(initial = emptyList())
                        val editingDataSource by vm.editingDataSource.collectAsState()
                        val deletingDataSource by vm.deletingDataSource.collectAsState()
                        val isAdding by vm.isAddingDataSource.collectAsState()
                        val appError by vm.appError.collectAsState()

                        DataSourceEditor(
                            dataSources = dataSources,
                            editingDataSource = editingDataSource,
                            deletingDataSource = deletingDataSource,
                            isAdding = isAdding,
                            appError = appError,
                            onSetAdding = vm::setAddingDataSource,
                            onSetEditing = vm::setEditingDataSource,
                            onAttemptDelete = vm::attemptDeleteDataSource,
                            onConfirmDelete = vm::confirmDeleteDataSource,
                            onCancelDelete = vm::cancelDeleteDataSource,
                            onSave = vm::saveDataSource,
                            onClearError = vm::clearError,
                        )
                    }
                    "Countries" -> {
                        val vm: CountriesViewModel = koinViewModel()
                        val countries by vm.countries.collectAsState(initial = emptyList())
                        val catalogs by vm.catalogs.collectAsState(initial = emptyList())
                        val categories by vm.categories.collectAsState(initial = emptyList())
                        val editingCountry by vm.editingCountry.collectAsState()
                        val deletingCountry by vm.deletingCountry.collectAsState()
                        val isAdding by vm.isAddingCountry.collectAsState()
                        val appError by vm.appError.collectAsState()
                        val countryDefaultCatalogs = editingCountry?.let { vm.getCountryDefaultPublishers(it.id) } ?: emptyMap()

                        CountryEditor(
                            countries = countries,
                            catalogs = catalogs,
                            categories = categories,
                            editingCountry = editingCountry,
                            deletingCountry = deletingCountry,
                            isAdding = isAdding,
                            appError = appError,
                            countryDefaultCatalogs = countryDefaultCatalogs,
                            onSetAdding = vm::setAddingCountry,
                            onSetEditing = vm::setEditingCountry,
                            onAttemptDelete = vm::attemptDeleteCountry,
                            onConfirmDelete = vm::confirmDeleteCountry,
                            onCancelDelete = vm::cancelDeleteCountry,
                            onSave = vm::saveCountry,
                            onClearError = vm::clearError,
                        )
                    }
                    "Categories" -> {
                        val vm: CategoriesViewModel = koinViewModel()
                        val categories by vm.categories.collectAsState(initial = emptyList())
                        val catalogs by vm.catalogs.collectAsState(initial = emptyList())
                        val editingCategory by vm.editingCategory.collectAsState()
                        val deletingCategory by vm.deletingCategory.collectAsState()
                        val isAdding by vm.isAddingCategory.collectAsState()
                        val appError by vm.appError.collectAsState()

                        CategoryEditor(
                            categories = categories,
                            catalogs = catalogs,
                            editingCategory = editingCategory,
                            deletingCategory = deletingCategory,
                            isAdding = isAdding,
                            appError = appError,
                            onSetAdding = vm::setAddingCategory,
                            onSetEditing = vm::setEditingCategory,
                            onAttemptDelete = vm::attemptDeleteCategory,
                            onConfirmDelete = vm::confirmDeleteCategory,
                            onCancelDelete = vm::cancelDeleteCategory,
                            onSave = vm::saveCategory,
                            onInferSchema = vm::inferSchemaForCategory,
                            onClearError = vm::clearError,
                            onFetchOrphanKeys = vm::getOrphanKeys,
                        )
                    }
                    "Denominations" -> {
                        val vm: DenominationsViewModel = koinViewModel()
                        val denominations by vm.denominations.collectAsState(initial = emptyList())
                        val countries by vm.countries.collectAsState(initial = emptyList())
                        val categories by vm.categories.collectAsState(initial = emptyList())
                        val editingSymbol by vm.editingSymbolDenomination.collectAsState()
                        val editingDenom by vm.editingDenomination.collectAsState()
                        val appError by vm.appError.collectAsState()

                        DenominationEditor(
                            denominations = denominations,
                            countries = countries,
                            categories = categories,
                            editingSymbolDenomination = editingSymbol,
                            editingDenomination = editingDenom,
                            appError = appError,
                            onSetEditingSymbol = vm::setEditingSymbolDenomination,
                            onSetEditingDenomination = vm::setEditingDenomination,
                            onUpdateDetails = vm::updateDetails,
                            onCreateMappingRule = { sourceId, targetId, categoryId, multiplier, asFraction ->
                                val source = denominations.find { it.id == sourceId }
                                if (source != null) {
                                    vm.applyRule(source, targetId, categoryId, multiplier, asFraction)
                                }
                            },
                            onClearError = vm::clearError,
                        )
                    }
                    "Conditions" -> {
                        val vm: ConditionsViewModel = koinViewModel()
                        val conditions by vm.conditions.collectAsState(initial = emptyList())
                        val categories by vm.categories.collectAsState(initial = emptyList())
                        val editingCondition by vm.editingCondition.collectAsState()
                        val deletingCondition by vm.deletingCondition.collectAsState()
                        val isAdding by vm.isAddingCondition.collectAsState()
                        val appError by vm.appError.collectAsState()

                        ConditionEditor(
                            conditions = conditions,
                            categories = categories,
                            editingCondition = editingCondition,
                            deletingCondition = deletingCondition,
                            isAdding = isAdding,
                            appError = appError,
                            onSetAdding = vm::setAddingCondition,
                            onSetEditing = vm::setEditingCondition,
                            onAttemptDelete = vm::attemptDeleteCondition,
                            onConfirmDelete = vm::confirmDeleteCondition,
                            onCancelDelete = vm::cancelDeleteCondition,
                            onSave = vm::saveCondition,
                            onClearError = vm::clearError,
                        )
                    }
                    "Locations" -> {
                        val vm: org.edranor.omnix.feature.inventory.presentation.LocationManagementViewModel = koinViewModel()
                        val locations by vm.locations.collectAsState()
                        org.edranor.omnix.feature.inventory.ui.LocationEditor(
                            locations = locations,
                            onAdd = vm::addLocation,
                            onEdit = vm::updateLocation,
                            onDelete = vm::deleteLocation,
                        )
                    }
                    else -> Text("Editor for $selectedTable coming soon...", style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
    }
}

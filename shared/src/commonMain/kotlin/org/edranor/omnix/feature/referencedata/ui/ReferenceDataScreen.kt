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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.Numbers
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import omnix.shared.generated.resources.*
import org.edranor.omnix.feature.catalog.presentation.PublishersViewModel
import org.edranor.omnix.feature.catalog.ui.CatalogEditor
import org.edranor.omnix.feature.referencedata.presentation.CategoriesViewModel
import org.edranor.omnix.feature.referencedata.presentation.CertificationServicesViewModel
import org.edranor.omnix.feature.referencedata.presentation.ConditionsViewModel
import org.edranor.omnix.feature.referencedata.presentation.CountriesViewModel
import org.edranor.omnix.feature.referencedata.presentation.CountryGroupsViewModel
import org.edranor.omnix.feature.referencedata.presentation.CurrenciesViewModel
import org.edranor.omnix.feature.referencedata.presentation.DataSourcesViewModel
import org.edranor.omnix.feature.referencedata.presentation.DenominationsViewModel
import org.edranor.omnix.theme.Dimens
import org.edranor.omnix.ui.components.TooltipIconButton
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/**
 * Supported reference data tables in the reference data management screen.
 *
 * @property title The display title for the table in navigation and tabs.
 * @property icon The icon representing the table in navigation drawer items.
 */
enum class ReferenceDataTable(val title: String, val icon: ImageVector) {
    CATEGORIES("Categories", Icons.Outlined.Category),
    CERTIFICATION_SERVICES("Certification Services", Icons.Outlined.Verified),
    CONDITIONS("Conditions", Icons.Outlined.StarBorder),
    COUNTRIES("Countries", Icons.Outlined.Public),
    COUNTRY_GROUPS("Country Groups", Icons.Outlined.Language),
    CURRENCIES("Currencies", Icons.Outlined.Payments),
    DATA_SOURCES("Data Sources", Icons.Outlined.Storage),
    DENOMINATIONS("Denominations", Icons.Outlined.Numbers),
    PUBLISHERS("Publishers", Icons.Outlined.AutoStories),
    VALUATION_DEFAULTS("Valuation Defaults", Icons.Outlined.Tune),
    ;

    companion object {
        val sortedTables: List<ReferenceDataTable> by lazy {
            entries.sortedBy { it.title }
        }
    }
}

/**
 * Screen for managing system reference data tables (publishers, categories, countries, etc.).
 *
 * @param onBack Callback invoked when the user navigates back.
 * @param onOpenDrawer Optional callback to open navigation drawer.
 * @param backLabel Label text for the back navigation button.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName")
fun ReferenceDataScreen(
    onBack: () -> Unit,
    onOpenDrawer: (() -> Unit)? = null,
    backLabel: String = "Back",
) {
    val tables = ReferenceDataTable.sortedTables
    var selectedTable by remember { mutableStateOf(tables.first()) }
    var tableResetKey by remember { mutableStateOf(0) }
    var pendingEditCategory by remember {
        mutableStateOf<org.edranor.omnix.feature.referencedata.domain.CategoryModel?>(null)
    }

    val colorScheme = MaterialTheme.colorScheme
    val gradientColors =
        remember(colorScheme.primaryContainer, colorScheme.surfaceVariant) {
            listOf(colorScheme.primaryContainer, colorScheme.surfaceVariant)
        }

    Scaffold(
        contentWindowInsets = org.edranor.omnix.theme.scaffoldFlushBottomInsets,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(Res.string.reference_data)) },
                navigationIcon = {
                    if (onOpenDrawer != null) {
                        TooltipIconButton(
                            text = "Main Menu",
                            onClick = onOpenDrawer,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Menu,
                                contentDescription = "Main Menu",
                            )
                        }
                    } else {
                        TooltipIconButton(
                            text = backLabel,
                            onClick = onBack,
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = backLabel,
                            )
                        }
                    }
                },
                modifier =
                    Modifier.background(
                        androidx.compose.ui.graphics.Brush.horizontalGradient(
                            colors = gradientColors,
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
            Surface(
                modifier =
                    Modifier
                        .width(220.dp)
                        .fillMaxHeight(),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
            ) {
                Column(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .padding(horizontal = 12.dp, vertical = 12.dp)
                            .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    NavigationDrawerItem(
                        icon = {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                            )
                        },
                        label = {
                            Text(
                                text = backLabel,
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        selected = false,
                        onClick = onBack,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.height(44.dp),
                        colors =
                            NavigationDrawerItemDefaults.colors(
                                unselectedContainerColor = Color.Transparent,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            ),
                    )

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 4.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                    )

                    tables.forEach { table ->
                        val selected = selectedTable == table
                        NavigationDrawerItem(
                            icon = {
                                Icon(
                                    imageVector = table.icon,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp),
                                )
                            },
                            label = {
                                Text(
                                    text = table.title,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                )
                            },
                            selected = selected,
                            onClick = {
                                if (selectedTable == table) {
                                    tableResetKey++
                                } else {
                                    selectedTable = table
                                }
                            },
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.height(44.dp),
                            colors =
                                NavigationDrawerItemDefaults.colors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                                    unselectedContainerColor = Color.Transparent,
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    selectedTextColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                        )
                    }
                }
            }

            VerticalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                thickness = 1.dp,
            )

            // Detail Pane (Right)
            Box(modifier = Modifier.weight(1f).fillMaxHeight().padding(Dimens.paddingMedium)) {
                when (selectedTable) {
                    ReferenceDataTable.PUBLISHERS -> {
                        val vm: PublishersViewModel = koinViewModel()
                        val state by vm.state.collectAsState()
                        val catalogs by vm.catalogs.collectAsState(initial = emptyList())

                        DisposableEffect(tableResetKey) {
                            onDispose {
                                vm.processIntent(PublishersViewModel.Intent.SetAddingPublisher(false))
                                vm.processIntent(PublishersViewModel.Intent.SetEditingPublisher(null))
                            }
                        }

                        CatalogEditor(
                            catalogs = catalogs,
                            editingCatalog = state.editingCatalog,
                            deletingCatalog = state.deletingCatalog,
                            isAdding = state.isAddingCatalog,
                            appError = state.appError,
                            onSetAdding = { vm.processIntent(PublishersViewModel.Intent.SetAddingPublisher(it)) },
                            onSetEditing = { vm.processIntent(PublishersViewModel.Intent.SetEditingPublisher(it)) },
                            onAttemptDelete = { vm.processIntent(PublishersViewModel.Intent.AttemptDeletePublisher(it)) },
                            onConfirmDelete = { vm.processIntent(PublishersViewModel.Intent.ConfirmDeletePublisher) },
                            onCancelDelete = { vm.processIntent(PublishersViewModel.Intent.CancelDeletePublisher) },
                            onSave = { code, name, isPricing, defaultEditionYear ->
                                vm.processIntent(
                                    PublishersViewModel.Intent.SavePublisher(code, name, isPricing, defaultEditionYear),
                                )
                            },
                            onClearError = { vm.processIntent(PublishersViewModel.Intent.ClearError) },
                        )
                    }
                    ReferenceDataTable.DATA_SOURCES -> {
                        val vm: DataSourcesViewModel = koinViewModel()
                        val state by vm.state.collectAsState()
                        val dataSources = state.dataSources

                        DisposableEffect(tableResetKey) {
                            onDispose {
                                vm.processIntent(DataSourcesViewModel.Intent.SetAddingDataSource(false))
                                vm.processIntent(DataSourcesViewModel.Intent.SetEditingDataSource(null))
                            }
                        }

                        DataSourceEditor(
                            dataSources = dataSources,
                            editingDataSource = state.editingDataSource,
                            deletingDataSource = state.deletingDataSource,
                            isAdding = state.isAddingDataSource,
                            appError = state.appError,
                            onSetAdding = { vm.processIntent(DataSourcesViewModel.Intent.SetAddingDataSource(it)) },
                            onSetEditing = { vm.processIntent(DataSourcesViewModel.Intent.SetEditingDataSource(it)) },
                            onAttemptDelete = { vm.processIntent(DataSourcesViewModel.Intent.AttemptDeleteDataSource(it)) },
                            onConfirmDelete = { vm.processIntent(DataSourcesViewModel.Intent.ConfirmDeleteDataSource) },
                            onCancelDelete = { vm.processIntent(DataSourcesViewModel.Intent.CancelDeleteDataSource) },
                            onSave = { id, name, code -> vm.processIntent(DataSourcesViewModel.Intent.SaveDataSource(id, name, code)) },
                            onClearError = { vm.processIntent(DataSourcesViewModel.Intent.ClearError) },
                        )
                    }
                    ReferenceDataTable.COUNTRIES -> {
                        val vm: CountriesViewModel = koinViewModel()
                        val state by vm.state.collectAsState()
                        val countries by vm.countries.collectAsState(initial = emptyList())
                        val catalogs by vm.catalogs.collectAsState(initial = emptyList())
                        val categories by vm.categories.collectAsState(initial = emptyList())
                        val isStorefrontEnabled by vm.isStorefrontEnabled.collectAsState()
                        val availableChannels by vm.availableChannels.collectAsState()
                        val countryDefaultCatalogs = state.editingCountry?.let { vm.getCountryDefaultPublishers(it.id) } ?: emptyMap()
                        val countryDefaultCatalogYears =
                            state.editingCountry?.let { vm.getCountryDefaultPublisherYears(it.id) } ?: emptyMap()

                        DisposableEffect(tableResetKey) {
                            onDispose {
                                vm.processIntent(CountriesViewModel.Intent.SetAddingCountry(false))
                                vm.processIntent(CountriesViewModel.Intent.SetEditingCountry(null))
                            }
                        }

                        CountryEditor(
                            countries = countries,
                            catalogs = catalogs,
                            categories = categories,
                            editingCountry = state.editingCountry,
                            deletingCountry = state.deletingCountry,
                            isAdding = state.isAddingCountry,
                            isStorefrontEnabled = isStorefrontEnabled,
                            availableChannels = availableChannels,
                            appError = state.appError,
                            countryDefaultCatalogs = countryDefaultCatalogs,
                            countryDefaultCatalogYears = countryDefaultCatalogYears,
                            onSetAdding = { vm.processIntent(CountriesViewModel.Intent.SetAddingCountry(it)) },
                            onSetEditing = { vm.processIntent(CountriesViewModel.Intent.SetEditingCountry(it)) },
                            onAttemptDelete = { vm.processIntent(CountriesViewModel.Intent.AttemptDeleteCountry(it)) },
                            onConfirmDelete = { vm.processIntent(CountriesViewModel.Intent.ConfirmDeleteCountry) },
                            onCancelDelete = { vm.processIntent(CountriesViewModel.Intent.CancelDeleteCountry) },
                            onSave = {
                                    name,
                                    code,
                                    displayName,
                                    catalogs,
                                    defaultChannel,
                                    defaultCatalogYears,
                                ->
                                vm.processIntent(
                                    CountriesViewModel.Intent.SaveCountry(
                                        name = name,
                                        code = code,
                                        displayName = displayName,
                                        defaultCatalogs = catalogs,
                                        defaultChannel = defaultChannel,
                                        defaultCatalogYears = defaultCatalogYears,
                                    ),
                                )
                            },
                            onClearError = { vm.processIntent(CountriesViewModel.Intent.ClearError) },
                        )
                    }
                    ReferenceDataTable.CATEGORIES -> {
                        val vm: CategoriesViewModel = koinViewModel()
                        val valuationVm: org.edranor.omnix.feature.valuation.presentation.ValuationWorkbenchViewModel =
                            koinViewModel()
                        val state by vm.state.collectAsState()
                        val categories by vm.categories.collectAsState(initial = emptyList())
                        val catalogs by vm.catalogs.collectAsState(initial = emptyList())

                        LaunchedEffect(pendingEditCategory) {
                            val target = pendingEditCategory
                            if (target != null) {
                                vm.processIntent(CategoriesViewModel.Intent.SetEditingCategory(target))
                                pendingEditCategory = null
                            }
                        }

                        DisposableEffect(tableResetKey) {
                            onDispose {
                                vm.processIntent(CategoriesViewModel.Intent.SetAddingCategory(false))
                                vm.processIntent(CategoriesViewModel.Intent.SetEditingCategory(null))
                            }
                        }

                        CategoryEditor(
                            categories = categories,
                            catalogs = catalogs,
                            editingCategory = state.editingCategory,
                            deletingCategory = state.deletingCategory,
                            isAdding = state.isAddingCategory,
                            appError = state.appError,
                            onSetAdding = { vm.processIntent(CategoriesViewModel.Intent.SetAddingCategory(it)) },
                            onSetEditing = { vm.processIntent(CategoriesViewModel.Intent.SetEditingCategory(it)) },
                            onAttemptDelete = { vm.processIntent(CategoriesViewModel.Intent.AttemptDeleteCategory(it)) },
                            onConfirmDelete = { vm.processIntent(CategoriesViewModel.Intent.ConfirmDeleteCategory) },
                            onCancelDelete = { vm.processIntent(CategoriesViewModel.Intent.CancelDeleteCategory) },
                            onSave = {
                                    code,
                                    name,
                                    schemaDefinition,
                                    defaultCatalogId,
                                    reapplySchema,
                                    inventorySchemaDefinition,
                                    displayName,
                                    closeOnSave,
                                    defaultEditionYear,
                                ->
                                vm.processIntent(
                                    CategoriesViewModel.Intent.SaveCategory(
                                        code = code,
                                        name = name,
                                        schemaDefinition = schemaDefinition,
                                        defaultCatalogId = defaultCatalogId,
                                        reapplySchema = reapplySchema,
                                        inventorySchemaDefinition = inventorySchemaDefinition,
                                        displayName = displayName,
                                        closeOnSave = closeOnSave,
                                        defaultEditionYear = defaultEditionYear,
                                    ),
                                )
                            },
                            onInferSchema = vm::inferSchemaForCategory,
                            onClearError = { vm.processIntent(CategoriesViewModel.Intent.ClearError) },
                            onFetchOrphanKeys = vm::getOrphanKeys,
                            onValidateSchema = vm::validateSchema,
                            valuationViewModel = valuationVm,
                        )
                    }
                    ReferenceDataTable.DENOMINATIONS -> {
                        val vm: DenominationsViewModel = koinViewModel()
                        val denominations by vm.denominations.collectAsState(initial = emptyList())
                        val countries by vm.countries.collectAsState(initial = emptyList())
                        val categories by vm.categories.collectAsState(initial = emptyList())
                        val state by vm.state.collectAsState()

                        DisposableEffect(tableResetKey) {
                            onDispose {
                                vm.processIntent(DenominationsViewModel.Intent.SetAddingDenomination(false))
                                vm.processIntent(DenominationsViewModel.Intent.SetEditingDenomination(null))
                                vm.processIntent(DenominationsViewModel.Intent.SetEditingSymbolDenomination(null))
                            }
                        }

                        DenominationEditor(
                            denominations = denominations,
                            countries = countries,
                            categories = categories,
                            editingSymbolDenomination = state.editingSymbolDenomination,
                            editingDenomination = state.editingDenomination,
                            isAdding = state.isAddingDenomination,
                            deletingDenomination = state.deletingDenomination,
                            appError = state.appError,
                            onSetAdding = { vm.processIntent(DenominationsViewModel.Intent.SetAddingDenomination(it)) },
                            onSetDeleting = { vm.processIntent(DenominationsViewModel.Intent.SetDeletingDenomination(it)) },
                            onSaveNewDenomination = { name, countryId, symbol, displayName, prefix, mult ->
                                vm.processIntent(
                                    DenominationsViewModel.Intent.CreateDenomination(
                                        countryId = countryId,
                                        name = name,
                                        symbol = symbol,
                                        displayName = displayName,
                                        isSymbolPrefix = prefix,
                                        baseMultiplier = mult,
                                    ),
                                )
                            },
                            onConfirmDelete = { vm.processIntent(DenominationsViewModel.Intent.DeleteDenomination(it)) },
                            onSetEditingSymbol = { vm.processIntent(DenominationsViewModel.Intent.SetEditingSymbolDenomination(it)) },
                            onSetEditingDenomination = { vm.processIntent(DenominationsViewModel.Intent.SetEditingDenomination(it)) },
                            onUpdateDetails = {
                                    id,
                                    symbol,
                                    name,
                                    prefix,
                                    mult,
                                    countryId,
                                ->
                                vm.processIntent(
                                    DenominationsViewModel.Intent.UpdateDetails(
                                        denominationId = id,
                                        symbol = symbol,
                                        displayName = name,
                                        isSymbolPrefix = prefix,
                                        baseMultiplier = mult,
                                        countryId = countryId,
                                    ),
                                )
                            },
                            onCreateMappingRule = { sourceId, targetId, categoryId, multiplier, asFraction ->
                                val source = denominations.find { it.id == sourceId }
                                if (source != null) {
                                    vm.processIntent(
                                        DenominationsViewModel.Intent.ApplyRule(source, targetId, categoryId, multiplier, asFraction),
                                    )
                                }
                            },
                            onClearError = { vm.processIntent(DenominationsViewModel.Intent.ClearError) },
                        )
                    }
                    ReferenceDataTable.CONDITIONS -> {
                        val vm: ConditionsViewModel = koinViewModel()
                        val state by vm.state.collectAsState()
                        val conditions by vm.conditions.collectAsState(initial = emptyList())
                        val categories by vm.categories.collectAsState(initial = emptyList())

                        DisposableEffect(tableResetKey) {
                            onDispose {
                                vm.processIntent(ConditionsViewModel.Intent.SetAddingCondition(false))
                                vm.processIntent(ConditionsViewModel.Intent.SetEditingCondition(null))
                            }
                        }

                        ConditionEditor(
                            conditions = conditions,
                            categories = categories,
                            editingCondition = state.editingCondition,
                            deletingCondition = state.deletingCondition,
                            isAdding = state.isAddingCondition,
                            appError = state.appError,
                            onSetAdding = { vm.processIntent(ConditionsViewModel.Intent.SetAddingCondition(it)) },
                            onSetEditing = { vm.processIntent(ConditionsViewModel.Intent.SetEditingCondition(it)) },
                            onAttemptDelete = { vm.processIntent(ConditionsViewModel.Intent.AttemptDeleteCondition(it)) },
                            onConfirmDelete = { vm.processIntent(ConditionsViewModel.Intent.ConfirmDeleteCondition) },
                            onCancelDelete = { vm.processIntent(ConditionsViewModel.Intent.CancelDeleteCondition) },
                            onSave = { code, desc, catId, mult, marketState ->
                                vm.processIntent(ConditionsViewModel.Intent.SaveCondition(code, desc, catId, mult, marketState))
                            },
                            onClearError = { vm.processIntent(ConditionsViewModel.Intent.ClearError) },
                        )
                    }
                    ReferenceDataTable.CERTIFICATION_SERVICES -> {
                        val vm: CertificationServicesViewModel = koinViewModel()
                        val state by vm.state.collectAsState()
                        val services by vm.services.collectAsState(initial = emptyList())
                        val categories by vm.categories.collectAsState()

                        DisposableEffect(tableResetKey) {
                            onDispose {
                                vm.processIntent(CertificationServicesViewModel.Intent.SetAddingService(false))
                                vm.processIntent(CertificationServicesViewModel.Intent.SetEditingService(null))
                            }
                        }

                        CertificationServiceEditor(
                            services = services,
                            categories = categories,
                            editingService = state.editingService,
                            deletingService = state.deletingService,
                            isAdding = state.isAddingService,
                            appError = state.appError,
                            onSetAdding = { vm.processIntent(CertificationServicesViewModel.Intent.SetAddingService(it)) },
                            onSetEditing = { vm.processIntent(CertificationServicesViewModel.Intent.SetEditingService(it)) },
                            onAttemptDelete = { vm.processIntent(CertificationServicesViewModel.Intent.AttemptDeleteService(it)) },
                            onConfirmDelete = { vm.processIntent(CertificationServicesViewModel.Intent.ConfirmDeleteService) },
                            onCancelDelete = { vm.processIntent(CertificationServicesViewModel.Intent.CancelDeleteService) },
                            onSave = { code, name, categoryId, websiteUrl, verificationUrlPattern ->
                                vm.processIntent(
                                    CertificationServicesViewModel.Intent.SaveService(
                                        code,
                                        name,
                                        categoryId,
                                        websiteUrl,
                                        verificationUrlPattern,
                                    ),
                                )
                            },
                            onClearError = { vm.processIntent(CertificationServicesViewModel.Intent.ClearError) },
                        )
                    }
                    ReferenceDataTable.CURRENCIES -> {
                        val vm: CurrenciesViewModel = koinViewModel()
                        val state by vm.state.collectAsState()
                        val currencies by vm.currencies.collectAsState(initial = emptyList())

                        DisposableEffect(tableResetKey) {
                            onDispose {
                                vm.processIntent(CurrenciesViewModel.Intent.SetAddingCurrency(false))
                                vm.processIntent(CurrenciesViewModel.Intent.SetEditingCurrency(null))
                            }
                        }

                        CurrencyEditor(
                            currencies = currencies,
                            editingCurrency = state.editingCurrency,
                            deletingCurrency = state.deletingCurrency,
                            isAdding = state.isAddingCurrency,
                            appError = state.appError,
                            isUpdatingRates = state.isUpdatingRates,
                            ratesUpdateMessage = state.ratesUpdateMessage,
                            onSetAdding = { vm.processIntent(CurrenciesViewModel.Intent.SetAddingCurrency(it)) },
                            onSetEditing = { vm.processIntent(CurrenciesViewModel.Intent.SetEditingCurrency(it)) },
                            onAttemptDelete = { vm.processIntent(CurrenciesViewModel.Intent.AttemptDeleteCurrency(it)) },
                            onConfirmDelete = { vm.processIntent(CurrenciesViewModel.Intent.ConfirmDeleteCurrency) },
                            onCancelDelete = { vm.processIntent(CurrenciesViewModel.Intent.CancelDeleteCurrency) },
                            onSave = { code, name, symbol, rateToBase, isBase ->
                                vm.processIntent(CurrenciesViewModel.Intent.SaveCurrency(code, name, symbol, rateToBase, isBase))
                            },
                            onClearError = { vm.processIntent(CurrenciesViewModel.Intent.ClearError) },
                            onUpdateRatesOnline = { vm.processIntent(CurrenciesViewModel.Intent.UpdateRatesOnline) },
                            onClearRatesUpdateMessage = { vm.processIntent(CurrenciesViewModel.Intent.ClearRatesUpdateMessage) },
                        )
                    }
                    ReferenceDataTable.COUNTRY_GROUPS -> {
                        val vm: CountryGroupsViewModel = koinViewModel()
                        val state by vm.state.collectAsState()
                        val groups by vm.groups.collectAsState(initial = emptyList())
                        val countries by vm.countries.collectAsState(initial = emptyList())

                        DisposableEffect(tableResetKey) {
                            onDispose {
                                vm.processIntent(CountryGroupsViewModel.Intent.SetAddingGroup(false))
                                vm.processIntent(CountryGroupsViewModel.Intent.SetEditingGroup(null))
                            }
                        }

                        CountryGroupsEditor(
                            groups = groups,
                            countries = countries,
                            editingGroup = state.editingGroup,
                            deletingGroup = state.deletingGroup,
                            deletingGroupSectionCount = state.deletingGroupSectionCount,
                            isAdding = state.isAddingGroup,
                            appError = state.appError,
                            onSetAdding = { vm.processIntent(CountryGroupsViewModel.Intent.SetAddingGroup(it)) },
                            onSetEditing = { vm.processIntent(CountryGroupsViewModel.Intent.SetEditingGroup(it)) },
                            onAttemptDelete = { vm.processIntent(CountryGroupsViewModel.Intent.AttemptDeleteGroup(it)) },
                            onConfirmDelete = { deleteScopedSections ->
                                vm.processIntent(CountryGroupsViewModel.Intent.ConfirmDeleteGroup(deleteScopedSections))
                            },
                            onCancelDelete = { vm.processIntent(CountryGroupsViewModel.Intent.CancelDeleteGroup) },
                            onSave = { vm.processIntent(CountryGroupsViewModel.Intent.SaveGroup(it)) },
                            onClearError = { vm.processIntent(CountryGroupsViewModel.Intent.ClearError) },
                        )
                    }
                    ReferenceDataTable.VALUATION_DEFAULTS -> {
                        val vm: org.edranor.omnix.feature.valuation.presentation.ValuationWorkbenchViewModel = koinViewModel()
                        ValuationDefaultsEditor(
                            viewModel = vm,
                            onEditCategory = { cat ->
                                pendingEditCategory = cat
                                selectedTable = ReferenceDataTable.CATEGORIES
                            },
                        )
                    }
                }
            }
        }
    }
}

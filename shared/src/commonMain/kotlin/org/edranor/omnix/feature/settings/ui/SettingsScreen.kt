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

package org.edranor.omnix.feature.settings.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.PriceCheck
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.edranor.omnix.core.utils.supportsLocalApiServer
import org.edranor.omnix.core.utils.supportsLocalPlugins
import org.edranor.omnix.feature.catalog.presentation.TransformationRulesViewModel
import org.edranor.omnix.feature.catalog.ui.TransformationRulesContent
import org.edranor.omnix.feature.settings.presentation.SettingsViewModel
import org.edranor.omnix.feature.settings.ui.tabs.SettingsApisTab
import org.edranor.omnix.feature.settings.ui.tabs.SettingsFinancialTab
import org.edranor.omnix.feature.settings.ui.tabs.SettingsGeneralTab
import org.edranor.omnix.feature.settings.ui.tabs.SettingsLocationsTab
import org.edranor.omnix.feature.settings.ui.tabs.SettingsReportTriggersTab
import org.edranor.omnix.feature.settings.ui.tabs.SettingsReportsTab
import org.edranor.omnix.feature.settings.ui.tabs.SettingsValuationTab
import org.edranor.omnix.feature.valuation.presentation.ValuationWorkbenchViewModel
import org.edranor.omnix.theme.Dimens
import org.edranor.omnix.ui.components.TooltipIconButton
import org.koin.compose.viewmodel.koinViewModel

/**
 * Application settings and preferences screen with category tabs for general options,
 * financials, valuation, database and tool locations, custom scripts/tools, APIs, and report triggers.
 *
 * @param onBack Callback invoked to navigate back to the previous screen.
 * @param onOpenDrawer Optional callback to open the navigation drawer.
 * @param backLabel Label text for the back navigation button.
 * @param onManageRules Callback invoked to navigate to transformation rules management.
 * @param onSelectDirectory Optional callback to open a native directory picker.
 * @param onSelectFile Optional callback to open a native file picker.
 * @param viewModel Injected [SettingsViewModel].
 * @param transformationRulesViewModel Optional [TransformationRulesViewModel] override for testing.
 * @param valuationViewModel Optional [ValuationWorkbenchViewModel] override for testing.
 * @param supportsApis Whether host platform supports local daemon API server.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName")
fun SettingsScreen(
    onBack: () -> Unit,
    onOpenDrawer: (() -> Unit)? = null,
    backLabel: String = "Back",
    onManageRules: () -> Unit = {},
    onSelectDirectory: ((title: String, current: String, onSelected: (String) -> Unit) -> Unit)? = null,
    onSelectFile: ((title: String, current: String, onSelected: (String) -> Unit) -> Unit)? = null,
    viewModel: SettingsViewModel = koinViewModel(),
    transformationRulesViewModel: TransformationRulesViewModel? = null,
    valuationViewModel: ValuationWorkbenchViewModel? = null,
    supportsApis: Boolean = supportsLocalApiServer,
) {
    val state by viewModel.state.collectAsState()
    val isMigrating = state.isMigrating
    val migrationProgress = state.migrationProgress
    val showMigrationCompleteDialog = state.showMigrationCompleteDialog

    if (showMigrationCompleteDialog) {
        val focusRequester = remember { FocusRequester() }
        LaunchedEffect(Unit) {
            focusRequester.requestFocus()
        }
        AlertDialog(
            onDismissRequest = { viewModel.processIntent(SettingsViewModel.Intent.DismissMigrationCompleteDialog) },
            title = { Text("Success") },
            text = { Text("Formatting rules applied.") },
            confirmButton = {
                TextButton(
                    onClick = { viewModel.processIntent(SettingsViewModel.Intent.DismissMigrationCompleteDialog) },
                    modifier =
                        Modifier
                            .focusRequester(focusRequester)
                            .onKeyEvent {
                                if (it.type == KeyEventType.KeyUp && it.key == Key.Enter) {
                                    viewModel.processIntent(SettingsViewModel.Intent.DismissMigrationCompleteDialog)
                                    true
                                } else {
                                    false
                                }
                            },
                ) {
                    Text("OK")
                }
            },
        )
    }

    val supportsDirectoryPicker = onSelectDirectory != null
    val categories =
        remember(supportsDirectoryPicker, supportsApis) {
            buildSettingsCategories(
                supportsDirectoryPicker = supportsDirectoryPicker,
                supportsApis = supportsApis,
                supportsLocalPlugins = supportsLocalPlugins,
            )
        }
    var selectedCategoryId by remember { mutableStateOf(categories.firstOrNull()?.id ?: "general") }

    Scaffold(
        contentWindowInsets = org.edranor.omnix.theme.scaffoldFlushBottomInsets,
        topBar = {
            TopAppBar(
                navigationIcon = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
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
                        }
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
                title = { Text("Settings") },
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
    ) { paddingValues ->
        Row(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
        ) {
            SettingsSidebar(
                categories = categories,
                selectedCategoryId = selectedCategoryId,
                onSelectCategory = { selectedCategoryId = it },
            )

            VerticalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                thickness = 1.dp,
            )

            val currentCategory = categories.firstOrNull { it.id == selectedCategoryId } ?: categories.first()
            val detailScrollState = key(currentCategory.id) { rememberScrollState() }

            Box(
                modifier =
                    Modifier
                        .weight(1f)
                        .fillMaxHeight(),
            ) {
                Column(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .padding(Dimens.paddingMedium)
                            .verticalScroll(detailScrollState),
                    verticalArrangement = Arrangement.spacedBy(Dimens.spacingMedium),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = currentCategory.title,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = currentCategory.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    when (currentCategory.id) {
                        "general" -> {
                            SettingsGeneralTab(
                                state = state,
                                onSelectFile = onSelectFile,
                                onUpdateFontScale = {
                                    viewModel.processIntent(SettingsViewModel.Intent.UpdateFontScaleMultiplier(it))
                                },
                                onUpdateTextEditorPath = {
                                    viewModel.processIntent(SettingsViewModel.Intent.UpdateTextEditorPath(it))
                                },
                                onUpdateBackupOnExit = {
                                    viewModel.processIntent(SettingsViewModel.Intent.UpdateBackupOnExit(it))
                                },
                                onUpdateNavigationShortcutsMode = {
                                    viewModel.processIntent(SettingsViewModel.Intent.UpdateNavigationShortcutsMode(it))
                                },
                                onUpdateSyncDesktopAddress = {
                                    viewModel.processIntent(SettingsViewModel.Intent.UpdateSyncDesktopAddress(it))
                                },
                                onUpdateSyncMobileKey = {
                                    viewModel.processIntent(SettingsViewModel.Intent.UpdateSyncMobileKey(it))
                                },
                                onGenerateSyncMobileKey = {
                                    viewModel.processIntent(SettingsViewModel.Intent.GenerateSyncMobileKey)
                                },
                            )
                        }
                        "financials" -> {
                            SettingsFinancialTab(
                                state = state,
                                onUpdateDefaultCurrency = {
                                    viewModel.processIntent(SettingsViewModel.Intent.UpdateDefaultCurrency(it))
                                },
                                onUpdateExchangeRatesPrimaryUrl = {
                                    viewModel.processIntent(SettingsViewModel.Intent.UpdateExchangeRatesPrimaryUrl(it))
                                },
                                onUpdateExchangeRatesSecondaryUrl = {
                                    viewModel.processIntent(SettingsViewModel.Intent.UpdateExchangeRatesSecondaryUrl(it))
                                },
                                onUpdateExchangeRatesCustomScript = {
                                    viewModel.processIntent(SettingsViewModel.Intent.UpdateExchangeRatesCustomScript(it))
                                },
                                onResetExchangeRatesSettings = {
                                    viewModel.processIntent(SettingsViewModel.Intent.ResetExchangeRatesSettings)
                                },
                                onTestExchangeRatesScript = {
                                    viewModel.processIntent(SettingsViewModel.Intent.TestExchangeRatesScript)
                                },
                                onClearRatesScriptTestResult = {
                                    viewModel.processIntent(SettingsViewModel.Intent.ClearRatesScriptTestResult)
                                },
                            )
                        }
                        "valuation" -> {
                            SettingsValuationTab(
                                defaultCurrency = state.defaultCurrency,
                                viewModel = valuationViewModel,
                            )
                        }
                        "selling", "storefront" -> {
                            val settingsRepo = org.koin.compose.koinInject<org.edranor.omnix.domain.repository.SettingsRepository>()
                            val syncOrchestrator = org.koin.compose.koinInject<org.edranor.omnix.feature.storefront.domain.StorefrontSyncOrchestrator>()
                            val apiClient = org.koin.compose.koinInject<org.edranor.omnix.feature.storefront.data.StorefrontApiClient>()
                            org.edranor.omnix.feature.settings.ui.tabs.SettingsSellingTab(
                                settingsRepository = settingsRepo,
                                syncOrchestrator = syncOrchestrator,
                                apiClient = apiClient,
                            )
                        }
                        "reports" -> {
                            SettingsReportsTab(
                                state = state,
                                onUpdateLargeReportWarningEnabled = {
                                    viewModel.processIntent(SettingsViewModel.Intent.UpdateLargeReportWarningEnabled(it))
                                },
                                onUpdateLargeReportThreshold = {
                                    viewModel.processIntent(SettingsViewModel.Intent.UpdateLargeReportThreshold(it))
                                },
                                onUpdateDefaultReportTheme = {
                                    viewModel.processIntent(SettingsViewModel.Intent.UpdateDefaultReportTheme(it))
                                },
                                onUpdateOverrideReportTemplateTheme = {
                                    viewModel.processIntent(SettingsViewModel.Intent.UpdateOverrideReportTemplateTheme(it))
                                },
                                onOpenThemesFolder = {
                                    viewModel.processIntent(SettingsViewModel.Intent.OpenThemesFolder)
                                },
                                onCreateSampleTheme = {
                                    viewModel.processIntent(SettingsViewModel.Intent.CreateSampleTheme)
                                },
                                onAddFont = {
                                    viewModel.processIntent(SettingsViewModel.Intent.AddAlbumEasyCustomFont(it))
                                },
                                onUpdateFont = { oldAlias, font ->
                                    viewModel.processIntent(SettingsViewModel.Intent.UpdateAlbumEasyCustomFont(oldAlias, font))
                                },
                                onDeleteFont = {
                                    viewModel.processIntent(SettingsViewModel.Intent.DeleteAlbumEasyCustomFont(it))
                                },
                            )
                        }
                        "transformation_rules" -> {
                            if (transformationRulesViewModel != null) {
                                TransformationRulesContent(
                                    viewModel = transformationRulesViewModel,
                                    showHeaderActions = true,
                                    useLazyColumn = false,
                                )
                            } else {
                                TransformationRulesContent(
                                    showHeaderActions = true,
                                    useLazyColumn = false,
                                )
                            }
                        }
                        "locations" -> {
                            if (onSelectDirectory != null) {
                                SettingsLocationsTab(
                                    state = state,
                                    onSelectDirectory = onSelectDirectory,
                                    onUpdateDefaultDatabaseLocation = {
                                        viewModel.processIntent(SettingsViewModel.Intent.UpdateDefaultDatabaseLocation(it))
                                    },
                                    onUpdateDefaultBackupLocation = {
                                        viewModel.processIntent(SettingsViewModel.Intent.UpdateDefaultBackupLocation(it))
                                    },
                                    onUpdateDefaultImportLocation = {
                                        viewModel.processIntent(SettingsViewModel.Intent.UpdateDefaultImportLocation(it))
                                    },
                                    onUpdateCatalogScansLocation = {
                                        viewModel.processIntent(SettingsViewModel.Intent.UpdateCatalogScansLocation(it))
                                    },
                                    onUpdateCompsDownloadsLocation = {
                                        viewModel.processIntent(SettingsViewModel.Intent.UpdateCompsDownloadsLocation(it))
                                    },
                                    onUpdateDefaultExportLocation = {
                                        viewModel.processIntent(SettingsViewModel.Intent.UpdateDefaultExportLocation(it))
                                    },
                                    onUpdateEditorDocumentsLocation = {
                                        viewModel.processIntent(SettingsViewModel.Intent.UpdateEditorDocumentsLocation(it))
                                    },
                                    onUpdateAlbumEasyOutputLocation = {
                                        viewModel.processIntent(SettingsViewModel.Intent.UpdateAlbumEasyOutputLocation(it))
                                    },
                                    onUpdateDefaultLayoutsLocation = {
                                        viewModel.processIntent(SettingsViewModel.Intent.UpdateDefaultLayoutsLocation(it))
                                    },
                                    onUpdateTemplatesLocation = {
                                        viewModel.processIntent(SettingsViewModel.Intent.UpdateTemplatesLocation(it))
                                    },
                                    onUpdateReferenceDataLocation = {
                                        viewModel.processIntent(SettingsViewModel.Intent.UpdateReferenceDataLocation(it))
                                    },
                                    onUpdatePluginsLocation = {
                                        viewModel.processIntent(SettingsViewModel.Intent.UpdatePluginsLocation(it))
                                    },
                                )
                            }
                        }
                        "tools" -> {
                            CustomToolsSettingsPanel(
                                onSelectFile = onSelectFile,
                                onSelectDirectory = onSelectDirectory,
                                defaultDir = state.defaultImportLocation,
                                compsDownloadsDir = state.compsDownloadsLocation,
                            )
                        }
                        "triggers" -> {
                            SettingsReportTriggersTab()
                        }
                        "apis" -> {
                            SettingsApisTab(
                                state = state,
                                onUpdateApiServerEnabled = {
                                    viewModel.processIntent(SettingsViewModel.Intent.UpdateApiServerEnabled(it))
                                },
                                onUpdateApiServerPort = {
                                    viewModel.processIntent(SettingsViewModel.Intent.UpdateApiServerPort(it))
                                },
                                onRestartApiServer = {
                                    viewModel.processIntent(SettingsViewModel.Intent.RestartApiServer)
                                },
                                onUpdateGeminiApiKey = {
                                    viewModel.processIntent(SettingsViewModel.Intent.UpdateGeminiApiKey(it))
                                },
                                onUpdateOpenCodeApiKey = {
                                    viewModel.processIntent(SettingsViewModel.Intent.UpdateOpenCodeApiKey(it))
                                },
                                onUpdateDefaultVisionProvider = {
                                    viewModel.processIntent(SettingsViewModel.Intent.UpdateDefaultVisionProvider(it))
                                },
                                onUpdateNumistaApiKey = {
                                    viewModel.processIntent(SettingsViewModel.Intent.UpdateNumistaApiKey(it))
                                },
                                onUpdateAiVisionSettings = { geminiModel, ollamaModel, ollamaUrl, opencodeModel, opencodeUrl ->
                                    viewModel.processIntent(
                                        SettingsViewModel.Intent.UpdateAiVisionSettings(
                                            geminiModel = geminiModel,
                                            ollamaModel = ollamaModel,
                                            ollamaUrl = ollamaUrl,
                                            opencodeModel = opencodeModel,
                                            opencodeUrl = opencodeUrl,
                                        ),
                                    )
                                },
                            )
                        }
                        "importers" -> {
                            CustomScriptsSettingsPanel(onSelectFile = onSelectFile)
                        }
                    }
                }
            }
        }
    }
}

internal enum class SettingsCategorySection(
    val label: String,
) {
    CORE("Core"),
    ADVANCED("Advanced"),
}

internal data class SettingsCategory(
    val id: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val section: SettingsCategorySection,
)

internal fun buildSettingsCategories(
    supportsDirectoryPicker: Boolean,
    supportsApis: Boolean,
    supportsLocalPlugins: Boolean,
): List<SettingsCategory> =
    buildCoreSettingsCategories() +
        buildAdvancedSettingsCategories(
            supportsDirectoryPicker = supportsDirectoryPicker,
            supportsApis = supportsApis,
            supportsLocalPlugins = supportsLocalPlugins,
        )

private fun buildCoreSettingsCategories(): List<SettingsCategory> =
    listOf(
        SettingsCategory(
            id = "general",
            title = "General",
            subtitle = "Application preferences, display scaling, backup behavior, and shortcuts",
            icon = Icons.Outlined.Settings,
            section = SettingsCategorySection.CORE,
        ),
        SettingsCategory(
            id = "financials",
            title = "Financials",
            subtitle = "Default currency, online exchange rate sources, and multi-currency preferences",
            icon = Icons.Outlined.Payments,
            section = SettingsCategorySection.CORE,
        ),
        SettingsCategory(
            id = "valuation",
            title = "Valuation",
            subtitle = "App-wide valuation defaults, precious metal spot rates, and marketplace research links",
            icon = Icons.Outlined.PriceCheck,
            section = SettingsCategorySection.CORE,
        ),
        SettingsCategory(
            id = "reports",
            title = "Reports",
            subtitle = "Themes, styling, safety confirmation thresholds, and custom page fonts",
            icon = Icons.Outlined.Description,
            section = SettingsCategorySection.CORE,
        ),
        SettingsCategory(
            id = "selling",
            title = "Selling",
            subtitle = "BackOffice connection, marketplace bridge, and selling integration",
            icon = Icons.Outlined.Storefront,
            section = SettingsCategorySection.CORE,
        ),
    )

private fun buildAdvancedSettingsCategories(
    supportsDirectoryPicker: Boolean,
    supportsApis: Boolean,
    supportsLocalPlugins: Boolean,
): List<SettingsCategory> =
    buildList {
        if (supportsDirectoryPicker) {
            add(
                SettingsCategory(
                    id = "locations",
                    title = "Locations",
                    subtitle = "File system directories for databases, backups, templates, and plugins",
                    icon = Icons.Outlined.Folder,
                    section = SettingsCategorySection.ADVANCED,
                ),
            )
        }
        add(
            SettingsCategory(
                id = "tools",
                title = if (supportsLocalPlugins) "Tools & Plugins" else "Tools",
                subtitle =
                    if (supportsLocalPlugins) {
                        "External launchers, context tools, and bundled plugin library"
                    } else {
                        "Web tools, search links, and item context actions"
                    },
                icon = Icons.Outlined.Build,
                section = SettingsCategorySection.ADVANCED,
            ),
        )
        add(
            SettingsCategory(
                id = "triggers",
                title = "Report Triggers",
                subtitle = "Configure automated report execution on domain lifecycle events",
                icon = Icons.Outlined.PlayCircle,
                section = SettingsCategorySection.ADVANCED,
            ),
        )
        if (supportsApis) {
            add(
                SettingsCategory(
                    id = "apis",
                    title = "APIs",
                    subtitle = "Local API server, Clipper receiver, and external service credentials",
                    icon = Icons.Outlined.Hub,
                    section = SettingsCategorySection.ADVANCED,
                ),
            )
        }
        add(
            SettingsCategory(
                id = "importers",
                title = "Importers",
                subtitle = "Custom JavaScript importer scripts for processing external data files",
                icon = Icons.Outlined.FileDownload,
                section = SettingsCategorySection.ADVANCED,
            ),
        )
        add(
            SettingsCategory(
                id = "transformation_rules",
                title = "Transformation Rules",
                subtitle = "Rules for calculating, formatting, or renaming data fields during import",
                icon = Icons.Outlined.AutoAwesome,
                section = SettingsCategorySection.ADVANCED,
            ),
        )
    }

@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName")
internal fun SettingsSidebar(
    categories: List<SettingsCategory>,
    selectedCategoryId: String,
    onSelectCategory: (String) -> Unit,
) {
    val coreCategories = categories.filter { it.section == SettingsCategorySection.CORE }
    val advancedCategories = categories.filter { it.section == SettingsCategorySection.ADVANCED }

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
            SettingsSidebarSectionHeader(SettingsCategorySection.CORE.label)
            coreCategories.forEach { category ->
                SettingsSidebarItem(
                    category = category,
                    selected = selectedCategoryId == category.id,
                    onClick = { onSelectCategory(category.id) },
                )
            }

            if (advancedCategories.isNotEmpty()) {
                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 8.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                )
                SettingsSidebarSectionHeader(SettingsCategorySection.ADVANCED.label)
                advancedCategories.forEach { category ->
                    SettingsSidebarItem(
                        category = category,
                        selected = selectedCategoryId == category.id,
                        onClick = { onSelectCategory(category.id) },
                    )
                }
            }
        }
    }
}

@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName")
private fun SettingsSidebarSectionHeader(label: String) {
    Text(
        text = label.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
    )
}

@Composable
@Suppress("ktlint:standard:function-naming", "FunctionName")
private fun SettingsSidebarItem(
    category: SettingsCategory,
    selected: Boolean,
    onClick: () -> Unit,
) {
    NavigationDrawerItem(
        icon = {
            Icon(
                imageVector = category.icon,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
            )
        },
        label = {
            Text(
                text = category.title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            )
        },
        selected = selected,
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier.height(44.dp),
        colors =
            NavigationDrawerItemDefaults.colors(
                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                unselectedContainerColor = androidx.compose.ui.graphics.Color.Transparent,
                selectedIconColor = MaterialTheme.colorScheme.primary,
                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                selectedTextColor = MaterialTheme.colorScheme.onPrimaryContainer,
                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
            ),
    )
}

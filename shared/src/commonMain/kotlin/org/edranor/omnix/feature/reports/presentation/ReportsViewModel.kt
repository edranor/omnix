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

package org.edranor.omnix.feature.reports.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.edranor.omnix.core.domain.tools.BundledPluginsManager
import org.edranor.omnix.core.domain.tools.CustomTool
import org.edranor.omnix.core.domain.tools.CustomToolsManager
import org.edranor.omnix.core.utils.ExternalToolsLauncher
import org.edranor.omnix.core.utils.generateUuidString
import org.edranor.omnix.domain.repository.SettingsRepository
import org.edranor.omnix.feature.catalog.domain.SavedDatasetModel
import org.edranor.omnix.feature.catalog.domain.repository.SavedDatasetsRepository
import org.edranor.omnix.feature.referencedata.domain.CategoryModel
import org.edranor.omnix.feature.referencedata.domain.repository.CategoriesRepository
import org.edranor.omnix.feature.reports.data.ReportsRepository
import org.edranor.omnix.feature.reports.domain.GenerateReportUseCase
import org.edranor.omnix.feature.reports.domain.ReportDefinitionModel
import org.edranor.omnix.feature.reports.domain.ReportExecutionMode
import org.edranor.omnix.feature.reports.domain.ReportExecutionResult
import org.edranor.omnix.feature.reports.domain.ReportFormatDescriptor
import org.edranor.omnix.feature.reports.domain.ReportOutputFormat
import org.edranor.omnix.feature.reports.domain.ReportTargetType
import org.edranor.omnix.feature.reports.domain.ReportType

/**
 * UI state for the Reports and Static Website Creator screen.
 *
 * @property allReports Master list of all report definitions from repository.
 * @property filteredReports Reports filtered by active category, search query, and report type.
 * @property categories List of available categories for filtering.
 * @property savedDatasets List of available saved datasets for template configuration.
 * @property collectibleSets List of available collectible sets for scope configuration.
 * @property selectedCategoryId Currently selected category ID filter (or null for all).
 * @property selectedReportType Currently selected report type filter (or null for all).
 * @property showOnlyFavorites True if only favorite reports should be displayed.
 * @property searchQuery Active textual search query.
 * @property isRunningReport True if report execution is in-progress.
 * @property runningReportName Name of report currently executing.
 * @property executionResult Result of the latest executed report.
 * @property editingReport Report model currently open in the template editor dialog.
 * @property isCreatingReport True if currently creating a brand new report.
 * @property errorMessage Error message string if an operation failed.
 * @property showSelectPageSetDialogForReport The report definition to execute after selecting a page set.
 * @property pageSets List of available page sets.
 * @property runReportDialog Currently active report definition in the Run Report dialog.
 * @property selectedDatasetOverrideId Dataset ID override for running the active report.
 * @property selectedTargetTypeOverride Target scope override for running the active report.
 * @property selectedTargetSetIdOverride Target set ID override for running the active report.
 * @property selectedSortQueryOverride Sort query override for running the active report.
 * @property selectedFormatOverride Output format override for running the active report.
 * @property selectedPluginOverrideId Plugin exporter ID override for running the active report.
 * @property availableExporterPlugins Discovered and bundled plugins configured as report exporters.
 * @property executedDatasetOverrideId Dataset ID used during the most recent report execution.
 * @property executedPageSetId PageSet ID used during the most recent report execution.
 * @property executedTargetTypeOverride Target scope override used during the most recent report execution.
 * @property executedTargetSetIdOverride Target set ID used during the most recent report execution.
 * @property executedSortQueryOverride Sort query override used during the most recent report execution.
 * @property executedFormatOverride Output format used during the most recent report execution.
 * @property executedPluginOverrideId Plugin exporter ID used during the most recent report execution.
 * @property editingFileResult The report execution result currently open in the internal file editor.
 * @property editingFileContent The text content currently being edited in the internal file editor.
 * @property editingTemplateReport The report definition currently open in the dedicated template editor dialog.
 * @property externalEditorPath The configured external text editor executable path.
 */
data class ReportsViewState(
    val allReports: List<ReportDefinitionModel> = emptyList(),
    val filteredReports: List<ReportDefinitionModel> = emptyList(),
    val categories: List<CategoryModel> = emptyList(),
    val savedDatasets: List<SavedDatasetModel> = emptyList(),
    val collectibleSets: List<org.edranor.omnix.feature.catalog.domain.CollectibleSetModel> = emptyList(),
    val selectedCategoryId: String? = null,
    val selectedReportType: ReportType? = null,
    val showOnlyFavorites: Boolean = false,
    val searchQuery: String = "",
    val isRunningReport: Boolean = false,
    val runningReportName: String? = null,
    val executionResult: ReportExecutionResult? = null,
    val editingReport: ReportDefinitionModel? = null,
    val isCreatingReport: Boolean = false,
    val errorMessage: String? = null,
    val showSelectPageSetDialogForReport: ReportDefinitionModel? = null,
    val pageSets: List<org.edranor.omnix.feature.reports.domain.PageSetModel> = emptyList(),
    val runReportDialog: ReportDefinitionModel? = null,
    val selectedDatasetOverrideId: String? = null,
    val selectedTargetTypeOverride: ReportTargetType? = null,
    val selectedTargetSetIdOverride: String? = null,
    val selectedSortQueryOverride: String? = null,
    val selectedFormatOverride: ReportOutputFormat? = null,
    val selectedPluginOverrideId: String? = null,
    val availableExporterPlugins: List<CustomTool> = emptyList(),
    val executedDatasetOverrideId: String? = null,
    val executedPageSetId: String? = null,
    val executedTargetTypeOverride: ReportTargetType? = null,
    val executedTargetSetIdOverride: String? = null,
    val executedSortQueryOverride: String? = null,
    val executedFormatOverride: ReportOutputFormat? = null,
    val executedPluginOverrideId: String? = null,
    val editingFileResult: ReportExecutionResult? = null,
    val editingFileContent: String? = null,
    val editingTemplateReport: ReportDefinitionModel? = null,
    val externalEditorPath: String? = null,
    val pendingLargeReportWarning: LargeReportWarning? = null,
)

/**
 * Details of a report execution that meets large-scope thresholds and awaits user confirmation.
 */
data class LargeReportWarning(
    val report: ReportDefinitionModel,
    val targetType: ReportTargetType,
    val itemCount: Int,
    val threshold: Int = GenerateReportUseCase.LARGE_REPORT_THRESHOLD,
    val datasetIdOverride: String? = null,
    val targetPageSetId: String? = null,
    val triggerCompletionHooksOverride: Boolean? = null,
    val targetSetIdOverride: String? = null,
    val sortQueryOverride: String? = null,
    val formatOverride: ReportOutputFormat? = null,
    val pluginIdOverride: String? = null,
)

/**
 * ViewModel orchestrating the report catalog, execution, template editor, and static web publishing.
 */
@Suppress("TooManyFunctions")
class ReportsViewModel(
    private val reportsRepository: ReportsRepository,
    private val generateReportUseCase: GenerateReportUseCase,
    private val categoriesRepository: CategoriesRepository,
    private val externalToolsLauncher: ExternalToolsLauncher = ExternalToolsLauncher(),
    private val savedDatasetsRepository: SavedDatasetsRepository? = null,
    private val pageSetRepository: org.edranor.omnix.feature.reports.domain.repository.PageSetRepository? = null,
    private val collectibleSetRepository: org.edranor.omnix.feature.catalog.domain.repository.CollectibleSetRepository? = null,
    private val settingsRepository: SettingsRepository? = null,
    private val customToolsManager: CustomToolsManager? = null,
    private val bundledPluginsManager: BundledPluginsManager? = null,
) : ViewModel() {
    private val _state = MutableStateFlow(ReportsViewState())
    val state: StateFlow<ReportsViewState> = _state.asStateFlow()
    private var activeReportJob: Job? = null

    init {
        viewModelScope.launch {
            reportsRepository.ensureSystemReportsSeeded()
            val initialPlugins = loadAvailableExporterPlugins()
            _state.update { it.copy(availableExporterPlugins = initialPlugins) }
        }

        observeData()
    }

    private fun observeData() {
        reportsRepository.getAllReportDefinitions()
            .combine(categoriesRepository.getAllCategories()) { reports, categories ->
                Pair(reports, categories)
            }
            .onEach { (reports, categories) ->
                val sortedReports =
                    reports.sortedWith(
                        compareBy({ it.reportType.ordinal }, { it.name.lowercase() }),
                    )
                _state.update { current ->
                    val filtered =
                        applyFilters(
                            reports,
                            current.selectedCategoryId,
                            current.selectedReportType,
                            current.showOnlyFavorites,
                            current.searchQuery,
                        )
                    current.copy(
                        allReports = sortedReports,
                        filteredReports = filtered,
                        categories = categories,
                    )
                }
            }
            .launchIn(viewModelScope)

        collectibleSetRepository?.getAllSets()
            ?.onEach { sets ->
                _state.update { it.copy(collectibleSets = sets) }
            }
            ?.launchIn(viewModelScope)

        savedDatasetsRepository?.getAllSavedDatasetViews()
            ?.onEach { datasets ->
                val models =
                    datasets.map {
                        SavedDatasetModel(
                            id = it.id,
                            categoryId = it.categoryId,
                            name = it.name,
                            queryString = it.queryString,
                            sortQuery = it.sortQuery,
                            target = it.target,
                            createdAt = it.createdAt,
                        )
                    }
                _state.update { it.copy(savedDatasets = models) }
            }
            ?.launchIn(viewModelScope)

        pageSetRepository?.getAllPageSetsFlow()
            ?.onEach { pageSets ->
                _state.update { it.copy(pageSets = pageSets) }
            }
            ?.launchIn(viewModelScope)

        settingsRepository?.textEditorPath
            ?.onEach { path ->
                _state.update { it.copy(externalEditorPath = path.trim().ifBlank { null }) }
            }
            ?.launchIn(viewModelScope)

        customToolsManager?.tools
            ?.onEach { configured ->
                val bundled = bundledPluginsManager?.getAvailablePlugins() ?: emptyList()
                val configuredExporters =
                    configured.filter { it.isReportExporter }.map { tool ->
                        if (tool.outputExtension.isNullOrBlank()) {
                            val matchingBundled = bundled.find { it.id == tool.id }
                            if (matchingBundled?.outputExtension != null) {
                                tool.copy(outputExtension = matchingBundled.outputExtension)
                            } else {
                                tool
                            }
                        } else {
                            tool
                        }
                    }
                val bundledExporters =
                    bundled
                        .filter { it.isReportExporter }
                        .filter { bp -> configuredExporters.none { it.id == bp.id } }
                        .mapNotNull { bundledPluginsManager?.createCustomTool(it) }
                _state.update { it.copy(availableExporterPlugins = configuredExporters + bundledExporters) }
            }
            ?.launchIn(viewModelScope)
    }

    private suspend fun loadAvailableExporterPlugins(): List<CustomTool> {
        val configured = customToolsManager?.getTools() ?: emptyList()
        val bundled = bundledPluginsManager?.getAvailablePlugins() ?: emptyList()
        val configuredExporters =
            configured.filter { it.isReportExporter }.map { tool ->
                if (tool.outputExtension.isNullOrBlank()) {
                    val matchingBundled = bundled.find { it.id == tool.id }
                    if (matchingBundled?.outputExtension != null) {
                        tool.copy(outputExtension = matchingBundled.outputExtension)
                    } else {
                        tool
                    }
                } else {
                    tool
                }
            }
        val bundledExporters =
            bundled
                .filter { it.isReportExporter }
                .filter { bp -> configuredExporters.none { it.id == bp.id } }
                .mapNotNull { bundledPluginsManager?.createCustomTool(it) }
        return configuredExporters + bundledExporters
    }

    /** Sets or clears the category filter. */
    fun selectCategory(categoryId: String?) {
        _state.update { current ->
            val filtered =
                applyFilters(
                    current.allReports,
                    categoryId,
                    current.selectedReportType,
                    current.showOnlyFavorites,
                    current.searchQuery,
                )
            current.copy(selectedCategoryId = categoryId, filteredReports = filtered)
        }
    }

    /** Sets or clears the report type filter. */
    fun selectReportType(reportType: ReportType?) {
        _state.update { current ->
            val filtered =
                applyFilters(
                    current.allReports,
                    current.selectedCategoryId,
                    reportType,
                    showOnlyFavorites = false,
                    current.searchQuery,
                )
            current.copy(selectedReportType = reportType, showOnlyFavorites = false, filteredReports = filtered)
        }
    }

    /** Sets or clears the favorites-only filter. */
    fun selectFavoritesOnly(onlyFavorites: Boolean = true) {
        _state.update { current ->
            val filtered =
                applyFilters(
                    current.allReports,
                    current.selectedCategoryId,
                    reportType = null,
                    showOnlyFavorites = onlyFavorites,
                    searchQuery = current.searchQuery,
                )
            current.copy(showOnlyFavorites = onlyFavorites, selectedReportType = null, filteredReports = filtered)
        }
    }

    /** Updates the textual search query. */
    fun setSearchQuery(query: String) {
        _state.update { current ->
            val filtered =
                applyFilters(
                    current.allReports,
                    current.selectedCategoryId,
                    current.selectedReportType,
                    current.showOnlyFavorites,
                    query,
                )
            current.copy(searchQuery = query, filteredReports = filtered)
        }
    }

    /** Opens the Run Report dialog in configuration mode without executing immediately. */
    fun openRunReport(
        report: ReportDefinitionModel,
        targetTypeOverride: ReportTargetType? = null,
        targetSetIdOverride: String? = null,
    ) {
        val defaultPluginId =
            if (report.outputFormat == ReportOutputFormat.PLUGIN) {
                report.resolveEffectiveFormatDescriptors(_state.value.availableExporterPlugins).firstOrNull { it.isPlugin }?.pluginId
            } else {
                null
            }
        _state.update {
            it.copy(
                runReportDialog = report,
                selectedDatasetOverrideId = null,
                selectedTargetTypeOverride = targetTypeOverride ?: report.targetType,
                selectedTargetSetIdOverride = targetSetIdOverride ?: report.targetSetId,
                selectedSortQueryOverride = report.sortQuery,
                selectedFormatOverride = null,
                selectedPluginOverrideId = defaultPluginId,
                executionResult = null,
                executedDatasetOverrideId = null,
                executedPageSetId = null,
                executedTargetTypeOverride = null,
                executedTargetSetIdOverride = null,
                executedSortQueryOverride = null,
                executedFormatOverride = null,
            )
        }
    }

    /** Selects or clears a dataset/filter override for report execution. */
    fun selectDatasetOverride(datasetId: String?) {
        _state.update { it.copy(selectedDatasetOverrideId = datasetId) }
    }

    /** Selects or clears a target scope type override for report execution. */
    fun selectTargetTypeOverride(targetType: ReportTargetType?) {
        _state.update { it.copy(selectedTargetTypeOverride = targetType) }
    }

    /** Selects or clears a target set ID override for report execution. */
    fun selectTargetSetIdOverride(setId: String?) {
        _state.update { it.copy(selectedTargetSetIdOverride = setId) }
    }

    /** Selects or clears a sort query override for report execution. */
    fun selectSortQueryOverride(sortQuery: String?) {
        _state.update { it.copy(selectedSortQueryOverride = sortQuery) }
    }

    /** Runs the specified report definition with optional overrides. */
    fun runReport(
        report: ReportDefinitionModel,
        datasetIdOverride: String? = _state.value.selectedDatasetOverrideId,
        targetPageSetId: String? = null,
        triggerCompletionHooksOverride: Boolean? = null,
        targetTypeOverride: ReportTargetType? = _state.value.selectedTargetTypeOverride,
        targetSetIdOverride: String? = _state.value.selectedTargetSetIdOverride,
        sortQueryOverride: String? = _state.value.selectedSortQueryOverride,
        formatOverride: ReportOutputFormat? = _state.value.selectedFormatOverride,
        pluginIdOverride: String? = _state.value.selectedPluginOverrideId,
        skipLargeReportWarning: Boolean = false,
    ) {
        _state.update {
            it.copy(
                runReportDialog = report,
                selectedDatasetOverrideId = datasetIdOverride,
                selectedTargetTypeOverride = targetTypeOverride,
                selectedTargetSetIdOverride = targetSetIdOverride,
                selectedSortQueryOverride = sortQueryOverride,
                selectedFormatOverride = formatOverride,
                selectedPluginOverrideId = pluginIdOverride,
            )
        }
        val effectiveTargetType = targetTypeOverride ?: report.targetType
        val warningEnabled = settingsRepository?.largeReportWarningEnabled?.value ?: true
        val customThreshold = settingsRepository?.largeReportThreshold?.value
        if (!skipLargeReportWarning && warningEnabled) {
            viewModelScope.launch {
                val count =
                    generateReportUseCase.countReportItems(
                        report = report,
                        categoryId = _state.value.selectedCategoryId,
                        targetPageSetId = targetPageSetId,
                        datasetIdOverride = datasetIdOverride,
                        targetTypeOverride = effectiveTargetType,
                        targetSetIdOverride = targetSetIdOverride,
                        sortQueryOverride = sortQueryOverride,
                    )
                val effectiveTargetSetId = targetSetIdOverride ?: report.targetSetId
                if (generateReportUseCase.isLargeReport(
                        targetType = effectiveTargetType,
                        itemCount = count,
                        targetSetId = effectiveTargetSetId,
                        customThreshold = customThreshold,
                        warningEnabled = warningEnabled,
                    )
                ) {
                    _state.update {
                        it.copy(
                            pendingLargeReportWarning =
                                LargeReportWarning(
                                    report = report,
                                    targetType = effectiveTargetType,
                                    itemCount = count,
                                    threshold = customThreshold ?: GenerateReportUseCase.LARGE_REPORT_THRESHOLD,
                                    datasetIdOverride = datasetIdOverride,
                                    targetPageSetId = targetPageSetId,
                                    triggerCompletionHooksOverride = triggerCompletionHooksOverride,
                                    targetSetIdOverride = targetSetIdOverride,
                                    sortQueryOverride = sortQueryOverride,
                                    formatOverride = formatOverride,
                                    pluginIdOverride = pluginIdOverride,
                                ),
                        )
                    }
                } else {
                    executeReport(
                        report = report,
                        targetPageSetId = targetPageSetId,
                        datasetIdOverride = datasetIdOverride,
                        triggerCompletionHooksOverride = triggerCompletionHooksOverride,
                        targetTypeOverride = targetTypeOverride,
                        targetSetIdOverride = targetSetIdOverride,
                        sortQueryOverride = sortQueryOverride,
                        formatOverride = formatOverride,
                        pluginIdOverride = pluginIdOverride,
                    )
                }
            }
        } else {
            executeReport(
                report = report,
                targetPageSetId = targetPageSetId,
                datasetIdOverride = datasetIdOverride,
                triggerCompletionHooksOverride = triggerCompletionHooksOverride,
                targetTypeOverride = targetTypeOverride,
                targetSetIdOverride = targetSetIdOverride,
                sortQueryOverride = sortQueryOverride,
                formatOverride = formatOverride,
                pluginIdOverride = pluginIdOverride,
            )
        }
    }

    /** Updates the selected output format override for the active report run. */
    fun selectFormatOverride(format: ReportOutputFormat?) {
        _state.update {
            it.copy(
                selectedFormatOverride = format,
                selectedPluginOverrideId = if (format != ReportOutputFormat.PLUGIN) null else it.selectedPluginOverrideId,
            )
        }
    }

    /** Updates the selected plugin exporter override for the active report run. */
    fun selectPluginOverride(pluginId: String?) {
        _state.update {
            it.copy(
                selectedFormatOverride = if (pluginId != null) ReportOutputFormat.PLUGIN else it.selectedFormatOverride,
                selectedPluginOverrideId = pluginId,
            )
        }
    }

    /** Updates the selected format descriptor (core format or plugin exporter) for the active report run. */
    fun selectFormatDescriptor(descriptor: ReportFormatDescriptor?) {
        if (descriptor == null) {
            _state.update {
                it.copy(
                    selectedFormatOverride = null,
                    selectedPluginOverrideId = null,
                )
            }
        } else if (descriptor.isPlugin) {
            _state.update {
                it.copy(
                    selectedFormatOverride = ReportOutputFormat.PLUGIN,
                    selectedPluginOverrideId = descriptor.pluginId,
                )
            }
        } else {
            _state.update {
                it.copy(
                    selectedFormatOverride = descriptor.coreFormat,
                    selectedPluginOverrideId = null,
                )
            }
        }
    }

    /** Closes the Run Report dialog and clears the active execution result. */
    fun dismissRunReportDialog() {
        _state.update {
            it.copy(
                runReportDialog = null,
                selectedDatasetOverrideId = null,
                selectedTargetTypeOverride = null,
                selectedTargetSetIdOverride = null,
                selectedSortQueryOverride = null,
                selectedFormatOverride = null,
                selectedPluginOverrideId = null,
                executionResult = null,
                executedDatasetOverrideId = null,
                executedPageSetId = null,
                executedTargetTypeOverride = null,
                executedTargetSetIdOverride = null,
                executedSortQueryOverride = null,
                executedFormatOverride = null,
                executedPluginOverrideId = null,
                pendingLargeReportWarning = null,
            )
        }
    }

    /** Confirms and executes the pending large report run. */
    fun confirmRunLargeReport() {
        val warning = _state.value.pendingLargeReportWarning ?: return
        _state.update { it.copy(pendingLargeReportWarning = null) }
        executeReport(
            report = warning.report,
            targetPageSetId = warning.targetPageSetId,
            datasetIdOverride = warning.datasetIdOverride,
            triggerCompletionHooksOverride = warning.triggerCompletionHooksOverride,
            targetTypeOverride = warning.targetType,
            targetSetIdOverride = warning.targetSetIdOverride,
            sortQueryOverride = warning.sortQueryOverride,
            formatOverride = warning.formatOverride,
            pluginIdOverride = warning.pluginIdOverride,
        )
    }

    /** Dismisses the pending large report execution warning dialog. */
    fun dismissLargeReportWarning() {
        _state.update { it.copy(pendingLargeReportWarning = null) }
    }

    /** Cancels the currently running report generation task. */
    fun cancelRunningReport() {
        activeReportJob?.cancel()
        activeReportJob = null
        _state.update {
            it.copy(
                isRunningReport = false,
                runningReportName = null,
                errorMessage = "Report generation stopped.",
            )
        }
    }

    /** Closes the Select Page Set dialog. */
    fun dismissSelectPageSetDialog() {
        _state.update { it.copy(showSelectPageSetDialogForReport = null) }
    }

    /** Executes a page set report. */
    fun executePageSetReport(
        report: ReportDefinitionModel,
        pageSetId: String,
        triggerCompletionHooksOverride: Boolean? = null,
        formatOverride: ReportOutputFormat? = _state.value.selectedFormatOverride,
        pluginIdOverride: String? = _state.value.selectedPluginOverrideId,
    ) {
        _state.update { it.copy(showSelectPageSetDialogForReport = null) }
        executeReport(
            report = report,
            targetPageSetId = pageSetId,
            datasetIdOverride = _state.value.selectedDatasetOverrideId,
            triggerCompletionHooksOverride = triggerCompletionHooksOverride,
            targetTypeOverride = _state.value.selectedTargetTypeOverride,
            targetSetIdOverride = _state.value.selectedTargetSetIdOverride,
            sortQueryOverride = _state.value.selectedSortQueryOverride,
            formatOverride = formatOverride,
            pluginIdOverride = pluginIdOverride,
        )
    }

    private fun executeReport(
        report: ReportDefinitionModel,
        targetPageSetId: String?,
        datasetIdOverride: String? = null,
        triggerCompletionHooksOverride: Boolean? = null,
        targetTypeOverride: ReportTargetType? = null,
        targetSetIdOverride: String? = null,
        sortQueryOverride: String? = null,
        formatOverride: ReportOutputFormat? = null,
        pluginIdOverride: String? = null,
    ) {
        val effectiveFormat = formatOverride ?: _state.value.selectedFormatOverride ?: report.outputFormat
        val effectivePluginId =
            pluginIdOverride ?: _state.value.selectedPluginOverrideId ?: run {
                if (effectiveFormat == ReportOutputFormat.PLUGIN) {
                    report.resolveEffectiveFormatDescriptors(_state.value.availableExporterPlugins).firstOrNull { it.isPlugin }?.pluginId
                } else {
                    null
                }
            }
        val effectiveReport = if (effectiveFormat != report.outputFormat) report.copy(outputFormat = effectiveFormat) else report

        activeReportJob?.cancel()
        activeReportJob =
            viewModelScope.launch {
                _state.update { it.copy(isRunningReport = true, runningReportName = effectiveReport.name, errorMessage = null) }
                val result =
                    generateReportUseCase(
                        report = effectiveReport,
                        categoryId = _state.value.selectedCategoryId,
                        targetPageSetId = targetPageSetId,
                        datasetIdOverride = datasetIdOverride,
                        triggerCompletionHooksOverride = triggerCompletionHooksOverride,
                        targetTypeOverride = targetTypeOverride,
                        targetSetIdOverride = targetSetIdOverride,
                        sortQueryOverride = sortQueryOverride,
                        pluginIdOverride = effectivePluginId,
                    )
                if (!isActive) return@launch
                result.fold(
                    onSuccess = { execResult ->
                        _state.update {
                            it.copy(
                                isRunningReport = false,
                                runningReportName = null,
                                executionResult = execResult,
                                executedDatasetOverrideId = datasetIdOverride,
                                executedPageSetId = targetPageSetId,
                                executedTargetTypeOverride = targetTypeOverride,
                                executedTargetSetIdOverride = targetSetIdOverride,
                                executedSortQueryOverride = sortQueryOverride,
                                executedFormatOverride = effectiveFormat,
                                executedPluginOverrideId = effectivePluginId,
                            )
                        }
                    },
                    onFailure = { error ->
                        if (error is CancellationException) {
                            _state.update {
                                it.copy(
                                    isRunningReport = false,
                                    runningReportName = null,
                                )
                            }
                        } else {
                            _state.update {
                                it.copy(
                                    isRunningReport = false,
                                    runningReportName = null,
                                    errorMessage = "Report generation failed: ${error.message}",
                                )
                            }
                        }
                    },
                )
            }
    }

    /** Toggles the favorite flag on a report. */
    fun toggleFavorite(reportId: String) {
        viewModelScope.launch {
            reportsRepository.toggleFavorite(reportId)
        }
    }

    /** Clones a report definition as a custom editable report. */
    fun cloneReport(report: ReportDefinitionModel) {
        viewModelScope.launch {
            val cloned =
                report.copy(
                    id = generateUuidString(),
                    name = "${report.name} (Copy)",
                    isSystem = false,
                    isFavorite = false,
                    sortOrder = report.sortOrder + 10,
                )
            reportsRepository.saveReportDefinition(cloned)
        }
    }

    /** Deletes a custom report definition. */
    fun deleteReport(reportId: String) {
        viewModelScope.launch {
            reportsRepository.deleteReportDefinition(reportId)
        }
    }

    /** Opens dialog to create a new custom report. */
    fun startCreateReport() {
        val newReport =
            ReportDefinitionModel(
                id = generateUuidString(),
                code = "NEW_CUSTOM_REPORT",
                categoryId = _state.value.selectedCategoryId,
                name = "New Custom Report",
                description = "",
                reportType = ReportType.CUSTOM,
                executionMode = ReportExecutionMode.SINGLE_FILE,
                outputFormat = ReportOutputFormat.HTML,
                templateContent = "",
                isSystem = false,
            )
        _state.update { it.copy(isCreatingReport = true, editingReport = newReport) }
    }

    /** Opens template editor for an existing report. */
    fun startEditReport(report: ReportDefinitionModel) {
        _state.update { it.copy(isCreatingReport = false, editingReport = report) }
    }

    /** Saves a created or edited report. */
    fun saveReport(report: ReportDefinitionModel) {
        viewModelScope.launch {
            reportsRepository.saveReportDefinition(report)
            _state.update { it.copy(editingReport = null, isCreatingReport = false) }
        }
    }

    /** Opens the dedicated template editor for a report. */
    fun startEditTemplate(report: ReportDefinitionModel) {
        _state.update { it.copy(editingTemplateReport = report) }
    }

    /** Saves updated template markup in the dedicated template editor. */
    fun saveTemplateContent(
        report: ReportDefinitionModel,
        updatedTemplate: String,
    ) {
        viewModelScope.launch {
            try {
                val updated = report.copy(templateContent = updatedTemplate)
                reportsRepository.saveReportDefinition(updated)
                _state.update { it.copy(editingTemplateReport = null) }
            } catch (e: Exception) {
                _state.update { it.copy(errorMessage = "Failed to save template: ${e.message}") }
            }
        }
    }

    /** Clones a system report and immediately opens it in the dedicated template editor. */
    fun cloneAndEditTemplate(report: ReportDefinitionModel) {
        viewModelScope.launch {
            try {
                val cloned =
                    report.copy(
                        id = generateUuidString(),
                        name = "${report.name} (Custom)",
                        isSystem = false,
                        isFavorite = false,
                        sortOrder = report.sortOrder + 10,
                    )
                reportsRepository.saveReportDefinition(cloned)
                _state.update { it.copy(editingTemplateReport = cloned) }
            } catch (e: Exception) {
                _state.update { it.copy(errorMessage = "Failed to clone report: ${e.message}") }
            }
        }
    }

    /** Closes the dedicated template editor dialog. */
    fun dismissTemplateEditor() {
        _state.update { it.copy(editingTemplateReport = null) }
    }

    /** Closes the report details editor dialog without saving. */
    fun dismissEdit() {
        _state.update { it.copy(editingReport = null, isCreatingReport = false) }
    }

    /** Closes the report execution result. */
    fun dismissExecutionResult() {
        _state.update { it.copy(executionResult = null) }
    }

    /** Clears the current error message. */
    fun clearError() {
        _state.update { it.copy(errorMessage = null) }
    }

    /** Opens the generated report file in the configured external text editor, falling back to the internal editor if not configured or failed. */
    fun openFileInEditor(result: ReportExecutionResult) {
        val filePath = resolveGeneratedTargetFilePath(result) ?: return
        val editorPath = settingsRepository?.textEditorPath?.value.orEmpty().trim()
        val launchedExternal =
            if (editorPath.isNotEmpty()) {
                externalToolsLauncher.launchTextEditor(editorPath, filePath)
            } else {
                false
            }
        if (!launchedExternal) {
            val content = readFileContent(filePath) ?: result.renderedContent
            _state.update {
                it.copy(
                    editingFileResult = result,
                    editingFileContent = content,
                )
            }
        }
    }

    /** Saves changes made to the generated file in the internal file editor. */
    fun saveEditedFile(
        result: ReportExecutionResult,
        newContent: String,
    ) {
        val filePath = resolveGeneratedTargetFilePath(result) ?: return
        val lastSlash = filePath.lastIndexOfAny(charArrayOf('/', '\\'))
        val dir = if (lastSlash >= 0) filePath.substring(0, lastSlash) else ""
        val name = if (lastSlash >= 0) filePath.substring(lastSlash + 1) else filePath
        val saved = externalToolsLauncher.writeTextFile(dir, name, newContent)
        if (saved) {
            _state.update {
                it.copy(
                    editingFileResult = null,
                    editingFileContent = null,
                    executionResult = result.copy(renderedContent = newContent),
                )
            }
        } else {
            _state.update { it.copy(errorMessage = "Failed to save file changes.") }
        }
    }

    /** Closes the internal file editor dialog without saving. */
    fun dismissInternalFileEditor() {
        _state.update { it.copy(editingFileResult = null, editingFileContent = null) }
    }

    /** Opens a template in the configured external text editor, saving current content to a temporary template file first. */
    fun openTemplateInExternalEditor(
        report: ReportDefinitionModel,
        currentContent: String,
    ): String? {
        val editorPath = settingsRepository?.textEditorPath?.value.orEmpty().trim()
        if (editorPath.isBlank()) {
            _state.update { it.copy(errorMessage = "No external text editor configured in Settings.") }
            return null
        }
        val tempDir = externalToolsLauncher.getTempDir()
        val safeName = report.name.lowercase().replace(Regex("[^a-z0-9_]"), "_").trim('_').ifBlank { "report_template" }
        val filename = "${safeName}_template${report.outputFormat.extension}"
        val written = externalToolsLauncher.writeTextFile(tempDir, filename, currentContent)
        if (!written) {
            _state.update { it.copy(errorMessage = "Failed to export template to temporary file.") }
            return null
        }
        val filePath = if (tempDir.endsWith("/") || tempDir.endsWith("\\")) "$tempDir$filename" else "$tempDir/$filename"
        val launched = externalToolsLauncher.launchTextEditor(editorPath, filePath)
        if (!launched) {
            _state.update { it.copy(errorMessage = "Failed to launch external text editor: $editorPath") }
            return null
        }
        return filePath
    }

    /** Reloads template content from the temporary file edited in the external editor. */
    fun reloadTemplateFromFile(filePath: String): String? {
        return readFileContent(filePath)
    }

    private fun resolveGeneratedTargetFilePath(result: ReportExecutionResult): String? {
        return result.generatedFilePath ?: result.generatedDirectoryPath?.let { dir ->
            val separator = if (dir.endsWith("/") || dir.endsWith("\\")) "" else "/"
            "$dir${separator}index.html"
        }
    }

    private fun readFileContent(filePath: String): String? {
        val lastSlash = filePath.lastIndexOfAny(charArrayOf('/', '\\'))
        val dir = if (lastSlash >= 0) filePath.substring(0, lastSlash) else ""
        val name = if (lastSlash >= 0) filePath.substring(lastSlash + 1) else filePath
        return externalToolsLauncher.readTextFile(dir, name)
    }

    /** Opens an executed report file in the system default browser. */
    fun openInBrowser(result: ReportExecutionResult) {
        val path = result.generatedFilePath ?: return
        val url = if (path.startsWith("http://") || path.startsWith("https://")) path else "file://$path"
        val launched = externalToolsLauncher.launchUrl(url)
        if (!launched && !path.startsWith("http://") && !path.startsWith("https://")) {
            externalToolsLauncher.launchTextEditor("", path)
        }
    }

    /** Opens the folder containing the generated report or bundle. */
    fun openFolder(result: ReportExecutionResult) {
        val folderPath =
            result.generatedDirectoryPath
                ?: result.generatedFilePath?.let {
                    val lastSlash = it.lastIndexOfAny(charArrayOf('/', '\\'))
                    if (lastSlash > 0) it.substring(0, lastSlash) else null
                }
                ?: externalToolsLauncher.getGeneratedReportsDir()

        externalToolsLauncher.launchTextEditor("", folderPath)
    }

    private fun applyFilters(
        reports: List<ReportDefinitionModel>,
        categoryId: String?,
        reportType: ReportType?,
        showOnlyFavorites: Boolean,
        searchQuery: String,
    ): List<ReportDefinitionModel> {
        val query = searchQuery.trim().lowercase()
        return reports.filter { report ->
            val matchCategory = categoryId == null || report.categoryId == null || report.categoryId == categoryId
            val matchType = reportType == null || report.reportType == reportType
            val matchFavorite = !showOnlyFavorites || report.isFavorite
            val matchQuery =
                query.isEmpty() ||
                    report.name.lowercase().contains(query) ||
                    (report.description?.lowercase()?.contains(query) == true) ||
                    report.reportType.displayName.lowercase().contains(query) ||
                    report.outputFormat.name.lowercase().contains(query)
            matchCategory && matchType && matchFavorite && matchQuery
        }.sortedWith(
            compareBy(
                { it.reportType.ordinal },
                { it.name.lowercase() },
            ),
        )
    }
}

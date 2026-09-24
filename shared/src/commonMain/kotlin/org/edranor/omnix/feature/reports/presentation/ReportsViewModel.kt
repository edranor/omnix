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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.edranor.omnix.core.utils.ExternalToolsLauncher
import org.edranor.omnix.core.utils.generateUuidString
import org.edranor.omnix.feature.catalog.domain.SavedDatasetModel
import org.edranor.omnix.feature.catalog.domain.repository.SavedDatasetsRepository
import org.edranor.omnix.feature.referencedata.domain.CategoryModel
import org.edranor.omnix.feature.referencedata.domain.repository.CategoriesRepository
import org.edranor.omnix.feature.reports.data.ReportsRepository
import org.edranor.omnix.feature.reports.domain.GenerateReportUseCase
import org.edranor.omnix.feature.reports.domain.ReportDefinitionModel
import org.edranor.omnix.feature.reports.domain.ReportExecutionMode
import org.edranor.omnix.feature.reports.domain.ReportExecutionResult
import org.edranor.omnix.feature.reports.domain.ReportOutputFormat
import org.edranor.omnix.feature.reports.domain.ReportType

/**
 * UI state for the Reports and Static Website Creator screen.
 *
 * @property allReports Master list of all report definitions from repository.
 * @property filteredReports Reports filtered by active category, search query, and report type.
 * @property categories List of available categories for filtering.
 * @property savedDatasets List of available saved datasets for template configuration.
 * @property selectedCategoryId Currently selected category ID filter (or null for all).
 * @property selectedReportType Currently selected report type filter (or null for all).
 * @property searchQuery Active textual search query.
 * @property isRunningReport True if report execution is in-progress.
 * @property runningReportName Name of report currently executing.
 * @property executionResult Result of the latest executed report.
 * @property editingReport Report model currently open in the template editor dialog.
 * @property isCreatingReport True if currently creating a brand new report.
 * @property errorMessage Error message string if an operation failed.
 */
data class ReportsViewState(
    val allReports: List<ReportDefinitionModel> = emptyList(),
    val filteredReports: List<ReportDefinitionModel> = emptyList(),
    val categories: List<CategoryModel> = emptyList(),
    val savedDatasets: List<SavedDatasetModel> = emptyList(),
    val selectedCategoryId: String? = null,
    val selectedReportType: ReportType? = null,
    val searchQuery: String = "",
    val isRunningReport: Boolean = false,
    val runningReportName: String? = null,
    val executionResult: ReportExecutionResult? = null,
    val editingReport: ReportDefinitionModel? = null,
    val isCreatingReport: Boolean = false,
    val errorMessage: String? = null,
)

/**
 * ViewModel orchestrating the report catalog, execution, template editor, and static web publishing.
 */
class ReportsViewModel(
    private val reportsRepository: ReportsRepository,
    private val generateReportUseCase: GenerateReportUseCase,
    private val categoriesRepository: CategoriesRepository,
    private val externalToolsLauncher: ExternalToolsLauncher = ExternalToolsLauncher(),
    private val savedDatasetsRepository: SavedDatasetsRepository? = null,
) : ViewModel() {
    private val _state = MutableStateFlow(ReportsViewState())
    val state: StateFlow<ReportsViewState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            reportsRepository.ensureSystemReportsSeeded()
        }

        observeData()
    }

    private fun observeData() {
        reportsRepository.getAllReportDefinitions()
            .combine(categoriesRepository.getAllCategories()) { reports, categories ->
                Pair(reports, categories)
            }
            .onEach { (reports, categories) ->
                _state.update { current ->
                    val filtered = applyFilters(reports, current.selectedCategoryId, current.selectedReportType, current.searchQuery)
                    current.copy(
                        allReports = reports,
                        filteredReports = filtered,
                        categories = categories,
                    )
                }
            }
            .launchIn(viewModelScope)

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
    }

    /** Sets or clears the category filter. */
    fun selectCategory(categoryId: String?) {
        _state.update { current ->
            val filtered = applyFilters(current.allReports, categoryId, current.selectedReportType, current.searchQuery)
            current.copy(selectedCategoryId = categoryId, filteredReports = filtered)
        }
    }

    /** Sets or clears the report type filter. */
    fun selectReportType(reportType: ReportType?) {
        _state.update { current ->
            val filtered = applyFilters(current.allReports, current.selectedCategoryId, reportType, current.searchQuery)
            current.copy(selectedReportType = reportType, filteredReports = filtered)
        }
    }

    /** Updates the textual search query. */
    fun setSearchQuery(query: String) {
        _state.update { current ->
            val filtered = applyFilters(current.allReports, current.selectedCategoryId, current.selectedReportType, query)
            current.copy(searchQuery = query, filteredReports = filtered)
        }
    }

    /** Runs the specified report definition. */
    fun runReport(report: ReportDefinitionModel) {
        viewModelScope.launch {
            _state.update { it.copy(isRunningReport = true, runningReportName = report.name, errorMessage = null) }
            val result = generateReportUseCase(report = report, categoryId = _state.value.selectedCategoryId)
            result.fold(
                onSuccess = { execResult ->
                    _state.update {
                        it.copy(
                            isRunningReport = false,
                            runningReportName = null,
                            executionResult = execResult,
                        )
                    }
                },
                onFailure = { error ->
                    _state.update {
                        it.copy(
                            isRunningReport = false,
                            runningReportName = null,
                            errorMessage = "Report generation failed: ${error.message}",
                        )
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
                categoryId = _state.value.selectedCategoryId,
                name = "New Custom Report",
                description = "",
                reportType = ReportType.CUSTOM,
                executionMode = ReportExecutionMode.SINGLE_FILE,
                outputFormat = ReportOutputFormat.HTML,
                templateContent = "<html>\n<body>\n  <h1>{{ report.name }}</h1>\n</body>\n</html>",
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

    /** Closes the template editor dialog without saving. */
    fun dismissEdit() {
        _state.update { it.copy(editingReport = null, isCreatingReport = false) }
    }

    /** Closes the report viewer dialog. */
    fun dismissExecutionResult() {
        _state.update { it.copy(executionResult = null) }
    }

    /** Clears the current error message. */
    fun clearError() {
        _state.update { it.copy(errorMessage = null) }
    }

    /** Opens an executed report file in the system default browser. */
    fun openInBrowser(result: ReportExecutionResult) {
        val path = result.generatedFilePath ?: return
        val url = if (path.startsWith("http://") || path.startsWith("https://")) path else "file://$path"
        externalToolsLauncher.launchUrl(url)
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

    /** Saves or exports the report content using the host export callback or export directory. */
    fun saveAs(
        result: ReportExecutionResult,
        onExportRequested: ((content: String, defaultFileName: String) -> Unit)? = null,
    ) {
        val defaultFileName =
            result.generatedFilePath?.let {
                val lastSlash = it.lastIndexOfAny(charArrayOf('/', '\\'))
                if (lastSlash >= 0) it.substring(lastSlash + 1) else it
            } ?: run {
                val safeName = result.report.name.lowercase().replace("[^a-z0-9_-]".toRegex(), "_")
                "$safeName${result.outputFormat.extension}"
            }

        if (onExportRequested != null) {
            onExportRequested(result.renderedContent, defaultFileName)
        } else {
            val exportDir = externalToolsLauncher.getExportDir()
            val src = result.generatedFilePath
            if (src != null) {
                externalToolsLauncher.copyFile(src, exportDir, defaultFileName)
            } else {
                externalToolsLauncher.writeTextFile(exportDir, defaultFileName, result.renderedContent)
            }
        }
    }

    private fun applyFilters(
        reports: List<ReportDefinitionModel>,
        categoryId: String?,
        reportType: ReportType?,
        searchQuery: String,
    ): List<ReportDefinitionModel> {
        val query = searchQuery.trim().lowercase()
        return reports.filter { report ->
            val matchCategory = categoryId == null || report.categoryId == null || report.categoryId == categoryId
            val matchType = reportType == null || report.reportType == reportType
            val matchQuery =
                query.isEmpty() ||
                    report.name.lowercase().contains(query) ||
                    (report.description?.lowercase()?.contains(query) == true) ||
                    report.reportType.displayName.lowercase().contains(query) ||
                    report.outputFormat.name.lowercase().contains(query)
            matchCategory && matchType && matchQuery
        }
    }
}

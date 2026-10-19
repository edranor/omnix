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

package org.edranor.omnix.feature.reports.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.database.Report_definition_view
import org.edranor.omnix.feature.reports.domain.ReportDefinitionModel
import org.edranor.omnix.feature.reports.domain.ReportExecutionMode
import org.edranor.omnix.feature.reports.domain.ReportOutputFormat
import org.edranor.omnix.feature.reports.domain.ReportType

/**
 * Implementation of [ReportsRepository] using SQLDelight and SQLite.
 */
class ReportsRepositoryImpl(
    private val database: OmnixDatabase,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
) : ReportsRepository {
    private val queries = database.collectiblesQueries

    override fun getAllReportDefinitions(): Flow<List<ReportDefinitionModel>> {
        return queries.getAllReportDefinitions()
            .asFlow()
            .mapToList(dispatcher)
            .combine(queries.getAllReportTriggerEvents().asFlow().mapToList(dispatcher)) { reports, triggers ->
                val triggersByReport = triggers.filter { it.is_enabled == 1L }.groupBy({ it.report_id }, { it.event_id })
                reports.map { it.toDomainModel(triggersByReport[it.id] ?: emptyList()) }
            }
    }

    override fun getReportDefinitionsByCategory(categoryId: String?): Flow<List<ReportDefinitionModel>> {
        val query =
            if (categoryId == null) {
                queries.getAllReportDefinitions()
            } else {
                queries.getReportDefinitionsByCategory(categoryId)
            }
        return query.asFlow()
            .mapToList(dispatcher)
            .combine(queries.getAllReportTriggerEvents().asFlow().mapToList(dispatcher)) { reports, triggers ->
                val triggersByReport = triggers.filter { it.is_enabled == 1L }.groupBy({ it.report_id }, { it.event_id })
                reports.map { it.toDomainModel(triggersByReport[it.id] ?: emptyList()) }
            }
    }

    override suspend fun getReportDefinitionById(id: String): ReportDefinitionModel? =
        withContext(dispatcher) {
            val report = queries.getReportDefinitionById(id).executeAsOneOrNull() ?: return@withContext null
            val triggers = queries.getReportTriggerEventsByReportId(id).executeAsList()
            report.toDomainModel(triggers)
        }

    override suspend fun getReportDefinitionByCode(code: String): ReportDefinitionModel? =
        withContext(dispatcher) {
            val report = queries.getReportDefinitionByCode(code).executeAsOneOrNull() ?: return@withContext null
            val triggers = queries.getReportTriggerEventsByReportId(report.id).executeAsList()
            report.toDomainModel(triggers)
        }

    override suspend fun getReportDefinitionByName(name: String): ReportDefinitionModel? =
        withContext(dispatcher) {
            val report = queries.getReportDefinitionByName(name).executeAsOneOrNull() ?: return@withContext null
            val triggers = queries.getReportTriggerEventsByReportId(report.id).executeAsList()
            report.toDomainModel(triggers)
        }

    override suspend fun getReportDefinitionByRef(ref: String): ReportDefinitionModel? =
        withContext(dispatcher) {
            val report =
                queries.getReportDefinitionByRef(ref).executeAsOneOrNull()
                    ?: if (ref.equals("INVENTORY_CSV", ignoreCase = true) ||
                        ref.equals("INVENTORY_JSON", ignoreCase = true) ||
                        ref.equals("sys_rep_inventory_csv", ignoreCase = true) ||
                        ref.equals("sys_rep_inventory_json", ignoreCase = true) ||
                        ref.equals("Complete Inventory Spreadsheet (CSV)", ignoreCase = true) ||
                        ref.equals("Complete Inventory Manifest (JSON)", ignoreCase = true)
                    ) {
                        queries.getReportDefinitionById("sys_rep_inventory_manifest").executeAsOneOrNull()
                    } else {
                        null
                    }
                    ?: return@withContext null
            val triggers = queries.getReportTriggerEventsByReportId(report.id).executeAsList()
            report.toDomainModel(triggers)
        }

    override suspend fun saveReportDefinition(report: ReportDefinitionModel) {
        withContext(dispatcher) {
            queries.transaction {
                val effectiveCode =
                    report.code.ifBlank {
                        report.name.uppercase().replace(Regex("[^A-Z0-9]+"), "_").trim('_').ifBlank { report.id }
                    }
                queries.insertReportDefinition(
                    id = report.id,
                    code = effectiveCode,
                    category_id = report.categoryId,
                    name = report.name,
                    description = report.description,
                    report_type = report.reportType.name,
                    execution_mode = report.executionMode.name,
                    target_type = report.targetType.name,
                    target_set_id = report.targetSetId,
                    target_page_set_id = report.targetPageSetId,
                    filter_id = report.filterId ?: report.datasetId,
                    query_override = report.queryOverride,
                    sort_query = report.sortQuery,
                    output_format = report.outputFormat.name,
                    template_content = report.templateContent,
                    parameters_schema =
                        (if (report.parametersSchema.isBlank() || report.parametersSchema == "{}") report.effectiveParametersSchema else report.parametersSchema).ifBlank {
                            "{}"
                        },
                    is_system = if (report.isSystem) 1L else 0L,
                    is_favorite = if (report.isFavorite) 1L else 0L,
                    sort_order = report.sortOrder,
                    trigger_completion_hooks = if (report.triggerCompletionHooks) 1L else 0L,
                    trigger_delay_seconds = report.triggerDelaySeconds.toLong(),
                    allow_plugin_trigger = if (report.allowPluginTrigger) 1L else 0L,
                )
                queries.deleteReportTriggerEventsForReport(report.id)
                for (eventId in report.triggerEvents) {
                    queries.insertReportTriggerEvent(report.id, eventId, 1L)
                }
            }
        }
    }

    override suspend fun deleteReportDefinition(id: String) {
        withContext(dispatcher) {
            queries.transaction {
                queries.deleteReportTriggerEventsForReport(id)
                queries.deleteReportDefinition(id)
            }
        }
    }

    override suspend fun getReportIdsForTriggerEvent(eventId: String): List<String> =
        withContext(dispatcher) {
            queries.getReportIdsForTriggerEvent(eventId).executeAsList()
        }

    override fun getAllTriggerEventsMap(): Flow<Map<String, List<String>>> {
        return queries.getAllReportTriggerEvents()
            .asFlow()
            .mapToList(dispatcher)
            .map { list ->
                list.filter { it.is_enabled == 1L }
                    .groupBy({ it.event_id }, { it.report_id })
            }
    }

    override suspend fun setTriggerEventsForReport(
        reportId: String,
        eventIds: List<String>,
    ) {
        withContext(dispatcher) {
            queries.transaction {
                queries.deleteReportTriggerEventsForReport(reportId)
                for (eventId in eventIds) {
                    queries.insertReportTriggerEvent(reportId, eventId, 1L)
                }
            }
        }
    }

    override suspend fun toggleFavorite(id: String) {
        withContext(dispatcher) {
            val existing = queries.getReportDefinitionById(id).executeAsOneOrNull() ?: return@withContext
            queries.insertReportDefinition(
                id = existing.id,
                code = existing.code,
                category_id = existing.category_id,
                name = existing.name,
                description = existing.description,
                report_type = existing.report_type,
                execution_mode = existing.execution_mode,
                target_type = existing.target_type,
                target_set_id = existing.target_set_id,
                target_page_set_id = existing.target_page_set_id,
                filter_id = existing.filter_id,
                query_override = existing.query_override,
                sort_query = existing.sort_query,
                output_format = existing.output_format,
                template_content = existing.template_content,
                parameters_schema = existing.parameters_schema ?: "{}",
                is_system = existing.is_system,
                is_favorite = if (existing.is_favorite == 1L) 0L else 1L,
                sort_order = existing.sort_order,
                trigger_completion_hooks = existing.trigger_completion_hooks,
                trigger_delay_seconds = existing.trigger_delay_seconds,
                allow_plugin_trigger = existing.allow_plugin_trigger,
            )
        }
    }

    override suspend fun ensureSystemReportsSeeded() {
        withContext(dispatcher) {
            val oldCsv = queries.getReportDefinitionById("sys_rep_inventory_csv").executeAsOneOrNull()
            val oldJson = queries.getReportDefinitionById("sys_rep_inventory_json").executeAsOneOrNull()
            val wasOldFavorite = (oldCsv?.is_favorite == 1L) || (oldJson?.is_favorite == 1L)
            if (oldCsv != null && oldCsv.is_system == 1L) {
                queries.deleteReportDefinition("sys_rep_inventory_csv")
            }
            if (oldJson != null && oldJson.is_system == 1L) {
                queries.deleteReportDefinition("sys_rep_inventory_json")
            }

            val systemReports = BuiltInReports.getAllSystemReports()
            for (report in systemReports) {
                val existing = queries.getReportDefinitionById(report.id).executeAsOneOrNull()
                val isFav =
                    if (report.id == "sys_rep_inventory_manifest" && existing == null && wasOldFavorite) {
                        1L
                    } else {
                        existing?.is_favorite ?: (if (report.isFavorite) 1L else 0L)
                    }
                if (existing == null) {
                    queries.insertReportDefinition(
                        id = report.id,
                        code = report.code,
                        category_id = report.categoryId,
                        name = report.name,
                        description = report.description,
                        report_type = report.reportType.name,
                        execution_mode = report.executionMode.name,
                        target_type = report.targetType.name,
                        target_set_id = report.targetSetId,
                        target_page_set_id = report.targetPageSetId,
                        filter_id = report.filterId ?: report.datasetId,
                        query_override = report.queryOverride,
                        sort_query = report.sortQuery,
                        output_format = report.outputFormat.name,
                        template_content = report.templateContent,
                        parameters_schema = report.effectiveParametersSchema.ifBlank { "{}" },
                        is_system = 1L,
                        is_favorite = isFav,
                        trigger_completion_hooks = if (report.triggerCompletionHooks) 1L else 0L,
                        sort_order = report.sortOrder,
                        trigger_delay_seconds = report.triggerDelaySeconds.toLong(),
                        allow_plugin_trigger = if (report.allowPluginTrigger) 1L else 0L,
                    )
                } else if (existing.is_system == 1L) {
                    val changed =
                        existing.code != report.code ||
                            existing.name != report.name ||
                            existing.description != report.description ||
                            existing.report_type != report.reportType.name ||
                            existing.execution_mode != report.executionMode.name ||
                            existing.target_type != report.targetType.name ||
                            existing.target_set_id != report.targetSetId ||
                            existing.target_page_set_id != report.targetPageSetId ||
                            existing.filter_id != (report.filterId ?: report.datasetId) ||
                            existing.query_override != report.queryOverride ||
                            existing.sort_query != report.sortQuery ||
                            existing.output_format != report.outputFormat.name ||
                            existing.template_content != report.templateContent ||
                            existing.parameters_schema != report.effectiveParametersSchema.ifBlank { "{}" } ||
                            existing.sort_order != report.sortOrder

                    if (changed) {
                        queries.insertReportDefinition(
                            id = report.id,
                            code = report.code,
                            category_id = existing.category_id,
                            name = report.name,
                            description = report.description,
                            report_type = report.reportType.name,
                            execution_mode = report.executionMode.name,
                            target_type = report.targetType.name,
                            target_set_id = report.targetSetId,
                            target_page_set_id = report.targetPageSetId,
                            filter_id = report.filterId ?: report.datasetId,
                            query_override = report.queryOverride,
                            sort_query = report.sortQuery,
                            output_format = report.outputFormat.name,
                            template_content = report.templateContent,
                            parameters_schema = report.effectiveParametersSchema.ifBlank { "{}" },
                            is_system = 1L,
                            is_favorite = existing.is_favorite,
                            trigger_completion_hooks = existing.trigger_completion_hooks,
                            sort_order = report.sortOrder,
                            trigger_delay_seconds = existing.trigger_delay_seconds,
                            allow_plugin_trigger = existing.allow_plugin_trigger,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Maps a SQLDelight [Report_definition_view] database record to a [ReportDefinitionModel].
 *
 * @param triggerEvents Canonical event IDs that automatically trigger execution of this report.
 */
fun Report_definition_view.toDomainModel(triggerEvents: List<String> = emptyList()): ReportDefinitionModel {
    val type =
        try {
            ReportType.valueOf(report_type)
        } catch (_: Exception) {
            ReportType.CUSTOM
        }
    val mode =
        try {
            ReportExecutionMode.valueOf(execution_mode)
        } catch (_: Exception) {
            ReportExecutionMode.SINGLE_FILE
        }
    val target =
        try {
            org.edranor.omnix.feature.reports.domain.ReportTargetType.valueOf(target_type)
        } catch (_: Exception) {
            org.edranor.omnix.feature.reports.domain.ReportTargetType.GLOBAL
        }
    val format =
        try {
            ReportOutputFormat.valueOf(output_format)
        } catch (_: Exception) {
            ReportOutputFormat.HTML
        }

    return ReportDefinitionModel(
        id = id,
        code = code,
        categoryId = category_id,
        categoryName = category_name,
        categoryCode = category_code,
        name = name,
        description = description,
        reportType = type,
        executionMode = mode,
        targetType = target,
        targetSetId = target_set_id,
        targetSetName = target_set_name,
        targetPageSetId = target_page_set_id,
        targetPageSetName = target_page_set_name,
        filterId = filter_id,
        filterName = filter_name,
        datasetId = filter_id,
        datasetName = filter_name,
        queryOverride = query_override,
        sortQuery = sort_query,
        outputFormat = format,
        supportedFormats = org.edranor.omnix.feature.reports.domain.extractSupportedFormats(parameters_schema),
        templateContent = template_content,
        parametersSchema = parameters_schema ?: "{}",
        isSystem = is_system == 1L,
        isFavorite = is_favorite == 1L,
        triggerCompletionHooks = trigger_completion_hooks == 1L,
        triggerEvents = triggerEvents,
        triggerDelaySeconds = trigger_delay_seconds.toInt(),
        allowPluginTrigger = allow_plugin_trigger == 1L,
        sortOrder = sort_order,
        createdAt = created_at,
        updatedAt = updated_at,
    )
}

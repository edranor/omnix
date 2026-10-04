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

package org.edranor.omnix.feature.reports.domain

import kotlinx.coroutines.runBlocking
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import omnix.shared.generated.resources.Res
import org.edranor.omnix.core.events.OmnixEvent

/**
 * Functional category and purpose of a report definition.
 *
 * @property displayName User-facing name describing the report type.
 */
enum class ReportType(val displayName: String) {
    INVENTORY("Inventory & Audit"),
    VALUATION("Valuation & Insurance"),
    FINANCIAL("Financial & ROI"),
    CATALOG("Catalog & Web Showcase"),
    WANTLIST("Want List"),
    PRICE_TREND("Price Trends"),
    PAGE_SET("Digital Exhibit"),
    CUSTOM("Custom"),
}

/**
 * Execution target mode specifying single-file output vs static site generator bundle directory.
 *
 * @property displayName User-facing name describing the execution mode.
 */
enum class ReportExecutionMode(val displayName: String) {
    SINGLE_FILE("Single File"),
    DIRECTORY_BUNDLE("Directory Bundle (SSG)"),
}

/**
 * Data target scope determining where the report data originates.
 *
 * @property displayName User-facing name describing the data target.
 */
enum class ReportTargetType(val displayName: String) {
    GLOBAL("Global / All Items"),
    SET("Specific Set"),
    ALL_SETS("All Sets (Grouped)"),
    PAGE_SET("Digital Exhibit (Page Set)"),
}

/**
 * File format produced by a report execution.
 *
 * @property extension File extension including leading dot.
 * @property mimeType Standard MIME content type.
 */
enum class ReportOutputFormat(val extension: String, val mimeType: String) {
    HTML(".html", "text/html"),
    MARKDOWN(".md", "text/markdown"),
    CSV(".csv", "text/csv"),
    JSON(".json", "application/json"),
    TEXT(".txt", "text/plain"),
}

/**
 * Domain model representing a report definition and template.
 *
 * @property id Unique identifier of the report definition.
 * @property code Unique programmatic identifier for scripting, external plugins, and triggers.
 * @property categoryId Optional category ID the report is scoped to.
 * @property categoryName Display name of the associated category.
 * @property categoryCode Code of the associated category.
 * @property name Human-readable report title.
 * @property description Descriptive summary of what the report generates.
 * @property reportType Functional classification of the report.
 * @property executionMode Whether output is a single file or a directory bundle.
 * @property targetType The structural data scope (GLOBAL, SET, ALL_SETS, PAGE_SET).
 * @property targetSetId Optional reference to a specific collectible set.
 * @property targetSetName Display name of the referenced collectible set.
 * @property targetPageSetId Optional reference to a page set (for digital exhibits).
 * @property targetPageSetName Display name of the referenced page set.
 * @property filterId Optional reference to a saved filter.
 * @property filterName Display name of the referenced filter.
 * @property datasetId Optional legacy reference to a saved dataset filter.
 * @property datasetName Optional legacy display name of the referenced dataset.
 * @property queryOverride Optional custom SQL/filter query override.
 * @property sortQuery Optional default sorting clause for report items.
 * @property outputFormat Target file format produced.
 * @property templateContent Jinja/Pebble template markup.
 * @property parametersSchema JSON schema defining supported configuration parameters.
 * @property isSystem True if this report is a pre-seeded built-in system template.
 * @property isFavorite True if flagged as a user favorite.
 * @property sortOrder Sorting precedence in listings.
 * @property triggerCompletionHooks True if completion lifecycle hooks should fire on execution.
 * @property triggerEvents Canonical event IDs that automatically trigger execution of this report.
 * @property triggerDelaySeconds Quiet period in seconds to wait after changes pause before executing.
 * @property allowPluginTrigger Whether external plugins and scripts are permitted to execute this report.
 * @property createdAt Timestamp when the report was created.
 * @property updatedAt Timestamp when the report was last updated.
 */
data class ReportDefinitionModel(
    val id: String,
    val code: String = "",
    val categoryId: String? = null,
    val categoryName: String? = null,
    val categoryCode: String? = null,
    val name: String,
    val description: String? = null,
    val reportType: ReportType = ReportType.INVENTORY,
    val executionMode: ReportExecutionMode = ReportExecutionMode.SINGLE_FILE,
    val targetType: ReportTargetType = ReportTargetType.GLOBAL,
    val targetSetId: String? = null,
    val targetSetName: String? = null,
    val targetPageSetId: String? = null,
    val targetPageSetName: String? = null,
    val filterId: String? = null,
    val filterName: String? = null,
    val datasetId: String? = filterId,
    val datasetName: String? = filterName,
    val queryOverride: String? = null,
    val sortQuery: String? = null,
    val outputFormat: ReportOutputFormat = ReportOutputFormat.HTML,
    val templateContent: String,
    val parametersSchema: String = "{}",
    val isSystem: Boolean = false,
    val isFavorite: Boolean = false,
    val sortOrder: Long = 0L,
    val triggerCompletionHooks: Boolean = false,
    val triggerEvents: List<String> = emptyList(),
    val triggerDelaySeconds: Int = DEFAULT_TRIGGER_DELAY_SECONDS,
    val allowPluginTrigger: Boolean = true,
    val createdAt: String? = null,
    val updatedAt: String? = null,
)

const val DEFAULT_TRIGGER_DELAY_SECONDS = 2

/**
 * Definition of an event trigger that can automatically execute reports.
 *
 * @property id Canonical identifier for the trigger event.
 * @property name User-facing display title.
 * @property description Descriptive explanation of when this event fires.
 * @property events List of underlying domain event simple class names matching this trigger.
 */
@Serializable
data class TriggerEventDefinition(
    val id: String,
    val name: String,
    val description: String,
    val events: List<String> = emptyList(),
)

/**
 * Registry providing data-driven report trigger event definitions loaded dynamically from composeResources.
 */
object ReportTriggerRegistry {
    private val json = Json { ignoreUnknownKeys = true }
    private var cachedDefinitions: List<TriggerEventDefinition>? = null

    /**
     * Loads and returns all available report trigger event definitions from composeResources.
     */
    fun getAvailableTriggerEvents(): List<TriggerEventDefinition> {
        cachedDefinitions?.let { return it }

        return try {
            val content =
                runBlocking {
                    Res.readBytes("files/automation/report_trigger_events.json").decodeToString()
                }
            val parsed = json.decodeFromString<List<TriggerEventDefinition>>(content)
            cachedDefinitions = parsed
            parsed
        } catch (_: Exception) {
            fallbackDefinitions()
        }
    }

    /**
     * Resolves the definition matching a given trigger event ID, or null if not found.
     */
    fun findById(id: String): TriggerEventDefinition? {
        return getAvailableTriggerEvents().firstOrNull { it.id.equals(id, ignoreCase = true) }
    }

    /**
     * Returns all trigger event IDs matching the specified lifecycle event.
     */
    fun getMatchingEventIds(event: OmnixEvent): List<String> {
        val eventClassName = event::class.simpleName ?: return emptyList()
        return getAvailableTriggerEvents().filter { def ->
            def.events.any { it.equals(eventClassName, ignoreCase = true) }
        }.map { it.id }
    }

    private fun fallbackDefinitions(): List<TriggerEventDefinition> =
        listOf(
            TriggerEventDefinition(
                id = "CATALOG_CHANGED",
                name = "Catalog Item Created / Updated",
                description = "Fires when catalog reference items are created, imported, or edited.",
                events = listOf("ItemImported", "ItemUpdated"),
            ),
            TriggerEventDefinition(
                id = "INVENTORY_CHANGED",
                name = "Inventory Item Added / Changed / Removed",
                description = "Fires when items are acquired, disposed of, location moved, or status changed.",
                events =
                    listOf(
                        "InventoryItemAcquired",
                        "InventoryStatusChanged",
                        "InventoryItemDisposed",
                        "ItemLocationChanged",
                    ),
            ),
            TriggerEventDefinition(
                id = "IMPORT_COMPLETED",
                name = "Bulk Import Completed",
                description = "Fires when a batch import of items or catalog data finishes.",
                events = listOf("ImportBatchCompleted"),
            ),
            TriggerEventDefinition(
                id = "IMAGES_CHANGED",
                name = "Images Added / Changed",
                description = "Fires when item images are added, replaced, or bulk matched.",
                events = listOf("ImageChanged", "BulkImagesImported"),
            ),
            TriggerEventDefinition(
                id = "BACKUP_COMPLETED",
                name = "Database Backup Completed",
                description = "Fires when a database backup snapshot is created.",
                events = listOf("DatabaseBackupCompleted"),
            ),
        )
}

/**
 * Standard triggerable lifecycle events for automated report generation.
 */
object ReportTriggerEvents {
    val CATALOG_CHANGED: TriggerEventDefinition
        get() =
            ReportTriggerRegistry.findById("CATALOG_CHANGED")
                ?: TriggerEventDefinition("CATALOG_CHANGED", "Catalog Item Created / Updated", "")

    val INVENTORY_CHANGED: TriggerEventDefinition
        get() =
            ReportTriggerRegistry.findById("INVENTORY_CHANGED")
                ?: TriggerEventDefinition("INVENTORY_CHANGED", "Inventory Item Added / Changed / Removed", "")

    val IMPORT_COMPLETED: TriggerEventDefinition
        get() =
            ReportTriggerRegistry.findById("IMPORT_COMPLETED")
                ?: TriggerEventDefinition("IMPORT_COMPLETED", "Bulk Import Completed", "")

    val IMAGES_CHANGED: TriggerEventDefinition
        get() =
            ReportTriggerRegistry.findById("IMAGES_CHANGED")
                ?: TriggerEventDefinition("IMAGES_CHANGED", "Images Added / Changed", "")

    val BACKUP_COMPLETED: TriggerEventDefinition
        get() =
            ReportTriggerRegistry.findById("BACKUP_COMPLETED")
                ?: TriggerEventDefinition("BACKUP_COMPLETED", "Database Backup Completed", "")

    val ALL: List<TriggerEventDefinition>
        get() = ReportTriggerRegistry.getAvailableTriggerEvents()

    /** Finds a trigger event definition by its unique identifier. */
    fun findById(id: String): TriggerEventDefinition? = ReportTriggerRegistry.findById(id)

    /** Returns all trigger event IDs matching the specified lifecycle event. */
    fun getMatchingEventIds(event: OmnixEvent): List<String> = ReportTriggerRegistry.getMatchingEventIds(event)
}

/**
 * Result data representing a completed report execution.
 *
 * @property report The report definition that was executed.
 * @property renderedContent Rendered text/markup output.
 * @property outputFormat File format of the rendered output.
 * @property executionMode Execution mode employed.
 * @property generatedFilePath File path if written to disk (for SINGLE_FILE mode).
 * @property generatedDirectoryPath Directory path if written to disk (for DIRECTORY_BUNDLE mode).
 * @property itemCount Number of items processed into this report.
 * @property generatedAt Human-readable timestamp string when generation completed.
 */
data class ReportExecutionResult(
    val report: ReportDefinitionModel,
    val renderedContent: String,
    val outputFormat: ReportOutputFormat,
    val executionMode: ReportExecutionMode,
    val generatedFilePath: String?,
    val generatedDirectoryPath: String?,
    val itemCount: Int,
    val generatedAt: String,
)

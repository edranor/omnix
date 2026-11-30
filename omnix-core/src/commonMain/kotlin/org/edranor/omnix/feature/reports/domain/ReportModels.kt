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
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import org.edranor.omnix.core.events.OmnixEvent
import org.edranor.omnix.core.resources.BundledResources
import org.edranor.omnix.core.serialization.AppJson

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
 * Functional category grouping related report output formats.
 *
 * @property displayName Human-readable group label.
 * @property iconDescription Accessibility / tooltip context for the category.
 */
enum class ReportFormatCategory(val displayName: String, val iconDescription: String) {
    DOCUMENT_PRINT("Document & Print", "High-fidelity documents for viewing, printing, and publication"),
    DATA_INTERCHANGE("Data & Interchange", "Tabular and structured raw data exports for external tools"),
    PLUGIN_EXPORTER("Plugin Exporters", "Dynamic external plugins and scripts producing custom formats"),
}

/**
 * File format produced by a report execution.
 *
 * @property extension File extension including leading dot.
 * @property mimeType Standard MIME content type.
 * @property displayName Human-readable label.
 * @property description Purpose and intended usage of this format.
 * @property category The curated category grouping this format.
 */
enum class ReportOutputFormat(
    val extension: String,
    val mimeType: String,
    val displayName: String,
    val description: String,
    val category: ReportFormatCategory,
) {
    PDF(
        extension = ".pdf",
        mimeType = "application/pdf",
        displayName = "PDF Document",
        description = "Vector-paginated document with borders, headers, and print layout",
        category = ReportFormatCategory.DOCUMENT_PRINT,
    ),
    HTML(
        extension = ".html",
        mimeType = "text/html",
        displayName = "Standalone HTML",
        description = "Responsive self-contained document with styles and search",
        category = ReportFormatCategory.DOCUMENT_PRINT,
    ),
    MARKDOWN(
        extension = ".md",
        mimeType = "text/markdown",
        displayName = "Markdown",
        description = "GitHub-flavored markdown for wikis, docs, and notes",
        category = ReportFormatCategory.DOCUMENT_PRINT,
    ),
    CSV(
        extension = ".csv",
        mimeType = "text/csv",
        displayName = "CSV Spreadsheet",
        description = "Comma-separated tabular export for Excel, Calc, and Numbers",
        category = ReportFormatCategory.DATA_INTERCHANGE,
    ),
    JSON(
        extension = ".json",
        mimeType = "application/json",
        displayName = "JSON Data",
        description = "Structured JSON data with metrics, tables, and attributes",
        category = ReportFormatCategory.DATA_INTERCHANGE,
    ),
    TEXT(
        extension = ".txt",
        mimeType = "text/plain",
        displayName = "Plain Text",
        description = "Clean monospace text layout for terminals and logs",
        category = ReportFormatCategory.DATA_INTERCHANGE,
    ),
    PLUGIN(
        extension = ".tsx",
        mimeType = "application/octet-stream",
        displayName = "Plugin Exporter",
        description = "Custom export format generated by an external plugin or script",
        category = ReportFormatCategory.PLUGIN_EXPORTER,
    ),
}

/**
 * Unified descriptor representing a selectable report output format,
 * either a core built-in format or an external plugin exporter.
 *
 * @property id Unique format key (e.g. "HTML", "PDF", "PLUGIN:builtin_react_exporter").
 * @property displayName Human-readable label for menus and checklists.
 * @property extension File extension including leading dot.
 * @property description Explanatory tooltip or helper text.
 * @property category Format classification category.
 * @property coreFormat Non-null if this is a built-in core format.
 * @property pluginTool Non-null if this format is supplied by an external plugin.
 */
data class ReportFormatDescriptor(
    val id: String,
    val displayName: String,
    val extension: String,
    val description: String,
    val category: ReportFormatCategory,
    val coreFormat: ReportOutputFormat? = null,
    val pluginTool: org.edranor.omnix.core.domain.tools.CustomTool? = null,
) {
    val isPlugin: Boolean get() = pluginTool != null
    val pluginId: String? get() = pluginTool?.id

    companion object {
        const val PLUGIN_PREFIX = "PLUGIN:"

        /** Creates a format descriptor from a built-in core format. */
        fun fromCore(format: ReportOutputFormat): ReportFormatDescriptor =
            ReportFormatDescriptor(
                id = format.name,
                displayName = format.displayName,
                extension = format.extension,
                description = format.description,
                category = format.category,
                coreFormat = format,
            )

        /** Creates a format descriptor from an external plugin custom tool. */
        fun fromPlugin(tool: org.edranor.omnix.core.domain.tools.CustomTool): ReportFormatDescriptor {
            val ext =
                tool.outputExtension?.let { if (it.startsWith(".")) it else ".$it" }
                    ?: ReportOutputFormat.PLUGIN.extension
            return ReportFormatDescriptor(
                id = "$PLUGIN_PREFIX${tool.id}",
                displayName = tool.name,
                extension = ext,
                description = "Export via ${tool.name} plugin",
                category = ReportFormatCategory.PLUGIN_EXPORTER,
                pluginTool = tool,
            )
        }

        /** Builds all available descriptors from core formats and active plugin tools. */
        fun buildAllAvailable(availableTools: List<org.edranor.omnix.core.domain.tools.CustomTool>): List<ReportFormatDescriptor> {
            val core =
                ReportOutputFormat.entries
                    .filter { it != ReportOutputFormat.PLUGIN }
                    .map { fromCore(it) }
            val plugins =
                availableTools
                    .filter { it.isReportExporter }
                    .map { fromPlugin(it) }
            return core + plugins
        }
    }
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
 * @property supportedFormats Curated list of output formats supported by this report definition.
 * @property templateContent Omnix DSL (ODSL) script markup.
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
    val supportedFormats: List<ReportOutputFormat> = emptyList(),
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
) {
    /**
     * Curated list of formats supported by this report definition.
     * Returns explicitly configured formats if present, otherwise defaults to [outputFormat].
     */
    val effectiveSupportedFormats: List<ReportOutputFormat>
        get() =
            if (supportedFormats.isNotEmpty()) {
                if (outputFormat !in supportedFormats) listOf(outputFormat) + supportedFormats else supportedFormats
            } else {
                listOf(outputFormat)
            }

    /**
     * Curated list of raw format keys (both core formats and plugin IDs) supported by this report definition.
     */
    val supportedFormatKeys: List<String>
        get() {
            val keys = extractSupportedFormatKeys(parametersSchema).filter { it != ReportOutputFormat.PLUGIN.name }
            return keys.ifEmpty {
                if (outputFormat == ReportOutputFormat.PLUGIN) emptyList() else listOf(outputFormat.name)
            }
        }

    /**
     * Resolves curated format descriptors using the list of available exporter plugins.
     */
    fun resolveEffectiveFormatDescriptors(
        availablePlugins: List<org.edranor.omnix.core.domain.tools.CustomTool>,
    ): List<ReportFormatDescriptor> {
        val allAvailable = ReportFormatDescriptor.buildAllAvailable(availablePlugins)
        val configuredKeys =
            extractSupportedFormatKeys(parametersSchema)
                .filter { it != ReportOutputFormat.PLUGIN.name }
        val defaultDesc =
            if (outputFormat == ReportOutputFormat.PLUGIN) {
                configuredKeys.firstNotNullOfOrNull { key ->
                    allAvailable.find { it.id == key || it.pluginId == key || "${ReportFormatDescriptor.PLUGIN_PREFIX}${it.pluginId}" == key }
                } ?: allAvailable.firstOrNull { it.isPlugin }
                    ?: allAvailable.firstOrNull()
            } else {
                allAvailable.firstOrNull { it.coreFormat == outputFormat } ?: allAvailable.firstOrNull()
            }

        return if (configuredKeys.isNotEmpty()) {
            val matched =
                allAvailable.filter { desc ->
                    desc.id in configuredKeys ||
                        (desc.pluginId != null && (desc.pluginId in configuredKeys || "${ReportFormatDescriptor.PLUGIN_PREFIX}${desc.pluginId}" in configuredKeys))
                }
            if (matched.isNotEmpty()) {
                if (defaultDesc != null) {
                    listOf(defaultDesc) + (matched.filter { it.id != defaultDesc.id })
                } else {
                    matched
                }
            } else {
                listOfNotNull(defaultDesc)
            }
        } else {
            listOfNotNull(defaultDesc)
        }
    }

    /**
     * Effective parameters schema with curated supported formats encoded.
     */
    val effectiveParametersSchema: String
        get() {
            val existingKeys = extractSupportedFormatKeys(parametersSchema).filter { it != ReportOutputFormat.PLUGIN.name }
            return if (existingKeys.isNotEmpty()) {
                parametersSchema
            } else if (supportedFormats.isNotEmpty()) {
                injectSupportedFormats(parametersSchema, effectiveSupportedFormats)
            } else {
                parametersSchema.ifBlank { "{}" }
            }
        }
}

/**
 * Extracts raw format keys (core format names and plugin IDs) from parameters schema JSON.
 */
fun extractSupportedFormatKeys(schemaJson: String?): List<String> {
    if (schemaJson.isNullOrBlank() || schemaJson == "{}") return emptyList()
    return try {
        val elem = AppJson.parseToJsonElement(schemaJson) as? JsonObject ?: return emptyList()
        val formatsArray = elem["supported_formats"] as? JsonArray ?: return emptyList()
        formatsArray.mapNotNull { (it as? JsonPrimitive)?.content }
    } catch (_: Exception) {
        emptyList()
    }
}

/**
 * Injects raw format keys (core format names and plugin IDs) into parameters schema JSON without overwriting existing parameters.
 */
fun injectSupportedFormatKeys(
    schemaJson: String?,
    formatKeys: Collection<String>,
): String {
    val baseObj =
        try {
            if (!schemaJson.isNullOrBlank() && schemaJson != "{}") {
                (AppJson.parseToJsonElement(schemaJson) as? JsonObject) ?: JsonObject(emptyMap())
            } else {
                JsonObject(emptyMap())
            }
        } catch (_: Exception) {
            JsonObject(emptyMap())
        }
    val mutable = baseObj.toMutableMap()
    if (formatKeys.isNotEmpty()) {
        mutable["supported_formats"] = JsonArray(formatKeys.distinct().map { JsonPrimitive(it) })
    } else {
        mutable.remove("supported_formats")
    }
    return JsonObject(mutable).toString()
}

/**
 * Extracts curated supported formats from parameters schema JSON.
 */
fun extractSupportedFormats(schemaJson: String?): List<ReportOutputFormat> {
    return extractSupportedFormatKeys(schemaJson).mapNotNull { formatStr ->
        try {
            ReportOutputFormat.valueOf(formatStr)
        } catch (_: Exception) {
            null
        }
    }
}

/**
 * Injects curated supported formats into parameters schema JSON without overwriting existing parameters.
 */
fun injectSupportedFormats(
    schemaJson: String?,
    formats: List<ReportOutputFormat>,
): String {
    val nonPluginFormats = formats.filter { it != ReportOutputFormat.PLUGIN }.map { it.name }
    return injectSupportedFormatKeys(schemaJson, nonPluginFormats)
}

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
    private val json = AppJson
    private var cachedDefinitions: List<TriggerEventDefinition>? = null

    /**
     * Loads and returns all available report trigger event definitions from composeResources.
     */
    fun getAvailableTriggerEvents(): List<TriggerEventDefinition> {
        cachedDefinitions?.let { return it }

        return try {
            val content =
                runBlocking {
                    BundledResources.readBytes("files/automation/report_trigger_events.json").decodeToString()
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

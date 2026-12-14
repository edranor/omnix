package org.edranor.omnix.core.domain.tools

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNames
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

/**
 * Represents the execution classification of a user-defined custom tool.
 */
@Serializable
enum class CustomToolType {
    /** Launch a local executable desktop application with formatted arguments. */
    LOCAL_APP,

    /** Open an external web browser URL with encoded template parameters. */
    WEB_URL,

    /** Execute an external command-line plugin via JSON IPC. */
    LOCAL_PLUGIN,
}

/**
 * Defines the lifecycle hook or trigger point that invokes a [CustomTool].
 */
@Serializable
enum class ToolHook {
    /** Manually triggered by the user via context menu or toolbar action. */
    MANUAL,

    /** Automatically triggered when an image is added, updated, or bulk imported. */
    ON_IMAGE_CHANGED,

    /** Automatically triggered when a new catalog reference item is created or imported. */
    ON_ITEM_IMPORTED,

    /** Automatically triggered when a catalog reference item is modified. */
    ON_ITEM_UPDATED,

    /** Automatically triggered when a report or SSG website bundle completes generation. */
    ON_REPORT_COMPLETED,

    /** Automatically triggered when a database backup snapshot is created. */
    ON_BACKUP_COMPLETED,

    /** Invoked as an external report output format exporter plugin. */
    REPORT_EXPORTER,

    /** Invoked to extract catalog valuation baselines from a catalog page image via CLI IPC. */
    BASELINE_EXTRACTOR,

    /** Invoked to preprocess auction/marketplace files into an Omnix Market Comps (OMC) JSON feed via CLI IPC. */
    OMC_EXTRACTOR,
}

/**
 * Declarative input field specification for standalone or preprocessor plugins launched from
 * **Settings > Tools** via JSON stdin/stdout IPC.
 *
 * @property key JSON field name written into the stdin request payload.
 * @property label Human-readable label rendered in the plugin runner dialog.
 * @property type Input widget type: `"file"`, `"output_file"`, `"directory"`, `"text"`, or `"boolean"`.
 * @property required Whether a non-blank value is required before launching the plugin.
 * @property defaultValue Optional initial value pre-filled in the dialog.
 * @property placeholder Optional hint text shown in empty text fields.
 * @property suggestFromKey Optional key of another input field whose chosen path seeds a default path for this field.
 * @property suggestExtension Optional file extension (e.g. `".omc.json"`) used when auto-suggesting an output file path.
 */
@Serializable
data class PluginInputField(
    val key: String,
    val label: String,
    val type: String = TYPE_TEXT,
    val required: Boolean = true,
    val defaultValue: String? = null,
    val placeholder: String? = null,
    val suggestFromKey: String? = null,
    val suggestExtension: String? = null,
) {
    companion object {
        const val TYPE_FILE: String = "file"
        const val TYPE_OUTPUT_FILE: String = "output_file"
        const val TYPE_DIRECTORY: String = "directory"
        const val TYPE_TEXT: String = "text"
        const val TYPE_BOOLEAN: String = "boolean"
    }
}

/**
 * Data model representing a user-defined custom tool or integration action.
 *
 * @property id Unique identifier for the custom tool.
 * @property name User-facing display name of the tool.
 * @property type The execution type specifying whether this tool is an app, web URL, or plugin.
 * @property path Path to the executable binary or base URL.
 * @property arguments Command-line argument template or URL query parameters with placeholders.
 * @property showInRowMenu Whether this tool appears in the context menu of catalog data rows.
 * @property showInTableContext Whether this tool appears in the top-level table/list action menu.
 * @property showInDetailContext Whether this tool appears in the item detail extension menu.
 * @property hook The lifecycle trigger hook associated with this tool.
 * @property outputExtension Optional file extension (e.g. ".tsx") if this tool acts as a report exporter.
 * @property inputFields Optional declarative input schema for standalone/preprocessor plugin execution.
 * @property categories Optional list of category codes/names this tool applies to (empty = all categories).
 * @property shortcut Optional keyboard shortcut string (e.g. "Alt+B", "Ctrl+Shift+G", "F8") to trigger this tool.
 */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
data class CustomTool(
    val id: String,
    val name: String,
    val type: CustomToolType,
    val path: String,
    val arguments: String,
    @JsonNames("showInRowContext")
    val showInRowMenu: Boolean = true,
    @JsonNames("showInTableMenu", "showInTableListContext")
    val showInTableContext: Boolean = false,
    @JsonNames("showInDetailsMenu", "showInDetailMenu")
    val showInDetailContext: Boolean = true,
    val hook: ToolHook = ToolHook.MANUAL,
    val outputExtension: String? = null,
    val inputFields: List<PluginInputField> = emptyList(),
    val categories: List<String> = emptyList(),
    val shortcut: String? = null,
) {
    /** Alias for [showInRowMenu] matching row context terminology. */
    val showInRowContext: Boolean get() = showInRowMenu

    /** True if this tool serves as a report format exporter plugin. */
    val isReportExporter: Boolean get() = hook == ToolHook.REPORT_EXPORTER || !outputExtension.isNullOrBlank()

    /** True if this tool serves as a catalog page baseline extractor plugin. */
    val isBaselineExtractor: Boolean get() = hook == ToolHook.BASELINE_EXTRACTOR

    /** True if this tool serves as an Omnix Market Comps (OMC) preprocessor/extractor plugin. */
    val isOmcExtractor: Boolean get() = hook == ToolHook.OMC_EXTRACTOR

    /** True if this plugin can be launched directly from Settings > Tools as a standalone preprocessor. */
    val isStandaloneRunnable: Boolean
        get() = type == CustomToolType.LOCAL_PLUGIN && (hook == ToolHook.OMC_EXTRACTOR || inputFields.isNotEmpty())

    /** True if this tool operates on catalog/inventory items and can appear in item or table context menus. */
    val supportsItemContext: Boolean
        get() = hook != ToolHook.OMC_EXTRACTOR && hook != ToolHook.REPORT_EXPORTER && hook != ToolHook.BASELINE_EXTRACTOR

    /**
     * Returns true when this tool applies to the given category identifier, code, or name.
     * Tools with an empty [categories] list apply to all categories.
     */
    fun appliesToCategory(vararg categoryHints: String?): Boolean {
        if (categories.isEmpty()) return true
        val normalizedHints =
            categoryHints
                .filterNotNull()
                .map { it.trim().lowercase().removePrefix("cat_") }
                .filter { it.isNotEmpty() }
        if (normalizedHints.isEmpty()) return true
        return categories.any { allowed ->
            val token = allowed.trim().lowercase().removePrefix("cat_")
            val normToken = token.removeSuffix("s")
            token.isNotEmpty() &&
                normalizedHints.any { hint ->
                    hint == token ||
                        hint.removeSuffix("s") == normToken ||
                        (normToken.length >= 3 && hint.contains(normToken))
                }
        }
    }

    companion object {
        /**
         * Factory method creating a default template [CustomTool] instance with a new UUID.
         *
         * @return A newly initialized [CustomTool] instance.
         */
        @OptIn(ExperimentalUuidApi::class)
        fun createNew(): CustomTool {
            return CustomTool(
                id = Uuid.random().toString(),
                name = "New Tool",
                type = CustomToolType.WEB_URL,
                path = "https://www.google.com/search",
                arguments = "?q={title}",
                showInRowMenu = true,
                showInTableContext = false,
                showInDetailContext = true,
            )
        }
    }
}

/**
 * Structured response returned from executing a custom script plugin on items.
 *
 * @property success Indicates whether the tool execution completed successfully.
 * @property action The action to perform on completion (e.g. "UPDATE_ITEM", "UPDATE_ITEMS").
 * @property updates Single item field updates map.
 * @property bulkUpdates Mapping of item IDs to their corresponding field update dictionaries.
 * @property displayMessage User-facing notification or summary message.
 * @property errorMessage Error diagnostics if the plugin failed.
 * @property triggerReports Optional report IDs to trigger and run upon completion of the plugin.
 * @property reportParameters Optional parameters applied globally to triggered reports.
 * @property queryImageBase64 Base64-encoded thumbnail data URI of query image for visual search.
 * @property phash 64-bit DCT perceptual hash.
 * @property dhash 64-bit gradient difference hash.
 * @property queryPhashes Optional list of 64-bit perceptual hashes across candidate crops and orientations.
 * @property queryDhashes Optional list of 64-bit gradient difference hashes across candidate crops and orientations.
 * @property aspectRatio Width-to-height aspect ratio of query image.
 * @property colorHistBase64 Base64-encoded 256-byte HSV color histogram of the query image.
 * @property orbDescriptorsBase64 Base64-encoded ORB binary descriptors of the query image.
 * @property orbKeypointCount Total number of ORB keypoints detected on the query image.
 * @property cartouchePhash 64-bit perceptual hash of bottom value tablet / cartouche margin.
 * @property cartoucheDhash 64-bit gradient hash of top country / header margin.
 * @property queryText Detected OCR text / denomination tokens from query image.
 * @property aiIdentification Philatelic stamp identification data from Gemini AI.
 */
@Serializable
data class PluginResponse(
    val success: Boolean? = null,
    val action: String? = null,
    val updates: Map<String, String>? = null,
    val bulkUpdates: Map<String, Map<String, String>>? = null,
    val displayMessage: String? = null,
    val errorMessage: String? = null,
    @OptIn(ExperimentalSerializationApi::class)
    @JsonNames("trigger_reports", "triggerReports")
    val triggerReports: List<JsonElement>? = null,
    @OptIn(ExperimentalSerializationApi::class)
    @JsonNames("report_parameters", "reportParameters")
    val reportParameters: Map<String, JsonElement>? = null,
    @OptIn(ExperimentalSerializationApi::class)
    @JsonNames("query_image_base64", "queryImageBase64")
    val queryImageBase64: String? = null,
    val phash: Long? = null,
    val dhash: Long? = null,
    @OptIn(ExperimentalSerializationApi::class)
    @JsonNames("query_phashes", "queryPhashes")
    val queryPhashes: List<Long>? = null,
    @OptIn(ExperimentalSerializationApi::class)
    @JsonNames("query_dhashes", "queryDhashes")
    val queryDhashes: List<Long>? = null,
    @OptIn(ExperimentalSerializationApi::class)
    @JsonNames("aspect_ratio", "aspectRatio")
    val aspectRatio: Double? = null,
    @OptIn(ExperimentalSerializationApi::class)
    @JsonNames("color_hist_base64", "colorHistBase64")
    val colorHistBase64: String? = null,
    @OptIn(ExperimentalSerializationApi::class)
    @JsonNames("orb_descriptors_base64", "orbDescriptorsBase64")
    val orbDescriptorsBase64: String? = null,
    @OptIn(ExperimentalSerializationApi::class)
    @JsonNames("orb_keypoint_count", "orbKeypointCount")
    val orbKeypointCount: Int? = null,
    @OptIn(ExperimentalSerializationApi::class)
    @JsonNames("cartouche_phash", "cartouchePhash")
    val cartouchePhash: Long? = null,
    @OptIn(ExperimentalSerializationApi::class)
    @JsonNames("cartouche_dhash", "cartoucheDhash")
    val cartoucheDhash: Long? = null,
    @OptIn(ExperimentalSerializationApi::class)
    @JsonNames("query_text", "queryText")
    val queryText: String? = null,
    @OptIn(ExperimentalSerializationApi::class)
    @JsonNames("ai_identification", "aiIdentification")
    val aiIdentification: AiIdentificationData? = null,
)

/**
 * Detailed philatelic identification returned by Google Gemini Vision AI.
 *
 * @property country Country or postal authority of issue.
 * @property year Issue year.
 * @property denomination Denomination and currency.
 * @property series Stamp issue or series name.
 * @property catalogNumber Recognized catalog identifier(s) (Stanley Gibbons, Scott, Michel).
 * @property color Color description.
 * @property description Visual artwork and portrait description.
 * @property notes Historical, variety, perforation, and watermark notes.
 * @property confidence Confidence rating (HIGH, MEDIUM, or LOW).
 * @property rawResponse Full raw output from Gemini.
 */
@Serializable
data class AiIdentificationData(
    val country: String? = null,
    val year: String? = null,
    val denomination: String? = null,
    val series: String? = null,
    @OptIn(ExperimentalSerializationApi::class)
    @JsonNames("catalog_number", "catalogNumber")
    val catalogNumber: String? = null,
    val color: String? = null,
    val description: String? = null,
    val notes: String? = null,
    val confidence: String? = null,
    @OptIn(ExperimentalSerializationApi::class)
    @JsonNames("raw_response", "rawResponse")
    val rawResponse: String? = null,
)

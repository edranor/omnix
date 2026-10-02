package org.edranor.omnix.feature.catalog.domain

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.edranor.omnix.core.domain.tools.CustomTool
import org.edranor.omnix.core.domain.tools.CustomToolType
import org.edranor.omnix.core.domain.tools.PluginResponse
import org.edranor.omnix.core.utils.ExternalToolsLauncher
import org.edranor.omnix.core.utils.tokenizeCommandLine
import org.edranor.omnix.core.utils.urlEncode

/**
 * Executes custom user-defined tools (web URLs, local applications, or local JSON plugin scripts)
 * against catalog reference items.
 *
 * @param launcher Helper to spawn external processes, open browsers, or communicate via stdin/stdout.
 * @param settingsRepository Optional settings repository for retrieving custom plugins directory.
 */
open class ToolExecutor(
    private val launcher: ExternalToolsLauncher,
    private val settingsRepository: org.edranor.omnix.domain.repository.SettingsRepository? = null,
) {
    private val json = Json { ignoreUnknownKeys = true }

    private fun getPluginsWorkingDir(): String? {
        return settingsRepository?.pluginsLocation?.value?.ifBlank { null }
    }

    /**
     * Executes a tool for a single reference item, replacing placeholders with item attribute values.
     *
     * @param tool The custom tool to execute.
     * @param item The target reference item.
     * @return [PluginResponse] if the tool is a plugin that returns JSON output; null otherwise.
     */
    open suspend fun execute(
        tool: CustomTool,
        item: ReferenceItemModel,
    ): PluginResponse? {
        val isWebUrl = tool.type == CustomToolType.WEB_URL
        val substitutedPath = substitutePlaceholders(tool.path, item, isWebUrl)
        val substitutedArgs = substitutePlaceholders(tool.arguments, item, isWebUrl)

        return withContext(Dispatchers.Default) {
            when (tool.type) {
                CustomToolType.WEB_URL -> {
                    val fullUrl = buildUrl(substitutedPath, substitutedArgs)
                    launcher.launchUrl(fullUrl)
                    null
                }
                CustomToolType.LOCAL_APP -> {
                    val argsList = parseArguments(substitutedArgs)
                    launcher.launchCommand(substitutedPath, argsList)
                    null
                }
                CustomToolType.LOCAL_PLUGIN -> {
                    val argsList = parseArguments(substitutedArgs)
                    val inputJson = json.encodeToString(item)
                    val outputJson = launcher.executePlugin(substitutedPath, argsList, inputJson, getPluginsWorkingDir())
                    parsePluginResponse(outputJson)
                }
            }
        }
    }

    /**
     * Executes a plugin tool across multiple reference items in bulk.
     *
     * @param tool The plugin tool to execute.
     * @param items List of target reference items passed to the plugin via stdin.
     * @return [PluginResponse] returned from the plugin execution, or null if tool is not a plugin.
     */
    suspend fun executeBulk(
        tool: CustomTool,
        items: List<ReferenceItemModel>,
    ): PluginResponse? {
        return withContext(Dispatchers.Default) {
            when (tool.type) {
                CustomToolType.LOCAL_PLUGIN -> {
                    val argsList = parseArguments(tool.arguments)
                    val inputJson = json.encodeToString(items)
                    val outputJson = launcher.executePlugin(tool.path, argsList, inputJson, getPluginsWorkingDir())
                    parsePluginResponse(outputJson)
                }
                else -> null
            }
        }
    }

    private fun substitutePlaceholders(
        text: String,
        item: ReferenceItemModel,
        urlEncodeValues: Boolean,
    ): String {
        var result = text

        fun processValue(value: String): String {
            return if (urlEncodeValues) urlEncode(value) else value
        }

        // Base reference_item
        result = result.replace("{reference_item.id}", processValue(item.id))
        result = result.replace("{reference_item.title}", processValue(item.title))
        result = result.replace("{reference_item.catalog_code}", processValue(item.catalogCode ?: ""))
        result = result.replace("{reference_item.issue_year}", processValue(item.issueYear?.toString() ?: ""))
        result = result.replace("{reference_item.issue_date}", processValue(item.issueDate ?: ""))
        result = result.replace("{reference_item.face_value}", processValue(item.faceValue ?: ""))

        // country
        result = result.replace("{country.id}", processValue(item.countryId?.value ?: ""))
        result = result.replace("{country.code}", processValue(item.countryCode ?: ""))
        result = result.replace("{country.name}", processValue(item.countryName ?: ""))
        result = result.replace("{country.short_name}", processValue(item.countryShortName ?: ""))
        // Retain display_country for backwards compatibility/convenience
        result = result.replace("{country.display_name}", processValue(item.displayCountry ?: item.countryId?.value ?: ""))

        // category
        result = result.replace("{category.id}", processValue(item.categoryId?.value ?: ""))
        result = result.replace("{category.code}", processValue(item.categoryCode ?: ""))
        result = result.replace("{category.name}", processValue(item.categoryName ?: ""))

        // denomination
        result = result.replace("{denomination.id}", processValue(item.denominationId?.value ?: ""))
        result = result.replace("{denomination.name}", processValue(item.denominationName ?: ""))
        result = result.replace("{denomination.symbol}", processValue(item.denominationSymbol ?: ""))
        result = result.replace("{denomination.display_name}", processValue(item.displayDenominationName ?: ""))

        // data_source
        result = result.replace("{data_source.id}", processValue(item.dataSourceId?.value ?: ""))
        result = result.replace("{data_source.ref}", processValue(item.dataSourceItemId ?: ""))
        result = result.replace("{data_source.item_id}", processValue(item.dataSourceItemId ?: ""))
        result = result.replace("{data_source_item_id}", processValue(item.dataSourceItemId ?: ""))
        result = result.replace("{data_source.code}", processValue(item.dataSourceCode ?: ""))
        result = result.replace("{data_source.name}", processValue(item.dataSource ?: ""))

        // publisher (catalog)
        result = result.replace("{publisher.code}", processValue(item.defaultCatalogName ?: ""))
        result = result.replace("{publisher.name}", processValue(item.defaultCatalogFullName ?: ""))

        val placeholderRegex = "\\{reference_item\\.details\\.([^}]+)\\}".toRegex()
        result =
            placeholderRegex.replace(result) { matchResult ->
                val key = matchResult.groupValues[1]
                val value = item.details[key] ?: ""
                processValue(value)
            }

        return result
    }

    private fun buildUrl(
        base: String,
        args: String,
    ): String {
        val cleanBase = base.trim()
        val trimmedArgs = args.trim()
        val fullUrl =
            if (trimmedArgs.isNotBlank()) {
                val separator = if (cleanBase.contains("?")) "&" else "?"
                val cleanArgs = if (trimmedArgs.startsWith("?")) trimmedArgs.substring(1) else trimmedArgs
                "$cleanBase$separator$cleanArgs"
            } else {
                cleanBase
            }
        return fullUrl
            .replace(" ", "%20")
            .replace("{", "%7B")
            .replace("}", "%7D")
    }

    private fun parseArguments(argsString: String): List<String> {
        return tokenizeCommandLine(argsString)
    }

    internal fun parsePluginResponse(outputJson: String?): PluginResponse {
        if (outputJson == null) {
            return PluginResponse(
                success = false,
                errorMessage = "Plugin returned no output.",
            )
        }

        val trimmed = outputJson.trim()
        if (trimmed.isEmpty()) {
            return PluginResponse(
                success = false,
                errorMessage = "Plugin returned no output.",
            )
        }

        try {
            return json.decodeFromString<PluginResponse>(trimmed)
        } catch (_: Exception) {
            val candidate = extractJsonPayload(trimmed)
            if (candidate != null) {
                try {
                    return json.decodeFromString<PluginResponse>(candidate)
                } catch (_: Exception) {
                    // Fall through
                }
            }
            return PluginResponse(
                success = false,
                errorMessage = "Plugin output invalid JSON:\n$outputJson",
            )
        }
    }

    private fun extractJsonPayload(text: String): String? {
        val marker = "{\"success\""
        val startIdx = text.lastIndexOf(marker).let { if (it >= 0) it else text.indexOf("{") }
        val endIdx = text.lastIndexOf("}")
        return if (startIdx in 0..<endIdx) {
            text.substring(startIdx, endIdx + 1)
        } else {
            null
        }
    }
}

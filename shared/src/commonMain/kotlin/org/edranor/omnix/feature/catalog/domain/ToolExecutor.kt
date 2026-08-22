package org.edranor.omnix.feature.catalog.domain

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import org.edranor.omnix.core.domain.tools.CustomTool
import org.edranor.omnix.core.domain.tools.CustomToolType
import org.edranor.omnix.core.domain.tools.PluginResponse
import org.edranor.omnix.core.utils.ExternalToolsLauncher
import org.edranor.omnix.core.utils.urlEncode

class ToolExecutor(
    private val launcher: ExternalToolsLauncher,
) {
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun execute(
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
                    val outputJson = launcher.executePlugin(substitutedPath, argsList, inputJson)

                    if (outputJson != null) {
                        try {
                            json.decodeFromString<PluginResponse>(outputJson)
                        } catch (e: Exception) {
                            e.printStackTrace()
                            null
                        }
                    } else {
                        null
                    }
                }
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

        result = result.replace("{reference_item.id}", processValue(item.id))
        result = result.replace("{reference_item.title}", processValue(item.title))
        result = result.replace("{reference_item.catalog_code}", processValue(item.catalogCode ?: ""))
        result = result.replace("{reference_item.country_id}", processValue(item.countryId ?: ""))
        result = result.replace("{reference_item.country_name}", processValue(item.countryName ?: ""))
        result = result.replace("{reference_item.display_country}", processValue(item.displayCountry ?: item.countryId ?: ""))
        result = result.replace("{reference_item.issue_year}", processValue(item.issueYear?.toString() ?: ""))

        // Extended fields
        result = result.replace("{reference_item.category_id}", processValue(item.categoryId ?: ""))
        result = result.replace("{reference_item.category_name}", processValue(item.categoryName ?: ""))
        result = result.replace("{reference_item.issue_date}", processValue(item.issueDate ?: ""))
        result = result.replace("{reference_item.face_value}", processValue(item.faceValue ?: ""))
        result = result.replace("{reference_item.denomination}", processValue(item.displayDenominationName ?: ""))
        result = result.replace("{reference_item.source_id}", processValue(item.sourceId ?: ""))
        result = result.replace("{reference_item.source_ref}", processValue(item.sourceRef ?: ""))

        val placeholderRegex = "\\{reference_item\\.details\\.([^}]+)\\}".toRegex()
        result =
            placeholderRegex.replace(result) { matchResult ->
                val key = matchResult.groupValues[1]
                val value = item.details[key]?.jsonPrimitive?.contentOrNull ?: ""
                processValue(value)
            }

        return result
    }

    private fun buildUrl(
        base: String,
        args: String,
    ): String {
        val fullUrl =
            if (args.isNotBlank()) {
                val separator = if (base.contains("?")) "&" else "?"
                val cleanArgs = if (args.startsWith("?")) args.substring(1) else args
                "$base$separator$cleanArgs"
            } else {
                base
            }
        return fullUrl
            .replace(" ", "%20")
            .replace("{", "%7B")
            .replace("}", "%7D")
    }

    private fun parseArguments(argsString: String): List<String> {
        return argsString.split(" ").filter { it.isNotBlank() }
    }
}

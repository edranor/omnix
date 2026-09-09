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
                            PluginResponse(
                                success = false,
                                errorMessage = "Plugin output invalid JSON:\n$outputJson",
                            )
                        }
                    } else {
                        PluginResponse(
                            success = false,
                            errorMessage = "Plugin returned no output.",
                        )
                    }
                }
            }
        }
    }

    suspend fun executeBulk(
        tool: CustomTool,
        items: List<ReferenceItemModel>,
    ): PluginResponse? {
        return withContext(Dispatchers.Default) {
            when (tool.type) {
                CustomToolType.LOCAL_PLUGIN -> {
                    val argsList = parseArguments(tool.arguments)
                    val inputJson = json.encodeToString(items)
                    val outputJson = launcher.executePlugin(tool.path, argsList, inputJson)

                    if (outputJson != null) {
                        try {
                            json.decodeFromString<PluginResponse>(outputJson)
                        } catch (e: Exception) {
                            PluginResponse(
                                success = false,
                                errorMessage = "Plugin output invalid JSON:\n$outputJson",
                            )
                        }
                    } else {
                        PluginResponse(
                            success = false,
                            errorMessage = "Plugin returned no output.",
                        )
                    }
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
        result = result.replace("{data_source.id}", processValue(item.sourceId?.value ?: ""))
        result = result.replace("{data_source.ref}", processValue(item.sourceRef ?: ""))
        result = result.replace("{data_source.code}", processValue(item.sourceCode ?: ""))
        result = result.replace("{data_source.name}", processValue(item.sourceFullName ?: ""))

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
        return argsString.split(" ").filter { it.isNotBlank() }
    }
}

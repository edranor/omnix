package org.edranor.omnix.feature.catalog.domain

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.edranor.omnix.core.utils.ExternalToolsLauncher

@Serializable
data class CategoryLayouts(
    val layouts: List<LayoutBlueprint>,
    val schemaDefinition: String? = null,
)

/**
 * Manages the loading and saving of Layout Blueprints.
 *
 * Architecture Flow:
 * 1. Checks the user's `~/Documents/Omnix/Blueprints/` directory for `<category>_layouts.json`.
 * 2. If the file exists, it is parsed and used as the active layout for that category.
 * 3. If parts of the layout are missing (e.g. missing schema or specific scopes), it falls back
 *    to merging those missing pieces from `SysCategoryDefaults.FACTORY_LAYOUT_BLUEPRINTS`.
 * 4. If no external file exists, it falls back entirely to the compiled `SysCategoryDefaults.FACTORY_LAYOUT_BLUEPRINTS`.
 */
class LayoutDefaultsManager {
    private val jsonParser = Json { ignoreUnknownKeys = true }
    private val launcher = ExternalToolsLauncher()

    @Suppress("NestedBlockDepth")
    fun getFactoryLayouts(
        categoryStr: String?,
        customLayoutPath: String? = null,
    ): CategoryLayouts {
        if (categoryStr == null) return CategoryLayouts(emptyList())
        val cat = categoryStr.lowercase().trim()

        // 1. Try to load from Blueprints/${category}_layouts.json
        val transferDir = if (customLayoutPath.isNullOrBlank()) launcher.getLayoutsDir() else customLayoutPath
        val fileName = "${cat}_layouts.json"
        val externalJson = launcher.readTextFile(transferDir, fileName)
        if (!externalJson.isNullOrBlank()) {
            try {
                var parsed = jsonParser.decodeFromString<CategoryLayouts>(externalJson)

                // Merge with fallback if the user's file is missing schema or empty layouts
                val fallbackStr = SysCategoryDefaults.FACTORY_LAYOUT_BLUEPRINTS[cat] ?: SysCategoryDefaults.GENERIC_LAYOUTS
                val fallback = jsonParser.decodeFromString<CategoryLayouts>(fallbackStr)

                val defaultSchema =
                    when (cat) {
                        "stamps" -> SysCategoryDefaults.STAMP_CATEGORY_SCHEMA_DEFAULT
                        "coins" -> SysCategoryDefaults.COIN_CATEGORY_SCHEMA_DEFAULT
                        "banknotes" -> SysCategoryDefaults.BANKNOTE_CATEGORY_SCHEMA_DEFAULT
                        else -> SysCategoryDefaults.GENERIC_CATEGORY_SCHEMA_DEFAULT
                    }
                val mergedSchema =
                    if (parsed.schemaDefinition.isNullOrBlank() || parsed.schemaDefinition == "[]") {
                        val fbSchema = fallback.schemaDefinition
                        if (fbSchema.isNullOrBlank() || fbSchema == "[]") defaultSchema else fbSchema
                    } else {
                        parsed.schemaDefinition
                    }

                val mergedLayouts =
                    parsed.layouts.map { layout ->
                        val isScopeEmpty =
                            when (layout.scope) {
                                LayoutScope.CATALOG_DETAILS,
                                LayoutScope.CATALOG_EDIT,
                                LayoutScope.INVENTORY_DETAILS,
                                LayoutScope.INVENTORY_EDIT,
                                -> {
                                    val elements = layout.properties["layoutElements"]
                                    elements.isNullOrBlank() || elements.trim() == "[]"
                                }
                                LayoutScope.CATALOG_LIST_GALLERY,
                                LayoutScope.INVENTORY_LIST_GALLERY,
                                -> {
                                    layout.properties.isEmpty()
                                }
                                LayoutScope.CATALOG_LIST_TABLE,
                                LayoutScope.INVENTORY_LIST_TABLE,
                                LayoutScope.CATALOG_LIST_CARD,
                                LayoutScope.INVENTORY_LIST_CARD,
                                -> {
                                    layout.template.isEmpty()
                                }
                            }

                        if (isScopeEmpty) {
                            // If the user's layout has empty fields/properties, fall back to the built-in layout for this scope
                            fallback.layouts.firstOrNull { it.scope == layout.scope } ?: layout
                        } else {
                            layout
                        }
                    }.toMutableList()

                // Also add any scopes that are completely missing from the user's file
                fallback.layouts.forEach { fallbackLayout ->
                    if (mergedLayouts.none { it.scope == fallbackLayout.scope }) {
                        mergedLayouts.add(fallbackLayout)
                    }
                }

                parsed = parsed.copy(schemaDefinition = mergedSchema, layouts = mergedLayouts)
                return parsed
            } catch (e: Exception) {
                // fallback
            }
        }

        // 2. Try to load built-in factories from source tree fallback
        val fallbackStr = SysCategoryDefaults.FACTORY_LAYOUT_BLUEPRINTS[cat]
        if (fallbackStr != null) {
            try {
                val parsedFallback = jsonParser.decodeFromString<CategoryLayouts>(fallbackStr)

                return if (parsedFallback.schemaDefinition.isNullOrBlank() || parsedFallback.schemaDefinition == "[]") {
                    val defaultSchema =
                        when (cat) {
                            "stamps" -> SysCategoryDefaults.STAMP_CATEGORY_SCHEMA_DEFAULT
                            "coins" -> SysCategoryDefaults.COIN_CATEGORY_SCHEMA_DEFAULT
                            "banknotes" -> SysCategoryDefaults.BANKNOTE_CATEGORY_SCHEMA_DEFAULT
                            else -> SysCategoryDefaults.BASE_CATEGORY_SCHEMA_DEFAULT
                        }
                    parsedFallback.copy(schemaDefinition = defaultSchema)
                } else {
                    parsedFallback
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
        return jsonParser.decodeFromString<CategoryLayouts>(
            SysCategoryDefaults.GENERIC_LAYOUTS,
        ).copy(schemaDefinition = SysCategoryDefaults.GENERIC_CATEGORY_SCHEMA_DEFAULT)
    }

    fun exportLayouts(
        categoryStr: String,
        layouts: CategoryLayouts,
        customLayoutPath: String? = null,
    ) {
        val cat = categoryStr.lowercase().trim()
        val transferDir = if (customLayoutPath.isNullOrBlank()) launcher.getLayoutsDir() else customLayoutPath
        val fileName = "${cat}_layouts.json"

        // create dir if not exists (handled by launcher if possible, otherwise we assume it exists or use standard java io)
        val jsonString = jsonParser.encodeToString(layouts)
        launcher.writeTextFile(transferDir, fileName, jsonString)
    }
}

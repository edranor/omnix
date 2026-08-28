package org.edranor.omnix.feature.catalog.domain

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.edranor.omnix.data.repository.DatabaseSettingsRepository
import org.edranor.omnix.ui.components.table.TableColumn

class CategoryDefaultsManager(
    private val databaseSettingsRepository: DatabaseSettingsRepository?,
) {
    init {
        seedDefaultsIfNeeded()
    }

    companion object {
        const val SETTING_CATEGORY_DEFAULTS = "sys_category_defaults"

        const val FACTORY_DEFAULTS_JSON = """
{
  "defaultColumnsByCategory": {
    "stamp": ["fix_image", "fix_catalog", "fix_title", "fix_issued", "fix_country", "fix_face_value"],
    "coin": ["fix_image", "fix_catalog", "fix_title", "fix_issued", "fix_country", "fix_face_value"],
    "banknote": ["fix_image", "fix_catalog", "fix_title", "fix_issued", "fix_country", "fix_face_value"],
    "postcard": ["fix_image", "fix_catalog", "fix_title", "fix_issued", "fix_publisher", "fix_country"],
    "comic": ["fix_image", "fix_catalog", "fix_title", "fix_issued", "fix_publisher", "fix_variant"],
    "book": ["fix_image", "fix_catalog", "fix_title", "fix_issued", "fix_publisher", "fix_variant"],
    "default": ["fix_image", "fix_catalog", "fix_title", "fix_variant"]
  },
  "defaultDetailGeneralByCategory": {
    "stamp": ["fix_country", "fix_title", "fix_source_ref", "fix_data_source", "fix_catalog", "fix_publisher", "fix_category", "fix_issued", "fix_face_value", "fix_denomination", "fix_major_variant", "fix_minor_variant", "fix_overprint"],
    "coin": ["fix_country", "fix_title", "fix_source_ref", "fix_data_source", "fix_catalog", "fix_publisher", "fix_category", "fix_issued", "fix_face_value", "fix_denomination", "fix_major_variant", "fix_minor_variant", "dyn_Composition", "dyn_Weight", "dyn_Diameter"],
    "banknote": ["fix_country", "fix_title", "fix_source_ref", "fix_data_source", "fix_catalog", "fix_publisher", "fix_category", "fix_issued", "fix_face_value", "fix_denomination", "fix_major_variant", "fix_minor_variant", "dyn_Size", "dyn_Printer"],
    "default": ["fix_country", "fix_title", "fix_source_ref", "fix_data_source", "fix_catalog", "fix_publisher", "fix_category", "fix_issued", "fix_face_value", "fix_denomination", "fix_major_variant", "fix_minor_variant"]
  },
  "defaultDetailHiddenByCategory": {
    "default": ["dyn_Ord ", "dyn_Zst"]
  },
  "defaultEditFieldsByCategory": {
    "default": ["fix_country", "fix_title", "fix_catalog", "fix_issued", "fix_face_value", "fix_denomination", "fix_major_variant", "fix_minor_variant"]
  },
  "defaultLayoutModeByCategory": {
    "stamp": "GALLERY",
    "coin": "GALLERY"
  },
  "defaultCardSettingsByCategory": {
    "stamp": { "imageSize": 120.0, "titleFieldCount": 1 },
    "coin": { "imageSize": 150.0, "titleFieldCount": 1 }
  },
  "defaultGallerySettingsByCategory": {
    "stamp": { "itemSize": 120.0, "captionFieldId": "fix_catalog", "forceSquareAspect": false, "showImages": true },
    "coin": { "itemSize": 120.0, "captionFieldId": "fix_catalog", "forceSquareAspect": true, "showImages": true }
  }
}
"""
    }

    private val jsonParser = Json { ignoreUnknownKeys = true }

    fun seedDefaultsIfNeeded() {
        if (databaseSettingsRepository == null) return
        val savedJson = databaseSettingsRepository.getSetting(SETTING_CATEGORY_DEFAULTS)
        if (savedJson.isNullOrBlank()) {
            val launcher = org.edranor.omnix.core.utils.ExternalToolsLauncher()
            var transferDir: String? = null
            if (transferDir.isNullOrBlank()) {
                transferDir = launcher.getTransferDir()
            }
            val externalConfig = launcher.readTextFile(transferDir, "factory_defaults.json")
            if (externalConfig != null) {
                try {
                    jsonParser.decodeFromString<DefaultColumnsConfig>(externalConfig)
                    databaseSettingsRepository.upsertSetting(SETTING_CATEGORY_DEFAULTS, externalConfig)
                    return
                } catch (e: Exception) {
                    // Ignore and fallback
                }
            }
            databaseSettingsRepository.upsertSetting(SETTING_CATEGORY_DEFAULTS, FACTORY_DEFAULTS_JSON)
        }
    }

    fun getConfig(): DefaultColumnsConfig {
        val factoryConfig = jsonParser.decodeFromString<DefaultColumnsConfig>(FACTORY_DEFAULTS_JSON)
        val savedJson = databaseSettingsRepository?.getSetting(SETTING_CATEGORY_DEFAULTS)

        if (!savedJson.isNullOrBlank()) {
            try {
                val parsed = jsonParser.decodeFromString<DefaultColumnsConfig>(savedJson)
                // Merge in factory defaults for any newly introduced settings that are missing from the saved JSON
                return parsed.copy(
                    defaultColumnsByCategory =
                        parsed.defaultColumnsByCategory.ifEmpty {
                            factoryConfig.defaultColumnsByCategory
                        },
                    defaultDetailGeneralByCategory =
                        parsed.defaultDetailGeneralByCategory.ifEmpty {
                            factoryConfig.defaultDetailGeneralByCategory
                        },
                    defaultDetailSpecificsByCategory =
                        parsed.defaultDetailSpecificsByCategory.ifEmpty {
                            factoryConfig.defaultDetailSpecificsByCategory
                        },
                    defaultDetailHiddenByCategory =
                        parsed.defaultDetailHiddenByCategory.ifEmpty {
                            factoryConfig.defaultDetailHiddenByCategory
                        },
                    defaultEditFieldsByCategory =
                        parsed.defaultEditFieldsByCategory.ifEmpty {
                            factoryConfig.defaultEditFieldsByCategory
                        },
                    defaultLayoutModeByCategory =
                        parsed.defaultLayoutModeByCategory.ifEmpty {
                            factoryConfig.defaultLayoutModeByCategory
                        },
                    defaultColumnAlignmentsByCategory =
                        parsed.defaultColumnAlignmentsByCategory.ifEmpty {
                            factoryConfig.defaultColumnAlignmentsByCategory
                        },
                    defaultColumnWeightsByCategory =
                        parsed.defaultColumnWeightsByCategory.ifEmpty {
                            factoryConfig.defaultColumnWeightsByCategory
                        },
                    defaultCardSettingsByCategory =
                        parsed.defaultCardSettingsByCategory.ifEmpty {
                            factoryConfig.defaultCardSettingsByCategory
                        },
                    defaultGallerySettingsByCategory =
                        parsed.defaultGallerySettingsByCategory.ifEmpty {
                            factoryConfig.defaultGallerySettingsByCategory
                        },
                    defaultSchemaDefinitionsByCategory =
                        parsed.defaultSchemaDefinitionsByCategory.ifEmpty {
                            factoryConfig.defaultSchemaDefinitionsByCategory
                        },
                )
            } catch (e: Exception) {
                return factoryConfig
            }
        }
        return factoryConfig
    }

    fun saveConfig(config: DefaultColumnsConfig) {
        val jsonString = Json.encodeToString(config)
        databaseSettingsRepository?.upsertSetting(SETTING_CATEGORY_DEFAULTS, jsonString)
    }

    private fun <T> resolveMatch(
        map: Map<String, T>,
        categoryStr: String?,
    ): T? {
        if (categoryStr != null) {
            val cat = categoryStr.lowercase().trim()
            val exactMatch = map.entries.firstOrNull { it.key.lowercase() == cat }?.value
            if (exactMatch != null) return exactMatch

            if (cat.isNotEmpty()) {
                val fuzzyMatch =
                    map.entries
                        .filter { it.key.lowercase() != "default" }
                        .firstOrNull { cat.contains(it.key.lowercase()) || it.key.lowercase().contains(cat) }?.value
                if (fuzzyMatch != null) return fuzzyMatch
            }
        }

        return map.entries.firstOrNull { it.key.lowercase() == "default" }?.value
    }

    fun getDefaultsForCategory(categoryStr: String?): List<TableColumn> {
        val config = getConfig()

        val columnIds =
            resolveMatch(config.defaultColumnsByCategory, categoryStr)
                ?: jsonParser.decodeFromString<DefaultColumnsConfig>(FACTORY_DEFAULTS_JSON).defaultColumnsByCategory["default"]!!

        return columnIds.mapNotNull { id ->
            (TableColumn.availableStaticColumns + TableColumn.availableInventoryColumns).find { it.id == id }
                ?: if (id.startsWith("dyn_")) TableColumn.DynamicDetail(id.removePrefix("dyn_")) else null
        }
    }

    fun getDetailDefaultsForCategory(categoryStr: String?): Triple<List<String>, List<String>, List<String>> {
        val config = getConfig()

        val general = resolveMatch(config.defaultDetailGeneralByCategory, categoryStr) ?: emptyList()
        val hidden = resolveMatch(config.defaultDetailHiddenByCategory, categoryStr) ?: emptyList()
        val specifics = emptyList<String>()

        return Triple(general, specifics, hidden)
    }

    fun getEditDefaultsForCategory(categoryStr: String?): List<String> {
        val config = getConfig()

        return resolveMatch(config.defaultEditFieldsByCategory, categoryStr) ?: emptyList()
    }

    fun getLayoutModeForCategory(categoryStr: String?): String {
        val config = getConfig()
        return resolveMatch(config.defaultLayoutModeByCategory, categoryStr) ?: "TABLE"
    }

    fun getAlignmentsForCategory(categoryStr: String?): Map<String, String> {
        val config = getConfig()
        return resolveMatch(config.defaultColumnAlignmentsByCategory, categoryStr) ?: emptyMap()
    }

    fun getWeightsForCategory(categoryStr: String?): Map<String, Float> {
        val config = getConfig()
        return resolveMatch(config.defaultColumnWeightsByCategory, categoryStr) ?: emptyMap()
    }

    fun getCardBlueprintForCategory(categoryStr: String?): CardBlueprint? {
        val config = getConfig()
        return resolveMatch(config.defaultCardSettingsByCategory, categoryStr)
    }

    fun getGalleryBlueprintForCategory(categoryStr: String?): GalleryBlueprint? {
        val config = getConfig()
        return resolveMatch(config.defaultGallerySettingsByCategory, categoryStr)
    }

    fun getFactorySchemaDefinitionForCategory(categoryStr: String?): String {
        val config = getConfig()
        return resolveMatch(config.defaultSchemaDefinitionsByCategory, categoryStr) ?: "[]"
    }
}

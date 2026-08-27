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
    "stamp": ["col_image", "col_catalog_code", "col_title", "col_issued", "col_country", "col_face_value"],
    "coin": ["col_image", "col_catalog_code", "col_title", "col_issued", "col_country", "col_face_value"],
    "banknote": ["col_image", "col_catalog_code", "col_title", "col_issued", "col_country", "col_face_value"],
    "postcard": ["col_image", "col_catalog_code", "col_title", "col_issued", "col_publisher", "col_country"],
    "comic": ["col_image", "col_catalog_code", "col_title", "col_issued", "col_publisher", "col_variant"],
    "book": ["col_image", "col_catalog_code", "col_title", "col_issued", "col_publisher", "col_variant"],
    "default": ["col_image", "col_catalog_code", "col_title", "col_variant"]
  },
  "defaultDetailGeneralByCategory": {
    "stamp": ["col_country", "col_title", "col_source_ref", "col_data_source", "col_catalog_code", "col_publisher", "col_category", "col_issued", "col_face_value", "col_denomination", "col_major_variant", "col_minor_variant", "col_overprint"],
    "coin": ["col_country", "col_title", "col_source_ref", "col_data_source", "col_catalog_code", "col_publisher", "col_category", "col_issued", "col_face_value", "col_denomination", "col_major_variant", "col_minor_variant", "dyn_Composition", "dyn_Weight", "dyn_Diameter"],
    "banknote": ["col_country", "col_title", "col_source_ref", "col_data_source", "col_catalog_code", "col_publisher", "col_category", "col_issued", "col_face_value", "col_denomination", "col_major_variant", "col_minor_variant", "dyn_Size", "dyn_Printer"],
    "default": ["col_country", "col_title", "col_source_ref", "col_data_source", "col_catalog_code", "col_publisher", "col_category", "col_issued", "col_face_value", "col_denomination", "col_major_variant", "col_minor_variant"]
  },
  "defaultDetailHiddenByCategory": {
    "default": ["dyn_Ord ", "dyn_Zst"]
  },
  "defaultEditFieldsByCategory": {
    "default": ["col_country", "col_title", "col_catalog_code", "col_issued", "col_face_value", "col_denomination", "col_major_variant", "col_minor_variant"]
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
    "stamp": { "itemSize": 120.0, "captionFieldId": "col_catalog_code", "forceSquareAspect": false, "showImages": true },
    "coin": { "itemSize": 120.0, "captionFieldId": "col_catalog_code", "forceSquareAspect": true, "showImages": true }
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
        val savedJson = databaseSettingsRepository?.getSetting(SETTING_CATEGORY_DEFAULTS)
        return if (!savedJson.isNullOrBlank()) {
            try {
                jsonParser.decodeFromString(savedJson)
            } catch (e: Exception) {
                jsonParser.decodeFromString(FACTORY_DEFAULTS_JSON)
            }
        } else {
            jsonParser.decodeFromString(FACTORY_DEFAULTS_JSON)
        }
    }

    fun saveConfig(config: DefaultColumnsConfig) {
        val jsonString = Json.encodeToString(config)
        databaseSettingsRepository?.upsertSetting(SETTING_CATEGORY_DEFAULTS, jsonString)
    }

    private fun <T> resolveMatch(
        map: Map<String, T>,
        categoryStr: String?,
    ): T? {
        if (categoryStr == null) return null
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

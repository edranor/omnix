package org.edranor.omnix.feature.catalog.domain

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.edranor.omnix.data.repository.DatabaseSettingsRepository
import org.edranor.omnix.ui.components.table.TableColumn

class CategoryDefaultsManager(
    private val databaseSettingsRepository: DatabaseSettingsRepository?,
) {
    companion object {
        const val SETTING_CATEGORY_DEFAULTS = "sys_category_defaults"

        private val fallbackConfig =
            DefaultColumnsConfig(
                defaultColumnsByCategory =
                    mapOf(
                        "stamp" to
                            listOf(
                                TableColumn.Image.id, TableColumn.CatalogCode.id, TableColumn.Title.id,
                                TableColumn.Issued.id, TableColumn.Country.id, TableColumn.FaceValue.id,
                            ),
                        "coin" to
                            listOf(
                                TableColumn.Image.id, TableColumn.CatalogCode.id, TableColumn.Title.id,
                                TableColumn.Issued.id, TableColumn.Country.id, TableColumn.FaceValue.id,
                            ),
                        "banknote" to
                            listOf(
                                TableColumn.Image.id, TableColumn.CatalogCode.id, TableColumn.Title.id,
                                TableColumn.Issued.id, TableColumn.Country.id, TableColumn.FaceValue.id,
                            ),
                        "postcard" to
                            listOf(
                                TableColumn.Image.id, TableColumn.CatalogCode.id, TableColumn.Title.id,
                                TableColumn.Issued.id, TableColumn.Publisher.id, TableColumn.Country.id,
                            ),
                        "comic" to
                            listOf(
                                TableColumn.Image.id, TableColumn.CatalogCode.id, TableColumn.Title.id,
                                TableColumn.Issued.id, TableColumn.Publisher.id, TableColumn.Variant.id,
                            ),
                        "book" to
                            listOf(
                                TableColumn.Image.id, TableColumn.CatalogCode.id, TableColumn.Title.id,
                                TableColumn.Issued.id, TableColumn.Publisher.id, TableColumn.Variant.id,
                            ),
                        "default" to
                            listOf(
                                TableColumn.Image.id, TableColumn.CatalogCode.id,
                                TableColumn.Title.id, TableColumn.Variant.id,
                            ),
                    ),
                defaultDetailGeneralByCategory =
                    mapOf(
                        "stamp" to
                            listOf(
                                TableColumn.Country.id, TableColumn.Title.id, TableColumn.SourceRef.id,
                                TableColumn.DataSource.id, TableColumn.CatalogCode.id, TableColumn.Publisher.id,
                                TableColumn.Category.id, TableColumn.Issued.id, TableColumn.FaceValue.id,
                                TableColumn.Denomination.id, TableColumn.MajorVariant.id, TableColumn.MinorVariant.id,
                                TableColumn.Overprint.id,
                            ),
                        "coin" to
                            listOf(
                                TableColumn.Country.id, TableColumn.Title.id, TableColumn.SourceRef.id,
                                TableColumn.DataSource.id, TableColumn.CatalogCode.id, TableColumn.Publisher.id,
                                TableColumn.Category.id, TableColumn.Issued.id, TableColumn.FaceValue.id,
                                TableColumn.Denomination.id, TableColumn.MajorVariant.id, TableColumn.MinorVariant.id,
                                "dyn_Composition", "dyn_Weight", "dyn_Diameter"
                            ),
                        "banknote" to
                            listOf(
                                TableColumn.Country.id, TableColumn.Title.id, TableColumn.SourceRef.id,
                                TableColumn.DataSource.id, TableColumn.CatalogCode.id, TableColumn.Publisher.id,
                                TableColumn.Category.id, TableColumn.Issued.id, TableColumn.FaceValue.id,
                                TableColumn.Denomination.id, TableColumn.MajorVariant.id, TableColumn.MinorVariant.id,
                                "dyn_Size", "dyn_Printer"
                            ),
                        "default" to
                            listOf(
                                TableColumn.Country.id, TableColumn.Title.id, TableColumn.SourceRef.id,
                                TableColumn.DataSource.id, TableColumn.CatalogCode.id, TableColumn.Publisher.id,
                                TableColumn.Category.id, TableColumn.Issued.id, TableColumn.FaceValue.id,
                                TableColumn.Denomination.id, TableColumn.MajorVariant.id, TableColumn.MinorVariant.id,
                            ),
                    ),
                defaultDetailHiddenByCategory =
                    mapOf(
                        "default" to listOf("dyn_Ord ", "dyn_Zst")
                    ),
                defaultEditFieldsByCategory =
                    mapOf(
                        "default" to listOf(
                            TableColumn.Country.id, TableColumn.Title.id, TableColumn.CatalogCode.id,
                            TableColumn.Issued.id, TableColumn.FaceValue.id, TableColumn.Denomination.id,
                            TableColumn.MajorVariant.id, TableColumn.MinorVariant.id
                        )
                    )
            )
    }

    private val jsonParser = Json { ignoreUnknownKeys = true }

    fun getConfig(): DefaultColumnsConfig {
        val savedJson = databaseSettingsRepository?.getSetting(SETTING_CATEGORY_DEFAULTS)
        return if (!savedJson.isNullOrBlank()) {
            try {
                jsonParser.decodeFromString(savedJson)
            } catch (e: Exception) {
                fallbackConfig
            }
        } else {
            fallbackConfig
        }
    }

    fun saveConfig(config: DefaultColumnsConfig) {
        val jsonString = Json.encodeToString(config)
        databaseSettingsRepository?.upsertSetting(SETTING_CATEGORY_DEFAULTS, jsonString)
    }

    fun getDefaultsForCategory(categoryStr: String?): List<TableColumn> {
        val config = getConfig()

        // 1. First try to find an exact match (case-insensitive) in the saved config
        val exactMatch =
            config.defaultColumnsByCategory.entries.firstOrNull {
                it.key.equals(categoryStr, ignoreCase = true)
            }?.value

        val columnIds =
            if (exactMatch != null) {
                exactMatch
            } else {
                // 2. If no exact match, fallback to fuzzy keyword matching
                val cat = categoryStr?.lowercase() ?: ""
                when {
                    cat.contains("stamp") -> config.defaultColumnsByCategory["stamp"]
                    cat.contains("coin") -> config.defaultColumnsByCategory["coin"]
                    cat.contains("banknote") || cat.contains("bank note") -> config.defaultColumnsByCategory["banknote"]
                    cat.contains("postcard") -> config.defaultColumnsByCategory["postcard"]
                    cat.contains("comic") -> config.defaultColumnsByCategory["comic"]
                    cat.contains("book") -> config.defaultColumnsByCategory["book"]
                    else -> config.defaultColumnsByCategory["default"]
                } ?: fallbackConfig.defaultColumnsByCategory["default"]!!
            }

        return columnIds.mapNotNull { id ->
            (TableColumn.availableStaticColumns + TableColumn.availableInventoryColumns).find { it.id == id }
                ?: if (id.startsWith("dyn_")) TableColumn.DynamicDetail(id.removePrefix("dyn_")) else null
        }
    }

    fun getDetailDefaultsForCategory(categoryStr: String?): Triple<List<String>, List<String>, List<String>> {
        val config = getConfig()

        val cat = categoryStr?.lowercase() ?: ""
        
        fun resolve(map: Map<String, List<String>>): List<String> {
            val exactMatch = map.entries.firstOrNull { it.key.equals(cat, ignoreCase = true) }?.value
            if (exactMatch != null) return exactMatch
            return when {
                cat.contains("stamp") -> map["stamp"]
                cat.contains("coin") -> map["coin"]
                cat.contains("banknote") || cat.contains("bank note") -> map["banknote"]
                cat.contains("postcard") -> map["postcard"]
                cat.contains("comic") -> map["comic"]
                cat.contains("book") -> map["book"]
                else -> map["default"]
            } ?: map["default"] ?: emptyList()
        }

        val general = resolve(config.defaultDetailGeneralByCategory)
        val hidden = resolve(config.defaultDetailHiddenByCategory)
        val specifics = emptyList<String>()
        
        return Triple(general, specifics, hidden)
    }

    fun getEditDefaultsForCategory(categoryStr: String?): List<String> {
        val config = getConfig()

        val cat = categoryStr?.lowercase() ?: ""
        
        val map = config.defaultEditFieldsByCategory
        val exactMatch = map.entries.firstOrNull { it.key.equals(cat, ignoreCase = true) }?.value
        if (exactMatch != null) return exactMatch
        return when {
            cat.contains("stamp") -> map["stamp"]
            cat.contains("coin") -> map["coin"]
            cat.contains("banknote") || cat.contains("bank note") -> map["banknote"]
            cat.contains("postcard") -> map["postcard"]
            cat.contains("comic") -> map["comic"]
            cat.contains("book") -> map["book"]
            else -> map["default"]
        } ?: map["default"] ?: emptyList()
    }

}

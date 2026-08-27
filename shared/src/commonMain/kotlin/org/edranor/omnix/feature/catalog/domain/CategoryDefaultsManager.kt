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
                                "dyn_Composition", "dyn_Weight", "dyn_Diameter",
                            ),
                        "banknote" to
                            listOf(
                                TableColumn.Country.id, TableColumn.Title.id, TableColumn.SourceRef.id,
                                TableColumn.DataSource.id, TableColumn.CatalogCode.id, TableColumn.Publisher.id,
                                TableColumn.Category.id, TableColumn.Issued.id, TableColumn.FaceValue.id,
                                TableColumn.Denomination.id, TableColumn.MajorVariant.id, TableColumn.MinorVariant.id,
                                "dyn_Size", "dyn_Printer",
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
                        "default" to listOf("dyn_Ord ", "dyn_Zst"),
                    ),
                defaultEditFieldsByCategory =
                    mapOf(
                        "default" to
                            listOf(
                                TableColumn.Country.id, TableColumn.Title.id, TableColumn.CatalogCode.id,
                                TableColumn.Issued.id, TableColumn.FaceValue.id, TableColumn.Denomination.id,
                                TableColumn.MajorVariant.id, TableColumn.MinorVariant.id,
                            ),
                    ),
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
                ?: fallbackConfig.defaultColumnsByCategory["default"]!!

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
}

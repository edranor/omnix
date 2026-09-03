@file:Suppress("ktlint:standard:max-line-length")

package org.edranor.omnix.feature.inventory.domain

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.edranor.omnix.data.repository.DatabaseSettingsRepository

class CategoryGradingDefaultsManager(
    private val databaseSettingsRepository: DatabaseSettingsRepository?,
) {
    companion object {
        const val SETTING_GRADING_DEFAULTS = "sys_category_grading_defaults"

        private val fallbackConfig =
            CategoryGradingDefaultsConfig(
                defaultConditionsByCategory =
                    mapOf(
                        "stamp" to
                            listOf(
                                ConditionGradeDefault("MNH", "Mint Never Hinged"),
                                ConditionGradeDefault("MH", "Mint Hinged"),
                                ConditionGradeDefault("MNG", "Mint No Gum"),
                                ConditionGradeDefault("USED", "Used"),
                                ConditionGradeDefault("CTO", "Cancelled to Order"),
                            ),
                        "coin" to
                            listOf(
                                ConditionGradeDefault("PF", "Proof"),
                                ConditionGradeDefault("BU", "Brilliant Uncirculated"),
                                ConditionGradeDefault("UNC", "Uncirculated"),
                                ConditionGradeDefault("AU", "About Uncirculated"),
                                ConditionGradeDefault("XF", "Extremely Fine"),
                                ConditionGradeDefault("VF", "Very Fine"),
                                ConditionGradeDefault("F", "Fine"),
                                ConditionGradeDefault("VG", "Very Good"),
                                ConditionGradeDefault("G", "Good"),
                                ConditionGradeDefault("POOR", "Poor"),
                            ),
                    ),
                defaultInventorySchemaByCategory =
                    mapOf(
                        "stamp" to
                            listOf(
                                InventoryFieldDefinition("Gum", type = org.edranor.omnix.feature.catalog.domain.FieldDataType.LIST, allowed_values = listOf("Superb", "XF (Extremely Fine)", "VF (Very Fine)", "F (Fine)", "VG (Very Good)")),
                                InventoryFieldDefinition("Centering", type = org.edranor.omnix.feature.catalog.domain.FieldDataType.LIST, allowed_values = listOf("Superb", "XF (Extremely Fine)", "VF (Very Fine)", "F (Fine)", "VG (Very Good)")),
                                InventoryFieldDefinition("Faults", type = org.edranor.omnix.feature.catalog.domain.FieldDataType.TEXT),
                            ),
                        "coin" to
                            listOf(
                                InventoryFieldDefinition("Strike", type = org.edranor.omnix.feature.catalog.domain.FieldDataType.LIST, allowed_values = listOf("Full Steps", "Full Bell Lines", "Full Bands")),
                                InventoryFieldDefinition("Luster", type = org.edranor.omnix.feature.catalog.domain.FieldDataType.TEXT),
                                InventoryFieldDefinition("Eye Appeal", type = org.edranor.omnix.feature.catalog.domain.FieldDataType.TEXT),
                            ),
                    ),
            )
    }

    private val jsonParser = Json { ignoreUnknownKeys = true }

    fun getConfig(): CategoryGradingDefaultsConfig {
        val savedJson = databaseSettingsRepository?.getSetting(SETTING_GRADING_DEFAULTS)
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

    fun clearConfig() {
        databaseSettingsRepository?.deleteSetting(SETTING_GRADING_DEFAULTS)
    }

    fun saveConfig(config: CategoryGradingDefaultsConfig) {
        val jsonString = Json.encodeToString(config)
        databaseSettingsRepository?.upsertSetting(SETTING_GRADING_DEFAULTS, jsonString)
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

    fun getDefaultConditions(categoryCode: String?): List<ConditionGradeDefault> {
        val config = getConfig()
        return resolveMatch(config.defaultConditionsByCategory, categoryCode) ?: emptyList()
    }

    fun getDefaultInventorySchemaJson(categoryCode: String?): String {
        val config = getConfig()
        val schema = resolveMatch(config.defaultInventorySchemaByCategory, categoryCode) ?: emptyList()

        return if (schema.isEmpty()) {
            "[]"
        } else {
            Json.encodeToString(schema)
        }
    }
}

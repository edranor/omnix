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
                                InventoryFieldDefinition("Gum", type = "dropdown", allowed_values = listOf("Superb", "XF (Extremely Fine)", "VF (Very Fine)", "F (Fine)", "VG (Very Good)")),
                                InventoryFieldDefinition("Centering", type = "dropdown", allowed_values = listOf("Superb", "XF (Extremely Fine)", "VF (Very Fine)", "F (Fine)", "VG (Very Good)")),
                                InventoryFieldDefinition("Faults", type = "text"),
                            ),
                        "coin" to
                            listOf(
                                InventoryFieldDefinition("Strike", type = "dropdown", allowed_values = listOf("Full Steps", "Full Bell Lines", "Full Bands")),
                                InventoryFieldDefinition("Luster", type = "text"),
                                InventoryFieldDefinition("Eye Appeal", type = "text"),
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

    fun getDefaultConditions(categoryCode: String?): List<ConditionGradeDefault> {
        if (categoryCode == null) return emptyList()
        val config = getConfig()

        val exactMatch =
            config.defaultConditionsByCategory.entries.firstOrNull {
                it.key.equals(categoryCode, ignoreCase = true)
            }?.value

        if (exactMatch != null) return exactMatch

        val normalizedCode = categoryCode.lowercase()
        return when {
            normalizedCode.contains("stamp") -> config.defaultConditionsByCategory["stamp"]
            normalizedCode.contains("coin") -> config.defaultConditionsByCategory["coin"]
            else -> null
        } ?: emptyList()
    }

    fun getDefaultInventorySchemaJson(categoryCode: String?): String {
        if (categoryCode == null) return "[]"
        val config = getConfig()

        val exactMatch =
            config.defaultInventorySchemaByCategory.entries.firstOrNull {
                it.key.equals(categoryCode, ignoreCase = true)
            }?.value

        val schema =
            if (exactMatch != null) {
                exactMatch
            } else {
                val normalizedCode = categoryCode.lowercase()
                when {
                    normalizedCode.contains("stamp") -> config.defaultInventorySchemaByCategory["stamp"]
                    normalizedCode.contains("coin") -> config.defaultInventorySchemaByCategory["coin"]
                    else -> null
                } ?: emptyList()
            }

        return if (schema.isEmpty()) {
            "[]"
        } else {
            Json.encodeToString(schema)
        }
    }
}

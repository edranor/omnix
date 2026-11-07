@file:Suppress("ktlint:standard:max-line-length")

package org.edranor.omnix.feature.inventory.domain

import kotlinx.serialization.encodeToString
import org.edranor.omnix.core.serialization.AppJson
import org.edranor.omnix.domain.repository.DatabaseSettingsRepository

/**
 * Manager responsible for loading, saving, and resolving category-specific condition grades
 * and inventory schema defaults.
 *
 * @param databaseSettingsRepository Repository for persisting system settings in SQLite.
 */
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
                                ConditionGradeDefault("CIRC", "Circulated"),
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

    private val jsonParser = AppJson

    /**
     * Retrieves the current grading defaults configuration from database settings, or returns the built-in fallback.
     *
     * @return The active or default [CategoryGradingDefaultsConfig].
     */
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

    /**
     * Clears any custom grading defaults stored in the database, reverting to defaults.
     */
    fun clearConfig() {
        databaseSettingsRepository?.deleteSetting(SETTING_GRADING_DEFAULTS)
    }

    /**
     * Persists the given grading defaults configuration into database settings.
     *
     * @param config The updated configuration to save.
     */
    fun saveConfig(config: CategoryGradingDefaultsConfig) {
        val jsonString = AppJson.encodeToString(config)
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

    /**
     * Resolves the default condition grades for a given category code.
     *
     * @param categoryCode The category code (e.g. "stamp", "coin").
     * @return List of default condition grades for that category.
     */
    fun getDefaultConditions(categoryCode: String?): List<ConditionGradeDefault> {
        val config = getConfig()
        return resolveMatch(config.defaultConditionsByCategory, categoryCode) ?: emptyList()
    }

    /**
     * Resolves the default inventory schema JSON for a given category code.
     *
     * @param categoryCode The category code (e.g. "stamp", "coin").
     * @return Serialized JSON array of [InventoryFieldDefinition].
     */
    fun getDefaultInventorySchemaJson(categoryCode: String?): String {
        val config = getConfig()
        val schema = resolveMatch(config.defaultInventorySchemaByCategory, categoryCode) ?: emptyList()

        return if (schema.isEmpty()) {
            "[]"
        } else {
            AppJson.encodeToString(schema)
        }
    }
}

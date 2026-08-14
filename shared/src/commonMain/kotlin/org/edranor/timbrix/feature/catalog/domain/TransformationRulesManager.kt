package org.edranor.timbrix.feature.catalog.domain

import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.edranor.timbrix.data.repository.DatabaseSettingsRepository

/**
 * Manages the persistence and retrieval of dynamic transformation rules.
 *
 * @param databaseSettingsRepository Repository for accessing global app settings.
 */
class TransformationRulesManager(private val databaseSettingsRepository: DatabaseSettingsRepository) {
    private val settingKey = "global_transformation_rules"

    /**
     * Retrieves the current list of transformation rules synchronously.
     *
     * @return A list of [TransformationRule].
     */
    fun getRules(): List<TransformationRule> {
        val jsonString = databaseSettingsRepository.getSetting(settingKey, "[]") ?: "[]"
        return try {
            Json.decodeFromString(jsonString)
        } catch (e: Exception) {
            emptyList()
        }
    }

    /**
     * Exposes the list of transformation rules as a reactive flow.
     *
     * @return A flow emitting lists of [TransformationRule].
     */
    fun getRulesFlow(): kotlinx.coroutines.flow.Flow<List<TransformationRule>> {
        return databaseSettingsRepository.getSettingFlow(settingKey, "[]")
            .map { jsonString ->
                try {
                    Json.decodeFromString<List<TransformationRule>>(jsonString ?: "[]")
                } catch (e: Exception) {
                    emptyList()
                }
            }
    }

    /**
     * Saves the provided list of transformation rules.
     *
     * @param rules The list of [TransformationRule] to save.
     */
    fun saveRules(rules: List<TransformationRule>) {
        val jsonString = Json.encodeToString(rules)
        databaseSettingsRepository.upsertSetting(settingKey, jsonString)
    }
}

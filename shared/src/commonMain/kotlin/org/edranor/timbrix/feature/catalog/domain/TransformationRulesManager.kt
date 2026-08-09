package org.edranor.timbrix.feature.catalog.domain

import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.edranor.timbrix.data.repository.DatabaseSettingsRepository

class TransformationRulesManager(private val databaseSettingsRepository: DatabaseSettingsRepository) {
    private val settingKey = "global_transformation_rules"

    fun getRules(): List<TransformationRule> {
        val jsonString = databaseSettingsRepository.getSetting(settingKey, "[]") ?: "[]"
        return try {
            Json.decodeFromString(jsonString)
        } catch (e: Exception) {
            emptyList()
        }
    }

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

    fun saveRules(rules: List<TransformationRule>) {
        val jsonString = Json.encodeToString(rules)
        databaseSettingsRepository.upsertSetting(settingKey, jsonString)
    }
}

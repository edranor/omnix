package org.edranor.timbrix.feature.catalog.domain

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.edranor.timbrix.data.repository.SettingsRepository

class TransformationRulesManager(private val settingsRepository: SettingsRepository) {
    
    private val SETTING_KEY = "global_transformation_rules"

    fun getRules(): List<TransformationRule> {
        val jsonString = settingsRepository.getSetting(SETTING_KEY, "[]")
        return try {
            Json.decodeFromString(jsonString)
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun saveRules(rules: List<TransformationRule>) {
        val jsonString = Json.encodeToString(rules)
        settingsRepository.upsertSetting(SETTING_KEY, jsonString)
    }
}

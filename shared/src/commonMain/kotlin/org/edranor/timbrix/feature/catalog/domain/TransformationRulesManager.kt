/*
 * Copyright (C) 2026 Robert Scott
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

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

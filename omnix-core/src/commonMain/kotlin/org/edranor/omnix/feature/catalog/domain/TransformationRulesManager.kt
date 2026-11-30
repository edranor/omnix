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

package org.edranor.omnix.feature.catalog.domain

import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.edranor.omnix.core.resources.BundledResources
import org.edranor.omnix.domain.repository.DatabaseSettingsRepository

/**
 * Manages the persistence and retrieval of dynamic transformation rules.
 *
 * @param databaseSettingsRepository Repository for accessing global app settings.
 */
class TransformationRulesManager(private val databaseSettingsRepository: DatabaseSettingsRepository) {
    private val settingKey = "global_transformation_rules"

    companion object {
        private val json = Json { ignoreUnknownKeys = true }

        val DEFAULT_RULES: List<TransformationRule> by lazy {
            loadFromResourcesSync() ?: fallbackRules()
        }

        private fun loadFromResourcesSync(): List<TransformationRule>? {
            return try {
                val raw =
                    runBlocking {
                        BundledResources.readBytes("files/reference_data/default_transformation_rules.json").decodeToString()
                    }
                json.decodeFromString<List<TransformationRule>>(raw)
            } catch (_: Exception) {
                null
            }
        }

        /**
         * Asynchronously loads default transformation rules from composeResources JSON file.
         *
         * @return Parsed list of [TransformationRule] or [DEFAULT_RULES] on error.
         */
        suspend fun loadDefaultRulesFromResources(): List<TransformationRule> {
            return try {
                val raw = BundledResources.readBytes("files/reference_data/default_transformation_rules.json").decodeToString()
                json.decodeFromString<List<TransformationRule>>(raw)
            } catch (_: Exception) {
                DEFAULT_RULES
            }
        }

        private fun fallbackRules(): List<TransformationRule> =
            listOf(
                TransformationRule(
                    id = "default_themes_to_tags",
                    targetField = "Tags",
                    expression = "\${Themes}",
                    requiredFields = listOf("Themes"),
                    sourceId = null,
                    categoryName = null,
                    removeSourceFields = true,
                ),
            )
    }

    /**
     * Retrieves the current list of transformation rules synchronously.
     *
     * @return A list of [TransformationRule].
     */
    fun getRules(): List<TransformationRule> {
        val jsonString = databaseSettingsRepository.getSetting(settingKey)
        if (jsonString == null) {
            return DEFAULT_RULES
        }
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
        return databaseSettingsRepository.getSettingFlow(settingKey, null)
            .map { jsonString ->
                if (jsonString == null) {
                    DEFAULT_RULES
                } else {
                    try {
                        Json.decodeFromString<List<TransformationRule>>(jsonString)
                    } catch (e: Exception) {
                        emptyList()
                    }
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

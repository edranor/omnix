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

package org.edranor.omnix.feature.catalog.data

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.domain.repository.DatabaseSettingsRepository
import org.edranor.omnix.feature.catalog.domain.CalculatedFieldTransformer
import org.edranor.omnix.feature.catalog.domain.TransformationRule
import org.edranor.omnix.feature.catalog.domain.parseDateToNum
import org.edranor.omnix.feature.catalog.domain.repository.TransformationRulesRepository

typealias TransformationRulesRepository = org.edranor.omnix.feature.catalog.domain.repository.TransformationRulesRepository

/**
 * Implementation of [TransformationRulesRepository] managing rule definitions in database settings
 * and reapplying calculated field rules across collectible items.
 *
 * @param database Omnix database instance.
 * @param databaseSettingsRepository Repository accessing persisted database settings.
 * @param dispatcher Coroutine dispatcher for database operations.
 */
class TransformationRulesRepositoryImpl(
    private val database: OmnixDatabase,
    private val databaseSettingsRepository: DatabaseSettingsRepository,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
) : TransformationRulesRepository {
    private val queries = database.collectiblesQueries
    private val settingKey = "global_transformation_rules"

    override fun getRules(): List<TransformationRule> {
        val jsonString = databaseSettingsRepository.getSetting(settingKey)
        if (jsonString == null) {
            return org.edranor.omnix.feature.catalog.domain.TransformationRulesManager.DEFAULT_RULES
        }
        return try {
            Json.decodeFromString(jsonString)
        } catch (e: Exception) {
            emptyList()
        }
    }

    override fun getRulesFlow(): Flow<List<TransformationRule>> {
        return databaseSettingsRepository.getSettingFlow(settingKey, null)
            .map { jsonString ->
                if (jsonString == null) {
                    org.edranor.omnix.feature.catalog.domain.TransformationRulesManager.DEFAULT_RULES
                } else {
                    try {
                        Json.decodeFromString<List<TransformationRule>>(jsonString)
                    } catch (e: Exception) {
                        emptyList()
                    }
                }
            }
    }

    override fun saveRules(rules: List<TransformationRule>) {
        val jsonString = Json.encodeToString(rules)
        databaseSettingsRepository.upsertSetting(settingKey, jsonString)
    }

    override suspend fun reapplyFormattingRules(rules: List<TransformationRule>) =
        withContext(dispatcher) {
            queries.transaction {
                var offset = 0L
                val limit = 500L
                while (true) {
                    val dbItems = queries.getAllReferenceItems(limit, offset).executeAsList()
                    if (dbItems.isEmpty()) break

                    for (dbItem in dbItems) {
                        val model = dbItem.toDomainModel()

                        val detailsJsonObject =
                            JsonObject(
                                model.details.mapValues { JsonPrimitive(it.value) },
                            )
                        val updatedDetails =
                            CalculatedFieldTransformer.applyRules(
                                sourceId = model.sourceId?.value,
                                categoryName = null,
                                details = detailsJsonObject,
                                rules = rules,
                            )

                        val newIssueDateNum =
                            model.issueDateNum
                                ?: parseDateToNum(model.issueDate)

                        if (updatedDetails.toString() != model.details.toString() || newIssueDateNum != model.issueDateNum) {
                            queries.insertReferenceItemWithSection(
                                id = model.id,
                                category_id = model.categoryId?.value,
                                country_id = model.countryId?.value,
                                section_id = model.sectionId,
                                title = model.title,
                                subject = model.subject,
                                issue_year = model.issueYear,
                                issue_date = model.issueDate,
                                issue_date_num = newIssueDateNum,
                                face_value = model.faceValue,
                                face_value_num = model.faceValueNum,
                                face_value_inscription = model.faceValueInscription,
                                additional_text = model.additionalText,
                                denomination_id = model.denominationId?.value,
                                data_source_id = model.dataSourceId?.value,
                                data_source_item_id = model.dataSourceItemId,
                                details = updatedDetails.toString(),
                            )
                        }
                    }
                    offset += limit
                }
            }
        }
}

/**
 * Factory function creating a [TransformationRulesRepository] instance.
 *
 * @param database Omnix database instance.
 * @param databaseSettingsRepository Repository accessing database settings.
 * @param dispatcher Coroutine dispatcher for database operations.
 * @return Configured [TransformationRulesRepository].
 */
@Suppress("FunctionNaming", "ktlint:standard:function-naming")
fun TransformationRulesRepository(
    database: OmnixDatabase,
    databaseSettingsRepository: DatabaseSettingsRepository,
    dispatcher: CoroutineDispatcher = Dispatchers.Default,
): TransformationRulesRepository = TransformationRulesRepositoryImpl(database, databaseSettingsRepository, dispatcher)

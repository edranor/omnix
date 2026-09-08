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

@file:Suppress("ktlint:standard:max-line-length")

package org.edranor.omnix.feature.catalog.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.coroutines.mapToOne
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.catalog.domain.toDomainModel
import org.edranor.omnix.feature.inventory.domain.toDomainModel

/**
 * Repository for managing catalog items in the database.
 * Handles CRUD operations, pagination, search, and variants for collectible items.
 */
class ReferenceItemsRepository(
    private val database: OmnixDatabase,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
) {
    internal val queries = database.collectiblesQueries
    internal val dbDispatcher = dispatcher

    fun getReferenceItemsPaged(
        limit: Long,
        offset: Long,
        categoryId: String? = null,
    ): Flow<List<ReferenceItemModel>> {
        return queries.getReferenceItemsPaged(categoryId = categoryId, limit = limit, offset = offset)
            .asFlow()
            .mapToList(dispatcher)
            .map { list -> list.map { it.toDomainModel() } }
    }

    fun getAllReferenceItems(
        limit: Long = 1000,
        offset: Long = 0,
    ): Flow<List<ReferenceItemModel>> {
        return queries.getAllReferenceItems(limit, offset)
            .asFlow()
            .mapToList(dispatcher)
            .map { list -> list.map { it.toDomainModel() } }
    }

    fun searchReferenceItemsPaged(
        query: String,
        limit: Long,
        offset: Long,
        categoryId: String? = null,
    ): Flow<List<ReferenceItemModel>> {
        return queries.searchReferenceItemsPaged(categoryId = categoryId, query = query, limit = limit, offset = offset)
            .asFlow()
            .mapToList(dispatcher)
            .map { list -> list.map { it.toDomainModel() } }
    }

    fun getReferenceItemsCount(categoryId: String? = null): Flow<Long> {
        return queries.getReferenceItemsCount(categoryId)
            .asFlow()
            .mapToOne(dispatcher)
    }

    fun searchReferenceItemsCount(
        query: String,
        categoryId: String? = null,
    ): Flow<Long> {
        return queries.searchReferenceItemsCount(categoryId, query)
            .asFlow()
            .mapToOne(dispatcher)
    }

    fun getReferenceItemById(id: String): Flow<ReferenceItemModel?> {
        return queries.getReferenceItemById(id)
            .asFlow()
            .mapToList(dispatcher)
            .map { list -> list.firstOrNull()?.toDomainModel() }
    }

    fun getReferenceItemIdBySource(
        sourceId: String,
        sourceRef: String,
    ): String? {
        return queries.getReferenceItemIdBySource(sourceId, sourceRef).executeAsOneOrNull()
    }

    fun getAllTags(): Flow<List<String>> {
        return queries.getAllTagsRaw(categoryId = null)
            .asFlow()
            .mapToList(dispatcher)
            .map { list ->
                val allThemes = mutableSetOf<String>()
                list.forEach { row ->
                    val themesStr = row.tag_string
                    if (!themesStr.isNullOrBlank()) {
                        themesStr.split(Regex("[,|]")).map { it.trim() }.filter { it.isNotEmpty() }.forEach {
                            allThemes.add(it)
                        }
                    }
                }
                allThemes.sorted()
            }
    }

    suspend fun getDistinctDetailKeys(categoryId: String? = null): List<String> =
        kotlinx.coroutines.withContext(dispatcher) {
            val detailsList = queries.getAllReferenceItemDetails(categoryId).executeAsList()
            val keys = mutableSetOf<String>()
            detailsList.forEach { detailsJson ->
                try {
                    val obj = Json.parseToJsonElement(detailsJson).jsonObject
                    keys.addAll(obj.keys.filter { it != "_user_added_keys" })
                } catch (e: kotlin.coroutines.cancellation.CancellationException) {
                    throw e
                } catch (e: Exception) {
                    // Ignore malformed JSON
                }
            }
            keys.toList().sorted()
        }

    suspend fun getDistinctDetailValues(
        key: String,
        categoryId: String? = null,
    ): List<String> =
        kotlinx.coroutines.withContext(dispatcher) {
            queries.getDistinctValuesForDetailKey(key, categoryId).executeAsList().mapNotNull { it.json_extract }.sorted()
        }

    fun deleteReferenceItem(id: String) {
        queries.deleteReferenceItem(id)
    }

    fun deleteReferenceItems(ids: List<String>) {
        queries.transaction {
            ids.forEach { id ->
                queries.deleteReferenceItem(id)
            }
        }
    }

    fun deleteCategory(id: String) {
        queries.deleteCategory(id)
    }

    suspend fun updateReferenceItem(
        id: String,
        title: String,
        issueYear: Long?,
        issueDate: String?,
        issueDateNum: Long?,
        faceValue: String?,
        denominationId: String?,
        detailsJson: String,
        majorVariantRootSourceId: String? = null,
        majorVariantRootSourceRef: String? = null,
        minorVariantRootSourceId: String? = null,
        minorVariantRootSourceRef: String? = null,
        overprintRootSourceId: String? = null,
        overprintRootSourceRef: String? = null,
        catalogs: List<org.edranor.omnix.feature.catalog.domain.CatalogReference>? = null,
    ) {
        withContext(Dispatchers.Default) {
            queries.transaction {
                queries.updateReferenceItem(
                    title = title,
                    issue_year = issueYear,
                    issue_date = issueDate,
                    issue_date_num = issueDateNum,
                    face_value = faceValue,
                    denomination_id = denominationId,
                    details = detailsJson,
                    major_variant_root_source_id = majorVariantRootSourceId,
                    major_variant_root_source_ref = majorVariantRootSourceRef,
                    minor_variant_root_source_id = minorVariantRootSourceId,
                    minor_variant_root_source_ref = minorVariantRootSourceRef,
                    overprint_root_source_id = overprintRootSourceId,
                    overprint_root_source_ref = overprintRootSourceRef,
                    id = id,
                )
                if (catalogs != null) {
                    queries.deletePublisherCodesForItem(id)
                    for (catalog in catalogs) {
                        queries.insertPublisherCode(id, catalog.code, catalog.value)
                    }
                }
            }
        }
    }

    fun insertReferenceItem(item: ReferenceItemModel) {
        queries.insertReferenceItem(
            id = item.id,
            category_id = item.categoryId?.value,
            country_id = item.countryId?.value,
            title = item.title,
            issue_year = item.issueYear,
            issue_date = item.issueDate,
            issue_date_num = item.issueDateNum,
            face_value = item.faceValue,
            face_value_num = item.faceValueNum,
            denomination_id = item.denominationId?.value,
            source_id = item.sourceId?.value,
            source_ref = item.sourceRef,
            major_variant_root_source_id = item.majorVariantRootSourceId?.value,
            major_variant_root_source_ref = item.majorVariantRootSourceRef,
            minor_variant_root_source_id = item.minorVariantRootSourceId?.value,
            minor_variant_root_source_ref = item.minorVariantRootSourceRef,
            overprint_root_source_id = item.overprintRootSourceId?.value,
            overprint_root_source_ref = item.overprintRootSourceRef,
            details = kotlinx.serialization.json.Json.encodeToString(item.details),
        )
    }

    fun getDynamicKeysForCategory(categoryId: String): Set<String> {
        val detailsStrings = queries.getDetailsForCategory(categoryId).executeAsList().map { it.details }
        val keys = mutableSetOf<String>()
        detailsStrings.forEach { detailsJson ->
            if (!detailsJson.isNullOrBlank()) {
                try {
                    val jsonObj = Json.parseToJsonElement(detailsJson).jsonObject
                    keys.addAll(jsonObj.keys)
                } catch (e: Exception) {
                    // Ignore
                }
            }
        }
        return keys
    }

    fun transaction(block: () -> Unit) {
        database.transaction {
            block()
        }
    }

    fun getInventorySummaryForReferenceItem(
        referenceItemId: String,
    ): Flow<List<org.edranor.omnix.feature.inventory.domain.InventorySummaryModel>> {
        return queries.getInventorySummaryForReferenceItem(referenceItemId)
            .asFlow()
            .mapToList(dbDispatcher)
            .map { list -> list.map { it.toDomainModel() } }
    }

    fun getMajorVariants(
        sourceId: String,
        sourceRef: String,
    ): Flow<List<ReferenceItemModel>> {
        return queries.getMajorVariants(rootSourceId = sourceId, rootSourceRef = sourceRef, limit = 100, offset = 0)
            .asFlow()
            .mapToList(dispatcher)
            .map { list -> list.map { it.toDomainModel() } }
    }

    fun getMinorVariants(
        sourceId: String,
        sourceRef: String,
    ): Flow<List<ReferenceItemModel>> {
        return queries.getMinorVariants(rootSourceId = sourceId, rootSourceRef = sourceRef, limit = 100, offset = 0)
            .asFlow()
            .mapToList(dispatcher)
            .map { list -> list.map { it.toDomainModel() } }
    }

    fun getOverprintVariants(
        sourceId: String,
        sourceRef: String,
    ): Flow<List<ReferenceItemModel>> {
        return queries.getOverprintVariants(rootSourceId = sourceId, rootSourceRef = sourceRef, limit = 100, offset = 0)
            .asFlow()
            .mapToList(dispatcher)
            .map { list -> list.map { it.toDomainModel() } }
    }
    
    suspend fun getImageBlob(id: String): ByteArray? {
        return withContext(dispatcher) {
            queries.getReferenceItemImageBlob(id).executeAsOneOrNull()?.image_data
        }
    }
    
    suspend fun reapplySchemaToCategory(categoryId: String, schema: List<org.edranor.omnix.feature.catalog.domain.FieldDefinition>) {
        // Implementation
    }
}

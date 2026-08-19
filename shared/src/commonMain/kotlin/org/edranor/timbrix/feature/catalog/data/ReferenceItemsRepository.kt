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

package org.edranor.timbrix.feature.catalog.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.coroutines.mapToOne
import app.cash.sqldelight.db.SqlDriver
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import org.edranor.timbrix.database.TimbrixDatabase
import org.edranor.timbrix.feature.catalog.domain.ReferenceItemModel
import org.edranor.timbrix.feature.catalog.domain.toDomainModel

/**
 * Repository for managing catalog items in the database.
 * Handles CRUD operations, pagination, search, and variants for collectible items.
 */
class ReferenceItemsRepository(
    private val database: TimbrixDatabase,
    private val driver: SqlDriver,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
) {
    private val queries = database.collectiblesQueries

    /**
     * Retrieves a paginated flow of catalog items, optionally filtered by category.
     *
     * @param limit The maximum number of records to retrieve.
     * @param offset The number of records to skip.
     * @param categoryId An optional category ID to filter by.
     * @return A [Flow] emitting a list of [ReferenceItemModel] objects.
     */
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

    /**
     * Scans recent items for a given category and extracts all unique JSON keys from their details.
     */
    fun inferSchemaKeysFromData(categoryId: String): List<String> {
        val jsonParser = Json { ignoreUnknownKeys = true }
        // We scan up to 1000 items to avoid taking forever on massive datasets.
        val items = queries.getReferenceItemsPaged(categoryId, 1000, 0).executeAsList()
        val allKeys = mutableSetOf<String>()
        items.forEach { item ->
            try {
                if (!item.details.isNullOrBlank()) {
                    val detailsObj = jsonParser.parseToJsonElement(item.details).jsonObject
                    allKeys.addAll(detailsObj.keys.filter { it != "_user_added_keys" })
                }
            } catch (e: Exception) {
                // Ignore parse errors
            }
        }
        return allKeys.toList()
    }

    /**
     * Retrieves a paginated flow of all catalog items.
     *
     * @param limit The maximum number of records to retrieve (default is 1000).
     * @param offset The number of records to skip (default is 0).
     * @return A [Flow] emitting a list of [ReferenceItemModel] objects.
     */
    fun getAllReferenceItems(
        limit: Long = 1000,
        offset: Long = 0,
    ): Flow<List<ReferenceItemModel>> {
        return queries.getAllReferenceItems(limit, offset)
            .asFlow()
            .mapToList(dispatcher)
            .map { list -> list.map { it.toDomainModel() } }
    }

    /**
     * Searches for catalog items matching a query string, with pagination.
     *
     * @param query The search query string.
     * @param limit The maximum number of records to retrieve.
     * @param offset The number of records to skip.
     * @param categoryId An optional category ID to filter by.
     * @return A [Flow] emitting a list of [ReferenceItemModel] objects.
     */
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

    /**
     * Retrieves the total count of catalog items, optionally filtered by category.
     *
     * @param categoryId An optional category ID to filter by.
     * @return A [Flow] emitting the total count as a Long.
     */
    fun getReferenceItemsCount(categoryId: String? = null): Flow<Long> {
        return queries.getReferenceItemsCount(categoryId)
            .asFlow()
            .mapToOne(dispatcher)
    }

    /**
     * Searches for catalog items using an Abstract Syntax Tree (AST) query.
     *
     * @param ast The AST query expression.
     * @param limit The maximum number of records to retrieve.
     * @param offset The number of records to skip.
     * @param categoryId An optional category ID to filter by.
     * @param sortAst The sorting configuration.
     * @return A list of matching [ReferenceItemModel] objects.
     */
    suspend fun searchByAstPaged(
        ast: org.edranor.timbrix.domain.query.QueryExpr?,
        limit: Long,
        offset: Long,
        categoryId: String? = null,
        sortAst: List<org.edranor.timbrix.domain.query.SortExpr> = emptyList(),
    ): List<ReferenceItemModel> =
        withContext(dispatcher) {
            val builder = DynamicQueryBuilder()

            val whereClause =
                if (ast != null) {
                    builder.buildWhereClause(ast, categoryId)
                } else {
                    var clause = "WHERE 1=1"
                    if (categoryId != null) {
                        clause += " AND c.category_id = ?"
                        builder.binds.add(categoryId)
                    }
                    clause
                }

            val orderByClause =
                if (sortAst.isNotEmpty()) {
                    val columns =
                        sortAst.mapNotNull { sortExpr ->
                            val col = builder.mapFieldToColumn(sortExpr.field)
                            if (col != null) {
                                val dir = if (sortExpr.isAscending) "ASC" else "DESC"
                                "($col IS NULL OR $col = '') ASC, $col $dir"
                            } else {
                                null
                            }
                        }
                    if (columns.isNotEmpty()) {
                        "ORDER BY ${columns.joinToString(", ")}"
                    } else {
                        "ORDER BY c.issue_year ASC, c.title ASC"
                    }
                } else {
                    "ORDER BY c.issue_year ASC, c.title ASC"
                }

            val sql =
                """
                SELECT c.id
                FROM reference_item c
                LEFT JOIN country co ON co.id = c.country_id
                LEFT JOIN category_schema cs ON cs.id = c.category_id
                LEFT JOIN data_source ds ON ds.id = c.source_id
                LEFT JOIN country_default_publisher cdc ON cdc.country_id = c.country_id AND cdc.category_id = c.category_id
                LEFT JOIN reference_item_publisher_code icc ON icc.reference_item_id = c.id AND icc.publisher_id = COALESCE(cdc.publisher_id, cs.default_publisher_id)
                $whereClause
                $orderByClause
                LIMIT $limit OFFSET $offset
                """.trimIndent()

            val result =
                driver.executeQuery(
                    identifier = null,
                    sql = sql,
                    mapper = { cursor ->
                        val ids = mutableListOf<String>()
                        while (cursor.next().value) {
                            ids.add(cursor.getString(0)!!)
                        }
                        app.cash.sqldelight.db.QueryResult.Value(ids)
                    },
                    parameters = builder.binds.size,
                    binders = {
                        builder.binds.forEachIndexed { index, bind ->
                            when (bind) {
                                is String -> bindString(index, bind)
                                is Long -> bindLong(index, bind)
                                is Double -> bindDouble(index, bind)
                                is Int -> bindLong(index, bind.toLong())
                                is Boolean -> bindLong(index, if (bind) 1L else 0L)
                                else -> bindString(index, bind.toString())
                            }
                        }
                    },
                ).value

            if (result.isEmpty()) return@withContext emptyList()
            val items = queries.getReferenceItemsByIds(result).executeAsList().map { it.toDomainModel() }
            val itemMap = items.associateBy { it.id }
            result.mapNotNull { itemMap[it] }
        }

    /**
     * Gets the total count of catalog items matching an AST query.
     *
     * @param ast The AST query expression.
     * @param categoryId An optional category ID to filter by.
     * @return The total number of matching records.
     */
    suspend fun searchByAstCount(
        ast: org.edranor.timbrix.domain.query.QueryExpr,
        categoryId: String? = null,
    ): Long =
        withContext(dispatcher) {
            val builder = DynamicQueryBuilder()
            val whereClause = builder.buildWhereClause(ast, categoryId)

            val sql =
                """
                SELECT COUNT(c.id)
                FROM reference_item c
                LEFT JOIN country co ON co.id = c.country_id
                LEFT JOIN category_schema cs ON cs.id = c.category_id
                LEFT JOIN data_source ds ON ds.id = c.source_id
                LEFT JOIN country_default_publisher cdc ON cdc.country_id = c.country_id AND cdc.category_id = c.category_id
                LEFT JOIN reference_item_publisher_code icc ON icc.reference_item_id = c.id AND icc.publisher_id = COALESCE(cdc.publisher_id, cs.default_publisher_id)
                $whereClause
                """.trimIndent()

            driver.executeQuery(
                identifier = null,
                sql = sql,
                mapper = { cursor ->
                    if (cursor.next().value) {
                        app.cash.sqldelight.db.QueryResult.Value(cursor.getLong(0) ?: 0L)
                    } else {
                        app.cash.sqldelight.db.QueryResult.Value(0L)
                    }
                },
                parameters = builder.binds.size,
                binders = {
                    builder.binds.forEachIndexed { index, bind ->
                        when (bind) {
                            is String -> bindString(index, bind)
                            is Long -> bindLong(index, bind)
                            is Double -> bindDouble(index, bind)
                            is Int -> bindLong(index, bind.toLong())
                            is Boolean -> bindLong(index, if (bind) 1L else 0L)
                            else -> bindString(index, bind.toString())
                        }
                    }
                },
            ).value
        }

    /**
     * Retrieves distinct values for a specific field based on an AST query.
     *
     * @param field The field to get distinct values for.
     * @param ast The AST query expression.
     * @param categoryId An optional category ID to filter by.
     * @return A list of distinct values for the field.
     */
    suspend fun getDistinctValues(
        field: String,
        ast: org.edranor.timbrix.domain.query.QueryExpr?,
        categoryId: String? = null,
    ): List<String> =
        withContext(dispatcher) {
            val builder = DynamicQueryBuilder()
            val column = builder.mapFieldToColumn(field) ?: return@withContext emptyList()

            val whereClause =
                if (ast != null) {
                    builder.buildWhereClause(ast, categoryId)
                } else {
                    var clause = "WHERE 1=1"
                    if (categoryId != null) {
                        clause += " AND c.category_id = ?"
                        builder.binds.add(categoryId)
                    }
                    clause
                }

            val sql =
                """
                SELECT DISTINCT $column
                FROM reference_item c
                LEFT JOIN country co ON co.id = c.country_id
                LEFT JOIN category_schema cs ON cs.id = c.category_id
                LEFT JOIN data_source ds ON ds.id = c.source_id
                LEFT JOIN country_default_publisher cdc ON cdc.country_id = c.country_id AND cdc.category_id = c.category_id
                LEFT JOIN reference_item_publisher_code icc ON icc.reference_item_id = c.id AND icc.publisher_id = COALESCE(cdc.publisher_id, cs.default_publisher_id)
                $whereClause AND $column IS NOT NULL AND $column != ''
                ORDER BY $column ASC
                LIMIT 100
                """.trimIndent()

            val result = mutableListOf<String>()
            driver.executeQuery(
                identifier = null,
                sql = sql,
                mapper = { cursor ->
                    while (cursor.next().value) {
                        cursor.getString(0)?.let { result.add(it) }
                    }
                    app.cash.sqldelight.db.QueryResult.Value(Unit)
                },
                parameters = builder.binds.size,
                binders = {
                    builder.binds.forEachIndexed { index, bind ->
                        when (bind) {
                            is String -> bindString(index, bind)
                            is Long -> bindLong(index, bind)
                            is Double -> bindDouble(index, bind)
                            is Int -> bindLong(index, bind.toLong())
                            is Boolean -> bindLong(index, if (bind) 1L else 0L)
                            else -> bindString(index, bind.toString())
                        }
                    }
                },
            )
            result
        }

    /**
     * Retrieves the total count of catalog items matching a search query.
     *
     * @param query The search query string.
     * @param categoryId An optional category ID to filter by.
     * @return A [Flow] emitting the count of matching items.
     */
    fun searchReferenceItemsCount(
        query: String,
        categoryId: String? = null,
    ): Flow<Long> {
        return queries.searchReferenceItemsCount(categoryId, query)
            .asFlow()
            .mapToOne(dispatcher)
    }

    /**
     * Retrieves a specific catalog item by its ID.
     *
     * @param id The unique ID of the catalog item.
     * @return A [Flow] emitting the [ReferenceItemModel] if found, or null.
     */
    fun getReferenceItemById(id: String): Flow<ReferenceItemModel?> {
        return queries.getReferenceItemById(id)
            .asFlow()
            .mapToList(dispatcher)
            .map { list -> list.firstOrNull()?.toDomainModel() }
    }

    /**
     * Retrieves a specific catalog item ID by its source ID and reference.
     */
    fun getReferenceItemIdBySource(
        sourceId: String,
        sourceRef: String,
    ): String? {
        return queries.getReferenceItemIdBySource(sourceId, sourceRef).executeAsOneOrNull()
    }

    /**
     * Retrieves all unique tags/themes across all catalog items.
     *
     * @return A flow emitting a list of unique tags.
     */
    fun getAllTags(): Flow<List<String>> {
        return queries.getAllReferenceItemDetails(categoryId = null)
            .asFlow()
            .mapToList(dispatcher)
            .map { list ->
                val allThemes = mutableSetOf<String>()
                list.forEach { detailsJsonStr ->
                    try {
                        val detailsJson = Json.parseToJsonElement(detailsJsonStr).jsonObject
                        val themesStr = (detailsJson["Themes"] ?: detailsJson["tags"])?.let { it as? kotlinx.serialization.json.JsonPrimitive }?.content ?: ""
                        if (themesStr.isNotBlank()) {
                            themesStr.split(",").map { it.trim() }.filter { it.isNotEmpty() }.forEach {
                                allThemes.add(it)
                            }
                        }
                    } catch (e: Exception) {
                        // ignore parse errors
                    }
                }
                allThemes.sorted()
            }
    }

    /**
     * Retrieves minor variants of a catalog item based on its root source reference.
     *
     * @param rootSourceRef The source reference of the root item.
     * @param limit The maximum number of records to retrieve (default is 1000).
     * @param offset The number of records to skip (default is 0).
     * @return A [Flow] emitting a list of minor variant [ReferenceItemModel] objects.
     */
    fun getMinorVariants(
        rootSourceId: String,
        rootSourceRef: String,
        limit: Long = 1000,
        offset: Long = 0,
    ): Flow<List<ReferenceItemModel>> {
        return queries.getMinorVariants(rootSourceId, rootSourceRef, limit, offset)
            .asFlow()
            .mapToList(dispatcher)
            .map { list -> list.map { it.toDomainModel() } }
    }

    /**
     * Retrieves major variants of a catalog item based on its root source reference.
     *
     * @param rootSourceRef The source reference of the root item.
     * @param limit The maximum number of records to retrieve (default is 1000).
     * @param offset The number of records to skip (default is 0).
     * @return A [Flow] emitting a list of major variant [ReferenceItemModel] objects.
     */
    fun getMajorVariants(
        rootSourceId: String,
        rootSourceRef: String,
        limit: Long = 1000,
        offset: Long = 0,
    ): Flow<List<ReferenceItemModel>> {
        return queries.getMajorVariants(rootSourceId, rootSourceRef, limit, offset)
            .asFlow()
            .mapToList(dispatcher)
            .map { list -> list.map { it.toDomainModel() } }
    }

    /**
     * Retrieves overprint variants of a catalog item based on its root source reference.
     *
     * @param rootSourceRef The source reference of the root item.
     * @param limit The maximum number of records to retrieve (default is 1000).
     * @param offset The number of records to skip (default is 0).
     * @return A [Flow] emitting a list of overprint variant [ReferenceItemModel] objects.
     */
    fun getOverprintVariants(
        rootSourceId: String,
        rootSourceRef: String,
        limit: Long = 1000,
        offset: Long = 0,
    ): Flow<List<ReferenceItemModel>> {
        return queries.getOverprintVariants(rootSourceId, rootSourceRef, limit, offset)
            .asFlow()
            .mapToList(dispatcher)
            .map { list -> list.map { it.toDomainModel() } }
    }

    /**
     * Retrieves a sorted list of all distinct keys present in the 'details' JSON of catalog items.
     *
     * @param categoryId An optional category ID to filter by.
     * @return A list of distinct JSON keys.
     */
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

    /**
     * Retrieves a sorted list of distinct values for a specific JSON detail key.
     */
    suspend fun getDistinctDetailValues(
        key: String,
        categoryId: String? = null,
    ): List<String> =
        kotlinx.coroutines.withContext(dispatcher) {
            queries.getDistinctValuesForDetailKey(key, categoryId).executeAsList().mapNotNull { it.json_extract }.sorted()
        }

    /**
     * Inserts or replaces a data source in the database.
     *
     * @param id The unique identifier of the data source (e.g. "src_colnect").
     * @param name The human-readable name of the data source.
     * @param baseUrl The base URL of the data source, if applicable.
     */
    fun ensureDataSourceExists(
        id: String,
        name: String,
        baseUrl: String? = null,
        code: String? = null,
    ) {
        queries.insertDataSource(id, name, code, baseUrl)
    }

    /**
     * Retrieves all data sources from the database.
     *
     * @return A list of all [org.edranor.timbrix.database.Data_source] entities.
     */
    fun getAllDataSources(): List<org.edranor.timbrix.database.Data_source> {
        return queries.getAllDataSources().executeAsList()
    }

    /**
     * Deletes a reference item from the database.
     *
     * @param id The unique identifier of the item to delete.
     */
    fun deleteReferenceItem(id: String) {
        queries.deleteReferenceItem(id)
    }

    /**
     * Deletes multiple reference items in a single transaction.
     */
    fun deleteReferenceItems(ids: List<String>) {
        queries.transaction {
            ids.forEach { id ->
                queries.deleteReferenceItem(id)
            }
        }
    }

    /**
     * Deletes a category from the database.
     *
     * @param id The unique identifier of the category to delete.
     */
    fun deleteCategory(id: String) {
        queries.deleteCategory(id)
    }

    /**
     * Iterates through all reference items and applies data transformation rules (e.g. calculated fields).
     */
    suspend fun reapplyFormattingRules(rules: List<org.edranor.timbrix.feature.catalog.domain.TransformationRule> = emptyList()) =
        withContext(dispatcher) {
            queries.transaction {
                var offset = 0L
                val limit = 500L
                while (true) {
                    val dbItems = queries.getAllReferenceItems(limit, offset).executeAsList()
                    if (dbItems.isEmpty()) break

                    for (dbItem in dbItems) {
                        val model = dbItem.toDomainModel()

                        val updatedDetails =
                            org.edranor.timbrix.feature.catalog.domain.CalculatedFieldTransformer.applyRules(
                                sourceId = model.sourceId,
                                categoryName = null,
                                details = model.details,
                                rules = rules,
                            )

                        val newIssueDateNum =
                            model.issueDateNum
                                ?: org.edranor.timbrix.feature.catalog.domain.parseDateToNum(model.issueDate)

                        // Check if anything actually changed
                        if (updatedDetails.toString() != model.details.toString() || newIssueDateNum != model.issueDateNum) {
                            queries.insertReferenceItem(
                                id = model.id,
                                category_id = model.categoryId,
                                country_id = model.countryId,
                                title = model.title,
                                issue_year = model.issueYear,
                                issue_date = model.issueDate,
                                issue_date_num = newIssueDateNum,
                                face_value = model.faceValue,
                                face_value_num = model.faceValueNum,
                                denomination_id = model.denominationId,
                                source_id = model.sourceId,
                                source_ref = model.sourceRef,
                                major_variant_root_source_id = model.majorVariantRootSourceId,
                                major_variant_root_source_ref = model.majorVariantRootSourceRef,
                                minor_variant_root_source_id = model.minorVariantRootSourceId,
                                minor_variant_root_source_ref = model.minorVariantRootSourceRef,
                                overprint_root_source_id = model.overprintRootSourceId,
                                overprint_root_source_ref = model.overprintRootSourceRef,
                                details = updatedDetails.toString(),
                            )
                        }
                    }
                    offset += limit
                }
            }
        }

    /**
     * Normalizes minor variant roots by finding all items in a variant group and designating
     * the one with the earliest issue date (or shortest title) as the true root.
     */
    suspend fun normalizeMinorVariantRoots() =
        withContext(dispatcher) {
            queries.transaction {
                val allItems = queries.getAllReferenceItems(9999999, 0).executeAsList()

                // Group items by the original Colnect variant group ID stored in details
                val groupedByColnectId = mutableMapOf<String, MutableList<org.edranor.timbrix.database.Reference_item>>()

                for (item in allItems) {
                    if (item.details != null && item.details.contains("\"ColnectVariantGroupId\"")) {
                        try {
                            val detailsObj = Json.parseToJsonElement(item.details).jsonObject
                            val colnectId = detailsObj["ColnectVariantGroupId"]?.let { it as? kotlinx.serialization.json.JsonPrimitive }?.content
                            if (!colnectId.isNullOrBlank()) {
                                groupedByColnectId.getOrPut(colnectId) { mutableListOf() }.add(item)
                            }
                        } catch (e: Exception) {
                            // ignore parsing errors
                        }
                    }
                }

                for ((rootRef, itemsInGroup) in groupedByColnectId) {
                    // Also include the item that literally HAS this Colnect ID as its own sourceRef
                    val currentRootItem = allItems.find { it.source_ref == rootRef }
                    val fullGroup =
                        if (currentRootItem != null && currentRootItem !in itemsInGroup) {
                            itemsInGroup + currentRootItem
                        } else {
                            itemsInGroup
                        }

                    val bestRoot =
                        fullGroup.minWithOrNull(
                            compareBy<org.edranor.timbrix.database.Reference_item>(
                                { it.issue_date_num ?: Long.MAX_VALUE },
                                { it.title.length },
                            ),
                        )

                    if (bestRoot != null) {
                        for (item in fullGroup) {
                            // Point ALL items in the group (including the root) to the bestRoot's source_ref
                            // This allows VariantBadges.kt to identify the root via item.sourceRef == item.minorVariantRootSourceRef
                            val newRootRef = bestRoot.source_ref
                            val newRootId = bestRoot.source_id

                            // Only update if it actually changed to save time
                            if (item.minor_variant_root_source_ref != newRootRef) {
                                queries.updateReferenceItem(
                                    title = item.title,
                                    issue_year = item.issue_year,
                                    issue_date = item.issue_date,
                                    issue_date_num = item.issue_date_num,
                                    face_value = item.face_value,
                                    denomination_id = item.denomination_id,
                                    details = item.details ?: "{}",
                                    major_variant_root_source_id = item.major_variant_root_source_id,
                                    major_variant_root_source_ref = item.major_variant_root_source_ref,
                                    minor_variant_root_source_id = newRootId,
                                    minor_variant_root_source_ref = newRootRef,
                                    overprint_root_source_id = item.overprint_root_source_id,
                                    overprint_root_source_ref = item.overprint_root_source_ref,
                                    id = item.id,
                                )
                            }
                        }
                    }
                }
            }
        }

    suspend fun getDenominationsByCountryId(countryId: String): List<String> =
        withContext(dispatcher) {
            queries.getCountryDenominations(countryId).executeAsList().mapNotNull { it.name }.sorted()
        }

    suspend fun getOrCreateDenominationId(
        denom: String,
        countryId: String,
    ): String =
        withContext(dispatcher) {
            val existing = queries.getDenominationByNameAndCountry(denom, countryId).executeAsOneOrNull()
            if (existing != null) {
                existing.id
            } else {
                val newId = "denom_" + org.edranor.timbrix.core.utils.generateUuidString()
                queries.insertCountryDenomination(
                    id = newId,
                    country_id = countryId,
                    name = denom,
                    symbol = denom,
                    display_name = denom,
                    is_symbol_prefix = 0,
                    base_multiplier = 1.0,
                )
                newId
            }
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
        catalogs: List<org.edranor.timbrix.feature.catalog.domain.CatalogReference>? = null,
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

    /**
     * Inserts a new catalog item into the database.
     *
     * @param item The [ReferenceItemModel] representing the item to insert.
     */
    fun insertReferenceItem(item: ReferenceItemModel) {
        queries.insertReferenceItem(
            id = item.id,
            category_id = item.categoryId,
            country_id = item.countryId,
            title = item.title,
            issue_year = item.issueYear,
            issue_date = item.issueDate,
            issue_date_num = item.issueDateNum,
            face_value = item.faceValue,
            face_value_num = item.faceValueNum,
            denomination_id = item.denominationId,
            source_id = item.sourceId,
            source_ref = item.sourceRef,
            major_variant_root_source_id = item.majorVariantRootSourceId,
            major_variant_root_source_ref = item.majorVariantRootSourceRef,
            minor_variant_root_source_id = item.minorVariantRootSourceId,
            minor_variant_root_source_ref = item.minorVariantRootSourceRef,
            overprint_root_source_id = item.overprintRootSourceId,
            overprint_root_source_ref = item.overprintRootSourceRef,
            details = item.details.toString(),
        )
    }

    suspend fun reapplySchemaToCategory(
        categoryId: String,
        schema: List<org.edranor.timbrix.feature.catalog.domain.FieldDefinition>,
    ) {
        withContext(Dispatchers.Default) {
            queries.transaction {
                var offset = 0L
                val limit = 1000L
                while (true) {
                    val items = queries.getReferenceItemsPaged(categoryId = categoryId, limit = limit, offset = offset).executeAsList()
                    if (items.isEmpty()) break

                    for (item in items) {
                        try {
                            val detailsObj = kotlinx.serialization.json.Json.parseToJsonElement(item.details ?: "{}").jsonObject
                            val newDetails =
                                org.edranor.timbrix.feature.catalog.domain.DerivedFieldsHelper.applyDerivedFields(
                                    detailsObj,
                                    schema,
                                )

                            queries.updateReferenceItem(
                                title = item.title,
                                issue_year = item.issue_year,
                                issue_date = item.issue_date,
                                issue_date_num = item.issue_date_num,
                                face_value = item.face_value,
                                denomination_id = item.denomination_id,
                                details = newDetails.toString(),
                                major_variant_root_source_id = item.major_variant_root_source_id,
                                major_variant_root_source_ref = item.major_variant_root_source_ref,
                                minor_variant_root_source_id = item.minor_variant_root_source_id,
                                minor_variant_root_source_ref = item.minor_variant_root_source_ref,
                                overprint_root_source_id = item.overprint_root_source_id,
                                overprint_root_source_ref = item.overprint_root_source_ref,
                                id = item.id,
                            )
                        } catch (e: Exception) {
                            // Skip items with invalid json
                        }
                    }
                    offset += limit
                }
            }
        }
    }

    /**
     * Retrieves the raw byte array of an image blob by its ID.
     *
     * @param id The ID of the image blob.
     * @return The raw image bytes, or null if not found.
     */
    suspend fun getImageBlob(id: String): ByteArray? {
        return withContext(dispatcher) {
            queries.getReferenceItemImageBlob(id).executeAsOneOrNull()?.image_data
        }
    }

    suspend fun getAllPublishers(): List<org.edranor.timbrix.database.Publisher> =
        withContext(Dispatchers.Default) {
            queries.getAllPublishers(-1, 0).executeAsList()
        }

    suspend fun getAllReferenceItemImages(): List<org.edranor.timbrix.database.Reference_item_image> {
        return withContext(dispatcher) {
            queries.getAllReferenceItemImages().executeAsList()
        }
    }

    suspend fun updateReferenceItemImage(
        id: String,
        originalFilename: String?,
        imageData: ByteArray?,
    ) {
        withContext(dispatcher) {
            queries.updateReferenceItemImage(
                original_filename = originalFilename,
                image_data = imageData,
                id = id,
            )
        }
    }

    /**
     * Inserts an image for a catalog item.
     */
    fun insertImage(
        itemId: String,
        imageData: ByteArray?,
        originalFilename: String? = null,
        imageId: String? = null,
        isPrimary: Boolean = true,
        sortOrder: Long = 0,
    ): String {
        val newId = imageId ?: org.edranor.timbrix.core.utils.generateUuidString()
        queries.insertReferenceItemImage(
            id = newId,
            reference_item_id = itemId,
            original_filename = originalFilename,
            image_data = imageData,
            is_primary = if (isPrimary) 1 else 0,
            sort_order = sortOrder,
        )
        return newId
    }

    fun updateImageSortOrder(
        imageId: String,
        sortOrder: Long,
    ) {
        queries.updateImageSortOrder(sortOrder, imageId)
    }

    /**
     * Inserts a catalog code mapping for a specific catalog item.
     *
     * @param itemId The ID of the catalog item.
     * @param catalogId The ID of the catalog system.
     * @param code The specific code in that catalog.
     */
    fun insertPublisherCode(
        itemId: String,
        catalogId: String,
        code: String,
    ) {
        queries.insertPublisherCode(itemId, catalogId, code)
    }

    /**
     * Executes a block of code within a database transaction.
     * This is useful for grouping multiple operations to ensure atomicity and performance.
     *
     * @param block The block of code to execute within the transaction.
     */
    fun transaction(block: () -> Unit) {
        database.transaction {
            block()
        }
    }

    /**
     * Retroactively applies a denomination rule to existing catalog items.
     * This updates the face value and denomination ID of all items matching a source denomination,
     * multiplying their existing face values by the given multiplier. It executes within a transaction.
     *
     * @param sourceDenominationId The ID of the denomination to replace.
     * @param targetDenominationId The ID of the new denomination to apply.
     * @param multiplier The multiplier to apply to the item's face value.
     */
    fun applyDenominationRuleRetroactively(
        sourceDenominationId: String,
        targetDenominationId: String,
        multiplier: Double,
        asFraction: Boolean,
    ) {
        transaction {
            val items = queries.getItemsByDenominationId(sourceDenominationId).executeAsList()
            for (item in items) {
                var newFaceValueStr: String? = null
                var newFaceValueNum: Double? = null
                if (item.face_value != null) {
                    val parsedValue = org.edranor.timbrix.domain.utils.FractionalMath.parseToDouble(item.face_value)
                    if (parsedValue != null) {
                        val multiplied = parsedValue * multiplier
                        newFaceValueNum = multiplied
                        newFaceValueStr =
                            if (asFraction) {
                                org.edranor.timbrix.domain.utils.FractionalMath.formatFraction(multiplied)
                            } else {
                                multiplied.toString()
                            }
                    }
                }
                val newFaceValue = newFaceValueStr ?: item.face_value
                val finalFaceValueNum = newFaceValueNum ?: item.face_value_num

                queries.insertReferenceItem(
                    id = item.id,
                    category_id = item.category_id,
                    country_id = item.country_id,
                    title = item.title,
                    issue_year = item.issue_year,
                    issue_date = item.issue_date,
                    issue_date_num = item.issue_date_num,
                    face_value = newFaceValue,
                    face_value_num = finalFaceValueNum,
                    denomination_id = targetDenominationId,
                    source_id = item.source_id,
                    source_ref = item.source_ref,
                    major_variant_root_source_id = item.major_variant_root_source_id,
                    major_variant_root_source_ref = item.major_variant_root_source_ref,
                    minor_variant_root_source_id = item.minor_variant_root_source_id,
                    minor_variant_root_source_ref = item.minor_variant_root_source_ref,
                    overprint_root_source_id = item.overprint_root_source_id,
                    overprint_root_source_ref = item.overprint_root_source_ref,
                    details = item.details,
                )
            }
        }
    }

    fun getSavedDatasets(
        categoryId: String,
        targets: List<String>? = null,
    ): Flow<List<org.edranor.timbrix.feature.catalog.domain.SavedDatasetModel>> {
        val query =
            if (targets == null) {
                queries.getSavedDatasetsByCategory(categoryId)
            } else {
                queries.getSavedDatasetsByCategoryAndTarget(categoryId, targets)
            }
        return query
            .asFlow()
            .mapToList(dispatcher)
            .map { list -> list.map { it.toDomainModel() } }
    }

    private fun determineDatasetTarget(
        queryString: String,
        sortQuery: String?,
    ): String {
        val inventoryFields = setOf("status", "purchase_price", "acquisition_date", "quantity", "location_name", "condition_code")

        fun checkExpr(expr: org.edranor.timbrix.domain.query.QueryExpr): Boolean {
            return when (expr) {
                is org.edranor.timbrix.domain.query.QueryExpr.And -> checkExpr(expr.left) || checkExpr(expr.right)
                is org.edranor.timbrix.domain.query.QueryExpr.Or -> checkExpr(expr.left) || checkExpr(expr.right)
                is org.edranor.timbrix.domain.query.QueryExpr.Condition -> inventoryFields.contains(expr.field)
                is org.edranor.timbrix.domain.query.QueryExpr.TextSearch -> false
            }
        }

        try {
            if (queryString.isNotBlank()) {
                val ast = org.edranor.timbrix.domain.query.QueryParser(queryString).parse()
                if (ast != null && checkExpr(ast)) return "INVENTORY"
            }
            if (!sortQuery.isNullOrBlank()) {
                val sortAst = org.edranor.timbrix.domain.query.SortParser(sortQuery).parse()
                if (sortAst.any { inventoryFields.contains(it.field) }) return "INVENTORY"
            }
        } catch (e: Exception) {
            // Ignore parsing errors and assume CATALOG if malformed
        }
        return "CATALOG"
    }

    /**
     * Saves a search query as a dataset for a category.
     *
     * @param categoryId The ID of the category.
     * @param name The name of the dataset.
     * @param queryString The search query string.
     * @param sortQuery The sort query string.
     */
    suspend fun saveDataset(
        categoryId: String,
        name: String,
        queryString: String,
        sortQuery: String?,
    ) = withContext(dispatcher) {
        val id = kotlin.random.Random.nextLong().toString()
        val target = determineDatasetTarget(queryString, sortQuery)
        queries.insertSavedDataset(
            id = id,
            category_id = categoryId,
            name = name,
            query_string = queryString,
            sort_query = sortQuery,
            target = target,
        )
    }

    suspend fun deleteDataset(id: String) =
        withContext(dispatcher) {
            queries.deleteSavedDataset(id)
        }

    suspend fun updateDataset(
        id: String,
        newQueryString: String,
        newSortQuery: String?,
    ) = withContext(dispatcher) {
        val target = determineDatasetTarget(newQueryString, newSortQuery)
        queries.updateSavedDataset(query_string = newQueryString, sort_query = newSortQuery, target = target, id = id)
    }

    suspend fun renameDataset(
        id: String,
        newName: String,
    ) = withContext(dispatcher) {
        queries.renameSavedDataset(name = newName, id = id)
    }

    fun getImagesForReferenceItem(referenceItemId: String): Flow<List<org.edranor.timbrix.database.Reference_item_image>> {
        return queries.getImagesForReferenceItem(referenceItemId)
            .asFlow()
            .mapToList(dispatcher)
    }

    suspend fun deleteReferenceItemImage(id: String) =
        withContext(dispatcher) {
            queries.deleteReferenceItemImage(id)
        }

    suspend fun setReferenceItemImagePrimary(
        referenceItemId: String,
        imageId: String,
    ) = withContext(dispatcher) {
        queries.transaction {
            queries.clearReferenceItemPrimaryImages(referenceItemId)
            queries.setReferenceItemImagePrimary(imageId)
        }
    }

    fun getInventorySummaryForReferenceItem(
        referenceItemId: String,
    ): Flow<List<org.edranor.timbrix.database.GetInventorySummaryForReferenceItem>> {
        return queries.getInventorySummaryForReferenceItem(referenceItemId)
            .asFlow()
            .mapToList(dispatcher)
    }
}

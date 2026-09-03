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
import app.cash.sqldelight.db.SqlDriver
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.catalog.domain.toDomainModel

/**
 * Repository for managing catalog items in the database.
 * Handles CRUD operations, pagination, search, and variants for collectible items.
 */
class ReferenceItemsRepository(
    private val database: OmnixDatabase,
    private val driver: SqlDriver,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
) {
    internal val queries = database.collectiblesQueries
    internal val dbDispatcher = dispatcher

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
        ast: org.edranor.omnix.domain.query.QueryExpr?,
        limit: Long,
        offset: Long,
        categoryId: String? = null,
        sortAst: List<org.edranor.omnix.domain.query.SortExpr> = emptyList(),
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
                            cursor.getString(0)?.let { ids.add(it) }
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
        ast: org.edranor.omnix.domain.query.QueryExpr,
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
     * Retrieves an ordered list of IDs matching the query and sorting criteria.
     *
     * @param query The search query string.
     * @param sortQuery The sort query string.
     * @param categoryId An optional category ID to filter by.
     * @return A list of IDs representing the ordered dataset.
     */
    suspend fun getMatchingItemIds(
        query: String,
        sortQuery: String,
        categoryId: String?,
    ): List<String> =
        withContext(dispatcher) {
            val sortAst = org.edranor.omnix.domain.query.SortParser(sortQuery).parse()
            val builder = DynamicQueryBuilder()

            val whereClause =
                if (query.isNotBlank()) {
                    val ast = org.edranor.omnix.domain.query.QueryParser(query).parse()
                    if (ast != null) builder.buildWhereClause(ast, categoryId) else "WHERE 1=1"
                } else {
                    if (categoryId != null) {
                        builder.binds.add(categoryId)
                        "WHERE c.category_id = ?"
                    } else {
                        "WHERE 1=1"
                    }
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
                    if (columns.isNotEmpty()) "ORDER BY ${columns.joinToString(", ")}" else "ORDER BY c.issue_year ASC, c.title ASC"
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

     * Retrieves distinct values for a specific field based on an AST query.
     *
     * @param field The field to get distinct values for.
     * @param ast The AST query expression.
     * @param categoryId An optional category ID to filter by.
     * @return A list of distinct values for the field.
     */
    suspend fun getDistinctValues(
        field: String,
        ast: org.edranor.omnix.domain.query.QueryExpr?,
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
                        val themesStr =
                            (detailsJson["Themes"] ?: detailsJson["Tags"] ?: detailsJson["tags"])?.let {
                                it as? kotlinx.serialization.json.JsonPrimitive
                            }?.content ?: ""
                        if (themesStr.isNotBlank()) {
                            themesStr.split(Regex("[,|]")).map { it.trim() }.filter { it.isNotEmpty() }.forEach {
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

    /**
     * Executes a block of code within a database transaction.
     * This is useful for grouping multiple operations to ensure atomicity and performance.
     *
     * @param block The block of code to execute within the transaction.
     */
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
    ): Flow<List<org.edranor.omnix.database.GetInventorySummaryForReferenceItem>> {
        return queries.getInventorySummaryForReferenceItem(referenceItemId)
            .asFlow()
            .mapToList(dispatcher)
    }
}

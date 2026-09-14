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
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import org.edranor.omnix.core.utils.generateUuidString
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.domain.query.QueryExpr
import org.edranor.omnix.domain.query.QueryParser
import org.edranor.omnix.domain.utils.FractionalMath
import org.edranor.omnix.feature.catalog.domain.CalculatedFieldTransformer
import org.edranor.omnix.feature.catalog.domain.CatalogReference
import org.edranor.omnix.feature.catalog.domain.DerivedFieldsHelper
import org.edranor.omnix.feature.catalog.domain.FieldDefinition
import org.edranor.omnix.feature.catalog.domain.PublisherModel
import org.edranor.omnix.feature.catalog.domain.ReferenceItemImageModel
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.catalog.domain.SavedDatasetModel
import org.edranor.omnix.feature.catalog.domain.SavedDatasetViewModel
import org.edranor.omnix.feature.catalog.domain.TransformationRule
import org.edranor.omnix.feature.catalog.domain.parseDateToNum
import org.edranor.omnix.feature.catalog.domain.repository.ReferenceItemsRepository
import org.edranor.omnix.feature.catalog.domain.toDomainModel
import org.edranor.omnix.feature.inventory.domain.InventorySummaryModel
import org.edranor.omnix.feature.inventory.domain.toDomainModel
import org.edranor.omnix.feature.referencedata.domain.CountryModel
import org.edranor.omnix.feature.referencedata.domain.toDomainModel
import org.edranor.omnix.util.sha256

typealias ReferenceItemsRepository = org.edranor.omnix.feature.catalog.domain.repository.ReferenceItemsRepository

/**
 * Repository implementation for managing catalog items in the database.
 * Handles CRUD operations, pagination, search, and variants for collectible items.
 */
@Suppress("TooManyFunctions", "LargeClass")
class ReferenceItemsRepositoryImpl(
    private val database: OmnixDatabase,
    private val driver: app.cash.sqldelight.db.SqlDriver,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
) : ReferenceItemsRepository {
    internal val queries = database.collectiblesQueries
    internal val dbDispatcher = dispatcher

    override fun getReferenceItemsPaged(
        limit: Long,
        offset: Long,
        categoryId: String?,
    ): Flow<List<ReferenceItemModel>> {
        return queries.getReferenceItemsPaged(categoryId = categoryId, limit = limit, offset = offset)
            .asFlow()
            .mapToList(dispatcher)
            .map { list -> list.map { it.toDomainModel() } }
    }

    override fun getAllReferenceItems(
        limit: Long,
        offset: Long,
    ): Flow<List<ReferenceItemModel>> {
        return queries.getAllReferenceItems(limit, offset)
            .asFlow()
            .mapToList(dispatcher)
            .map { list -> list.map { it.toDomainModel() } }
    }

    override fun searchReferenceItemsPaged(
        query: String,
        limit: Long,
        offset: Long,
        categoryId: String?,
        sortQuery: String?,
    ): Flow<List<ReferenceItemModel>> {
        val ast = QueryParser(query).parse() ?: QueryExpr.TextSearch(query)
        val builder = DynamicQueryBuilder()
        val whereClause = builder.buildWhereClause(ast, categoryId)
        val orderByClause = builder.buildOrderByClause(sortQuery)
        val fromClause = "FROM reference_item_view"

        val sql = "SELECT DISTINCT id $fromClause $whereClause $orderByClause LIMIT ? OFFSET ?"
        val binds = builder.binds + listOf(limit, offset)

        val ids = mutableListOf<String>()
        driver.executeQuery(
            identifier = null,
            sql = sql,
            mapper = { cursor ->
                while (cursor.next().value) {
                    ids.add(cursor.getString(0)!!)
                }
                app.cash.sqldelight.db.QueryResult.Value(Unit)
            },
            parameters = binds.size,
            binders = {
                binds.forEachIndexed { i, bind ->
                    when (bind) {
                        is String -> bindString(i, bind)
                        is Long -> bindLong(i, bind)
                        is Int -> bindLong(i, bind.toLong())
                        is Double -> bindDouble(i, bind)
                    }
                }
            },
        ).value

        if (ids.isEmpty()) return kotlinx.coroutines.flow.flowOf(emptyList())

        return queries.getReferenceItemsByIds(ids).asFlow().mapToList(dispatcher).map { list ->
            val modelsById = list.associateBy { it.id }
            ids.mapNotNull { modelsById[it]?.toDomainModel() }
        }
    }

    override fun getReferenceItemsCount(categoryId: String?): Flow<Long> {
        return queries.getReferenceItemsCount(categoryId)
            .asFlow()
            .mapToOne(dispatcher)
    }

    override fun searchReferenceItemsCount(
        query: String,
        categoryId: String?,
    ): Flow<Long> {
        val ast = QueryParser(query).parse() ?: QueryExpr.TextSearch(query)
        val builder = DynamicQueryBuilder()
        val whereClause = builder.buildWhereClause(ast, categoryId)
        val fromClause = "FROM reference_item_view"
        val sql = "SELECT COUNT(*) $fromClause $whereClause"
        val binds = builder.binds

        var count = 0L
        driver.executeQuery(
            identifier = null,
            sql = sql,
            mapper = { cursor ->
                if (cursor.next().value) {
                    count = cursor.getLong(0) ?: 0L
                }
                app.cash.sqldelight.db.QueryResult.Value(Unit)
            },
            parameters = binds.size,
            binders = {
                binds.forEachIndexed { i, bind ->
                    when (bind) {
                        is String -> bindString(i, bind)
                        is Long -> bindLong(i, bind)
                        is Int -> bindLong(i, bind.toLong())
                        is Double -> bindDouble(i, bind)
                    }
                }
            },
        ).value

        return kotlinx.coroutines.flow.flowOf(count)
    }

    override fun getReferenceItemById(id: String): Flow<ReferenceItemModel?> {
        return queries.getReferenceItemById(id)
            .asFlow()
            .mapToList(dispatcher)
            .map { list -> list.firstOrNull()?.toDomainModel() }
    }

    override fun getReferenceItemIdBySource(
        sourceId: String,
        sourceRef: String,
    ): String? {
        return queries.getReferenceItemIdBySource(sourceId, sourceRef).executeAsOneOrNull()
    }

    override fun getAllTags(): Flow<List<String>> {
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

    override suspend fun getDistinctDetailKeys(categoryId: String?): List<String> =
        withContext(dispatcher) {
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

    override suspend fun getDistinctDetailValues(
        key: String,
        categoryId: String?,
    ): List<String> =
        withContext(dispatcher) {
            queries.getDistinctValuesForDetailKey(key, categoryId).executeAsList().mapNotNull { it.json_extract }.sorted()
        }

    override fun deleteReferenceItem(id: String) {
        queries.transaction {
            queries.deleteReferenceItemVariants(id)
            queries.deleteReferenceItem(id)
        }
    }

    override fun deleteReferenceItems(ids: List<String>) {
        queries.transaction {
            ids.forEach { id ->
                queries.deleteReferenceItemVariants(id)
                queries.deleteReferenceItem(id)
            }
        }
    }

    override suspend fun getFieldSuggestions(
        field: String,
        query: String,
        categoryId: String?,
    ): List<String> =
        withContext(dispatcher) {
            val column = DynamicQueryBuilder().mapFieldToColumn(field) ?: return@withContext emptyList()
            val ast =
                if (query.isNotBlank()) {
                    QueryParser(query).parse() ?: QueryExpr.TextSearch(query)
                } else {
                    null
                }
            val builder = DynamicQueryBuilder()
            val astWhere = if (ast != null) builder.buildWhereClause(ast, categoryId) else ""

            val finalWhere =
                if (astWhere.isNotBlank()) {
                    "$astWhere AND $column IS NOT NULL"
                } else {
                    (if (categoryId != null) "WHERE category_id = ? AND " else "WHERE ") + "$column IS NOT NULL"
                }

            val fromClause = "FROM reference_item_view"
            val sql = "SELECT DISTINCT $column $fromClause $finalWhere LIMIT 100"
            val binds = if (astWhere.isNotBlank()) builder.binds else mutableListOf<Any>().apply { if (categoryId != null) add(categoryId) }

            val resultList = mutableListOf<String>()
            driver.executeQuery(
                identifier = null,
                sql = sql,
                mapper = { cursor ->
                    while (cursor.next().value) {
                        val value = cursor.getString(0)
                        if (value != null && value.isNotBlank()) {
                            resultList.add(value)
                        }
                    }
                    app.cash.sqldelight.db.QueryResult.Value(Unit)
                },
                parameters = binds.size,
                binders = {
                    binds.forEachIndexed { i, bind ->
                        when (bind) {
                            is String -> bindString(i, bind)
                            is Long -> bindLong(i, bind)
                            is Int -> bindLong(i, bind.toLong())
                            is Double -> bindDouble(i, bind)
                        }
                    }
                },
            ).value
            resultList.sorted()
        }

    override fun deleteCategory(id: String) {
        queries.deleteCategory(id)
    }

    @Suppress("LongParameterList")
    override suspend fun updateReferenceItem(
        id: String,
        title: String,
        issueYear: Long?,
        issueDate: String?,
        issueDateNum: Long?,
        faceValue: String?,
        faceValueNum: Double?,
        denominationId: String?,
        detailsJson: String,
        majorVariantRootSourceId: String?,
        majorVariantRootSourceRef: String?,
        minorVariantRootSourceId: String?,
        minorVariantRootSourceRef: String?,
        overprintRootSourceId: String?,
        overprintRootSourceRef: String?,
        catalogs: List<CatalogReference>?,
        countryId: String?,
        updateVariants: Boolean,
    ) {
        withContext(dispatcher) {
            queries.transaction {
                val calculatedFaceValueNum =
                    faceValueNum ?: faceValue?.let {
                        FractionalMath.parseToDouble(it)
                    }?.let { parsed ->
                        val multiplier =
                            denominationId?.let { denomId ->
                                database.collectiblesQueries.getDenominationById(denomId).executeAsOneOrNull()?.base_multiplier
                            } ?: 1.0
                        parsed * multiplier
                    }

                queries.updateReferenceItem(
                    title = title,
                    issue_year = issueYear,
                    issue_date = issueDate,
                    issue_date_num = issueDateNum,
                    face_value = faceValue,
                    face_value_num = calculatedFaceValueNum,
                    denomination_id = denominationId,
                    details = detailsJson,
                    id = id,
                )
                if (updateVariants) {
                    queries.deleteReferenceItemVariants(id)
                    if (!majorVariantRootSourceRef.isNullOrBlank()) {
                        queries.insertReferenceItemVariant(
                            reference_item_id = id,
                            variant_type = "MAJOR",
                            root_data_source_id = majorVariantRootSourceId,
                            root_data_source_item_id = majorVariantRootSourceRef,
                        )
                    }
                    if (!minorVariantRootSourceRef.isNullOrBlank()) {
                        queries.insertReferenceItemVariant(
                            reference_item_id = id,
                            variant_type = "MINOR",
                            root_data_source_id = minorVariantRootSourceId,
                            root_data_source_item_id = minorVariantRootSourceRef,
                        )
                    }
                    if (!overprintRootSourceRef.isNullOrBlank()) {
                        queries.insertReferenceItemVariant(
                            reference_item_id = id,
                            variant_type = "OVERPRINT",
                            root_data_source_id = overprintRootSourceId,
                            root_data_source_item_id = overprintRootSourceRef,
                        )
                    }
                }
                if (countryId != null) {
                    queries.updateReferenceItemCountry(countryId, id)
                }
                if (catalogs != null) {
                    queries.deletePublisherCodesForItem(id)
                    for (catalog in catalogs) {
                        queries.insertPublisherCode(id, catalog.code, catalog.value)
                    }
                }
            }
        }
    }

    override fun insertReferenceItem(item: ReferenceItemModel) {
        queries.transaction {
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
                data_source_id = item.dataSourceId?.value,
                data_source_item_id = item.dataSourceItemId,
                details = Json.encodeToString(item.details),
            )
            queries.deleteReferenceItemVariants(item.id)
            if (!item.majorVariantRootDataSourceItemId.isNullOrBlank()) {
                queries.insertReferenceItemVariant(
                    reference_item_id = item.id,
                    variant_type = "MAJOR",
                    root_data_source_id = item.majorVariantRootDataSourceId?.value,
                    root_data_source_item_id = item.majorVariantRootDataSourceItemId,
                )
            }
            if (!item.minorVariantRootDataSourceItemId.isNullOrBlank()) {
                queries.insertReferenceItemVariant(
                    reference_item_id = item.id,
                    variant_type = "MINOR",
                    root_data_source_id = item.minorVariantRootDataSourceId?.value,
                    root_data_source_item_id = item.minorVariantRootDataSourceItemId,
                )
            }
            if (!item.overprintRootDataSourceItemId.isNullOrBlank()) {
                queries.insertReferenceItemVariant(
                    reference_item_id = item.id,
                    variant_type = "OVERPRINT",
                    root_data_source_id = item.overprintRootDataSourceId?.value,
                    root_data_source_item_id = item.overprintRootDataSourceItemId,
                )
            }
        }
    }

    override fun getDynamicKeysForCategory(categoryId: String): Set<String> {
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

    override fun transaction(block: () -> Unit) {
        database.transaction {
            block()
        }
    }

    override fun getInventorySummaryForReferenceItem(referenceItemId: String): Flow<List<InventorySummaryModel>> {
        return queries.getInventorySummaryForReferenceItem(referenceItemId)
            .asFlow()
            .mapToList(dbDispatcher)
            .map { list -> list.map { it.toDomainModel() } }
    }

    override fun getMajorVariants(
        sourceId: String,
        sourceRef: String,
    ): Flow<List<ReferenceItemModel>> {
        return queries.getMajorVariants(rootDataSourceId = sourceId, rootDataSourceItemId = sourceRef, limit = 100, offset = 0)
            .asFlow()
            .mapToList(dispatcher)
            .map { list -> list.map { it.toDomainModel() } }
    }

    override fun getMinorVariants(
        sourceId: String,
        sourceRef: String,
    ): Flow<List<ReferenceItemModel>> {
        return queries.getMinorVariants(rootDataSourceId = sourceId, rootDataSourceItemId = sourceRef, limit = 100, offset = 0)
            .asFlow()
            .mapToList(dispatcher)
            .map { list -> list.map { it.toDomainModel() } }
    }

    override fun getOverprintVariants(
        sourceId: String,
        sourceRef: String,
    ): Flow<List<ReferenceItemModel>> {
        return queries.getOverprintVariants(rootDataSourceId = sourceId, rootDataSourceItemId = sourceRef, limit = 100, offset = 0)
            .asFlow()
            .mapToList(dispatcher)
            .map { list -> list.map { it.toDomainModel() } }
    }

    override suspend fun setPrimaryImage(
        itemId: String,
        imageId: String,
    ) {
        withContext(dispatcher) {
            queries.transaction {
                queries.setPrimaryImageForReferenceItem(
                    imageId = imageId,
                    referenceItemId = itemId,
                )
            }
        }
    }

    override suspend fun getImageBlob(id: String): ByteArray? {
        return withContext(dispatcher) {
            val blob = queries.getReferenceItemImageBlob(id).executeAsOneOrNull()
            if (blob?.isEmpty() == true) null else blob
        }
    }

    override suspend fun reapplySchemaToCategory(
        categoryId: String,
        schema: List<FieldDefinition>,
    ) {
        withContext(dispatcher) {
            queries.transaction {
                var offset = 0L
                val limit = 1000L
                while (true) {
                    val items = queries.getReferenceItemsPaged(categoryId = categoryId, limit = limit, offset = offset).executeAsList()
                    if (items.isEmpty()) break

                    for (item in items) {
                        try {
                            val detailsObj = Json.parseToJsonElement(item.details ?: "{}").jsonObject
                            val nativeFields =
                                mapOf(
                                    "title" to (item.title ?: ""),
                                    "issued" to (item.issue_date ?: ""),
                                    "face_value" to (item.face_value?.toString() ?: ""),
                                    "denomination" to (item.denomination_name ?: item.denomination_symbol ?: ""),
                                    "catalog_code" to (item.catalog_code ?: item.source_code ?: item.data_source_item_id ?: ""),
                                    "data_source_item_id" to (item.data_source_item_id ?: ""),
                                    "source_ref" to (item.data_source_item_id ?: ""),
                                    "data_source" to (item.source_full_name ?: item.source_code ?: ""),
                                    "data_source_code" to (item.source_code ?: ""),
                                    "country" to (item.country_name ?: ""),
                                    "publisher" to (item.default_catalog_full_name ?: item.default_catalog_name ?: ""),
                                )

                            val model = item.toDomainModel()
                            val contextJson =
                                Json.encodeToJsonElement(
                                    ReferenceItemModel.serializer(),
                                    model,
                                ) as kotlinx.serialization.json.JsonObject

                            val newDetails =
                                DerivedFieldsHelper.applyDerivedFields(
                                    details = detailsObj,
                                    schema = schema,
                                    nativeFields = nativeFields,
                                    itemContext = contextJson,
                                )

                            queries.updateReferenceItem(
                                title = item.title,
                                issue_year = item.issue_year,
                                issue_date = item.issue_date,
                                issue_date_num = item.issue_date_num,
                                face_value = item.face_value,
                                face_value_num = item.face_value_num,
                                denomination_id = item.denomination_id,
                                details = newDetails.toString(),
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

    override fun getSavedDatasets(
        categoryId: String,
        targets: List<String>?,
    ): Flow<List<SavedDatasetModel>> {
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

    override fun getAllSavedDatasetViews(): Flow<List<SavedDatasetViewModel>> {
        return queries.getAllSavedDatasetViews()
            .asFlow()
            .mapToList(dispatcher)
            .map { list -> list.map { it.toDomainModel() } }
    }

    override fun getSavedDatasetViews(
        categoryId: String,
        targets: List<String>?,
    ): Flow<List<SavedDatasetViewModel>> {
        val query =
            if (targets == null) {
                queries.getSavedDatasetViewsByCategory(categoryId)
            } else {
                queries.getSavedDatasetViewsByCategoryAndTarget(categoryId, targets)
            }
        return query
            .asFlow()
            .mapToList(dispatcher)
            .map { list -> list.map { it.toDomainModel() } }
    }

    override suspend fun saveDataset(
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

    override suspend fun deleteDataset(id: String) =
        withContext(dispatcher) {
            queries.deleteSavedDataset(id)
        }

    override suspend fun updateDataset(
        id: String,
        newQueryString: String,
        newSortQuery: String?,
    ) = withContext(dispatcher) {
        val target = determineDatasetTarget(newQueryString, newSortQuery)
        queries.updateSavedDataset(query_string = newQueryString, sort_query = newSortQuery, target = target, id = id)
    }

    override suspend fun renameDataset(
        id: String,
        newName: String,
    ) = withContext(dispatcher) {
        queries.renameSavedDataset(name = newName, id = id)
    }

    override suspend fun getAllReferenceItemImages(): List<ReferenceItemImageModel> {
        return withContext(dispatcher) {
            queries.getAllReferenceItemImages().executeAsList().map { it.toDomainModel() }
        }
    }

    override suspend fun updateReferenceItemImage(
        id: String,
        originalFilename: String?,
        imageData: ByteArray?,
    ) {
        withContext(dispatcher) {
            val bytes = imageData ?: ByteArray(0)
            val hash = bytes.sha256()
            queries.insertImageBlob(hash, bytes)
            queries.updateReferenceItemImage(
                image_hash = hash,
                original_filename = originalFilename,
                id = id,
            )
        }
    }

    override fun insertImage(
        itemId: String,
        imageData: ByteArray?,
        originalFilename: String?,
        imageId: String?,
        isPrimary: Boolean,
        isAltImage: Long,
        sortOrder: Long,
    ): String {
        val newId = imageId ?: generateUuidString()
        val bytes = imageData ?: ByteArray(0)
        val hash = bytes.sha256()
        queries.transaction {
            queries.insertImageBlob(hash, bytes)
            if (isPrimary) {
                queries.clearReferenceItemPrimaryImages(itemId)
            }
            queries.insertReferenceItemImage(
                id = newId,
                reference_item_id = itemId,
                image_hash = hash,
                original_filename = originalFilename,
                is_primary = if (isPrimary) 1 else 0,
                is_alt_image = isAltImage,
                sort_order = sortOrder,
            )
        }
        return newId
    }

    override fun updateImageSortOrder(
        imageId: String,
        sortOrder: Long,
    ) {
        queries.updateImageSortOrder(sortOrder, imageId)
    }

    override fun getImagesForReferenceItem(referenceItemId: String): Flow<List<ReferenceItemImageModel>> {
        return queries.getImagesForReferenceItem(referenceItemId)
            .asFlow()
            .mapToList(dispatcher)
            .map { list -> list.map { it.toDomainModel() } }
    }

    override suspend fun setAltImage(
        imageId: String,
        isAltImage: Boolean,
    ) = withContext(dispatcher) {
        queries.updateImageAltState(if (isAltImage) 1L else 0L, imageId)
    }

    override suspend fun deleteReferenceItemImage(id: String) =
        withContext(dispatcher) {
            queries.deleteReferenceItemImage(id)
        }

    override suspend fun setReferenceItemImagePrimary(
        referenceItemId: String,
        imageId: String,
    ) = withContext(dispatcher) {
        queries.transaction {
            queries.setPrimaryImageForReferenceItem(
                imageId = imageId,
                referenceItemId = referenceItemId,
            )
        }
    }

    override suspend fun normalizeMinorVariantRoots() =
        withContext(dispatcher) {
            queries.transaction {
                val allItems = queries.getAllReferenceItems(9999999, 0).executeAsList()

                // Group items by the original Colnect variant group ID stored in details
                val groupedByColnectId = mutableMapOf<String, MutableList<org.edranor.omnix.database.Reference_item_view>>()

                for (item in allItems) {
                    if (item.details != null) {
                        try {
                            val detailsObj = Json.parseToJsonElement(item.details).jsonObject
                            val groupId =
                                (detailsObj["ColnectGroupId"] as? JsonPrimitive)?.content
                                    ?: (detailsObj["ColnectVariantGroupId"] as? JsonPrimitive)?.content

                            if (!groupId.isNullOrBlank()) {
                                groupedByColnectId.getOrPut(groupId) { mutableListOf() }.add(item)
                            }
                        } catch (e: Exception) {
                            // ignore parsing errors
                        }
                    }
                }

                for ((rootRef, itemsInGroup) in groupedByColnectId) {
                    // Also include the item that literally HAS this Colnect ID as its own dataSourceItemId
                    val currentRootItem = allItems.find { it.data_source_item_id == rootRef }
                    val fullGroup =
                        if (currentRootItem != null && currentRootItem !in itemsInGroup) {
                            itemsInGroup + currentRootItem
                        } else {
                            itemsInGroup
                        }

                    val bestRoot =
                        currentRootItem ?: fullGroup.find {
                            val detailsObj = Json.parseToJsonElement(it.details ?: "{}").jsonObject
                            !detailsObj.containsKey("Variant Year") &&
                                !detailsObj.containsKey("Variant Mint Mark") &&
                                !detailsObj.containsKey("Variant Note") &&
                                !detailsObj.containsKey("Parent Item")
                        } ?: fullGroup.minWithOrNull(
                            compareBy<org.edranor.omnix.database.Reference_item_view>(
                                { it.issue_date_num ?: Long.MAX_VALUE },
                                { it.title.length },
                            ),
                        )

                    if (bestRoot != null) {
                        for (item in fullGroup) {
                            val newRootRef = bestRoot.data_source_item_id
                            val newRootId = bestRoot.data_source_id

                            if (item.minor_variant_root_data_source_item_id != newRootRef) {
                                if (!newRootRef.isNullOrBlank()) {
                                    queries.insertReferenceItemVariant(
                                        reference_item_id = item.id,
                                        variant_type = "MINOR",
                                        root_data_source_id = newRootId,
                                        root_data_source_item_id = newRootRef,
                                    )
                                } else {
                                    queries.deleteReferenceItemVariantByType(
                                        reference_item_id = item.id,
                                        variant_type = "MINOR",
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

    override fun applyDenominationRuleRetroactively(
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
                    val parsedValue = FractionalMath.parseToDouble(item.face_value)
                    if (parsedValue != null) {
                        val multiplied = parsedValue * multiplier
                        newFaceValueNum = multiplied
                        newFaceValueStr =
                            if (asFraction) {
                                FractionalMath.formatFraction(multiplied)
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
                    data_source_id = item.data_source_id,
                    data_source_item_id = item.data_source_item_id,
                    details = item.details,
                )
            }
        }
    }

    override suspend fun getDenominationsByCountryId(countryId: String): List<String> =
        withContext(dispatcher) {
            queries.getCountryDenominations(countryId).executeAsList().mapNotNull { it.name }.sorted()
        }

    override suspend fun getOrCreateDenominationId(
        denom: String,
        countryId: String,
    ): String =
        withContext(dispatcher) {
            val existing = queries.getDenominationByNameAndCountry(denom, countryId).executeAsOneOrNull()
            if (existing != null) {
                existing.id
            } else {
                val newId = "denom_" + generateUuidString()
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

    override fun ensureDataSourceExists(
        id: String,
        name: String,
        code: String?,
    ) {
        queries.insertDataSource(id, name, code)
    }

    override fun getAllDataSources(): List<org.edranor.omnix.database.Data_source> {
        return queries.getAllDataSources().executeAsList()
    }

    override suspend fun getAllPublishers(): List<PublisherModel> =
        withContext(dispatcher) {
            queries.getAllPublishers(10000L, 0L).executeAsList().map { it.toDomainModel() }
        }

    override suspend fun getAllCountries(): List<CountryModel> =
        withContext(dispatcher) {
            queries.getAllCountries(10000L, 0L).executeAsList().map { it.toDomainModel() }
        }

    override fun getOrCreateCountryId(name: String): String {
        val existing = queries.getCountryByName(name).executeAsOneOrNull()
        if (existing != null) return existing.id
        val newId = "co_${name.hashCode().toUInt()}"
        queries.insertCountry(newId, name, null, null)
        return newId
    }

    override fun insertPublisherCode(
        itemId: String,
        catalogId: String,
        code: String,
    ) {
        queries.insertPublisherCode(itemId, catalogId, code)
    }

    override fun inferSchemaKeysFromData(categoryId: String): List<String> {
        val jsonParser = Json { ignoreUnknownKeys = true }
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
                            kotlinx.serialization.json.JsonObject(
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
                            queries.insertReferenceItem(
                                id = model.id,
                                category_id = model.categoryId?.value,
                                country_id = model.countryId?.value,
                                title = model.title,
                                issue_year = model.issueYear,
                                issue_date = model.issueDate,
                                issue_date_num = newIssueDateNum,
                                face_value = model.faceValue,
                                face_value_num = model.faceValueNum,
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

fun ReferenceItemsRepository(
    database: OmnixDatabase,
    driver: app.cash.sqldelight.db.SqlDriver,
    dispatcher: CoroutineDispatcher = Dispatchers.Default,
): ReferenceItemsRepository = ReferenceItemsRepositoryImpl(database, driver, dispatcher)

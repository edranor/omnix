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
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import org.edranor.omnix.core.events.OmnixEvent
import org.edranor.omnix.core.events.OmnixEventBus
import org.edranor.omnix.core.logging.OmnixLogger
import org.edranor.omnix.core.utils.generateUuidString
import org.edranor.omnix.core.utils.getCurrencySymbol
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.domain.query.QueryExpr
import org.edranor.omnix.domain.query.QueryParser
import org.edranor.omnix.domain.repository.DatabaseSettingsRepository
import org.edranor.omnix.domain.utils.FractionalMath
import org.edranor.omnix.feature.catalog.domain.CatalogReference
import org.edranor.omnix.feature.catalog.domain.DataSourceModel
import org.edranor.omnix.feature.catalog.domain.DerivedFieldsHelper
import org.edranor.omnix.feature.catalog.domain.FieldDefinition
import org.edranor.omnix.feature.catalog.domain.PublisherModel
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.catalog.domain.TransformationRule
import org.edranor.omnix.feature.catalog.domain.repository.ReferenceItemsRepository
import org.edranor.omnix.feature.catalog.domain.repository.TransformationRulesRepository
import org.edranor.omnix.feature.catalog.domain.repository.VariantsRepository
import org.edranor.omnix.feature.inventory.data.toDomainModel
import org.edranor.omnix.feature.inventory.domain.InventorySummaryModel
import org.edranor.omnix.feature.referencedata.data.toDomainModel
import org.edranor.omnix.feature.referencedata.domain.CountryModel

typealias ReferenceItemsRepository = org.edranor.omnix.feature.catalog.domain.repository.ReferenceItemsRepository

/**
 * Repository implementation for managing catalog items in the database.
 * Handles CRUD operations, pagination, search, and variants for collectible items.
 */
@Suppress("TooManyFunctions", "LargeClass")
class ReferenceItemsRepositoryImpl(
    private val database: OmnixDatabase,
    private val driver: app.cash.sqldelight.db.SqlDriver,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val variantsRepository: VariantsRepository = VariantsRepository(database, dispatcher),
    private val publishersRepository: PublishersRepository = PublishersRepository(database, dispatcher),
    private val transformationRulesRepository: TransformationRulesRepository =
        TransformationRulesRepository(
            database,
            org.edranor.omnix.data.repository.DatabaseSettingsRepository(database, dispatcher),
            dispatcher,
        ),
    private val eventBus: OmnixEventBus? = null,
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
    ): Flow<List<ReferenceItemModel>> =
        flow {
            val ast = QueryParser(query).parse() ?: QueryExpr.TextSearch(query)
            val builder = DynamicQueryBuilder()
            val whereClause = builder.buildWhereClause(ast, categoryId)
            val orderByClause = builder.buildOrderByClause(sortQuery)
            val fromClause = "FROM reference_item_view"

            val sql = "SELECT DISTINCT id $fromClause $whereClause $orderByClause LIMIT ? OFFSET ?"
            val binds = builder.binds + listOf(limit, offset)

            val ids =
                withContext(dispatcher) {
                    val resultIds = mutableListOf<String>()
                    driver.executeQuery(
                        identifier = null,
                        sql = sql,
                        mapper = { cursor ->
                            while (cursor.next().value) {
                                resultIds.add(cursor.getString(0)!!)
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
                                    is Float -> bindDouble(i, bind.toDouble())
                                    is Boolean -> bindLong(i, if (bind) 1L else 0L)
                                    else -> bindString(i, bind.toString())
                                }
                            }
                        },
                    ).value
                    resultIds
                }

            if (ids.isEmpty()) {
                emit(emptyList())
            } else {
                emitAll(
                    getReferenceItemsByIds(ids).map { list ->
                        val modelsById = list.associateBy { it.id }
                        ids.mapNotNull { modelsById[it] }
                    },
                )
            }
        }

    override fun searchReferenceItemIds(
        query: String,
        categoryId: String?,
        sortQuery: String?,
    ): Flow<List<String>> =
        flow {
            val ast = QueryParser(query).parse() ?: if (query.isNotBlank()) QueryExpr.TextSearch(query) else null
            val builder = DynamicQueryBuilder()
            val whereClause = builder.buildWhereClause(ast, categoryId)
            val orderByClause = builder.buildOrderByClause(sortQuery)
            val fromClause = "FROM reference_item_view"

            val sql = "SELECT DISTINCT id $fromClause $whereClause $orderByClause"
            val binds = builder.binds

            val ids =
                withContext(dispatcher) {
                    val resultIds = mutableListOf<String>()
                    driver.executeQuery(
                        identifier = null,
                        sql = sql,
                        mapper = { cursor ->
                            while (cursor.next().value) {
                                resultIds.add(cursor.getString(0)!!)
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
                                    is Float -> bindDouble(i, bind.toDouble())
                                    is Boolean -> bindLong(i, if (bind) 1L else 0L)
                                    else -> bindString(i, bind.toString())
                                }
                            }
                        },
                    ).value
                    resultIds
                }

            emit(ids)
        }

    override fun getReferenceItemsCount(categoryId: String?): Flow<Long> {
        return queries.getReferenceItemsCount(categoryId)
            .asFlow()
            .mapToOne(dispatcher)
    }

    override fun getItemCountsByCountry(categoryId: String?): Flow<Map<String?, Long>> {
        return queries.getReferenceItemCountsByCountry(categoryId)
            .asFlow()
            .mapToList(dispatcher)
            .map { list ->
                list.associate { it.country_id to it.item_count }
            }
    }

    override fun getItemCountsBySection(categoryId: String?): Flow<Map<String, Long>> {
        return queries.getReferenceItemCountsBySection(categoryId)
            .asFlow()
            .mapToList(dispatcher)
            .map { list ->
                list.associate { it.section_id to it.item_count }
            }
    }

    override fun getItemCountsByCountryAndSection(categoryId: String?): Flow<Map<Pair<String?, String>, Long>> {
        return queries.getReferenceItemCountsByCountryAndSection(categoryId)
            .asFlow()
            .mapToList(dispatcher)
            .map { list ->
                list.associate { (it.country_id to it.section_id) to it.item_count }
            }
    }

    override fun searchReferenceItemsCount(
        query: String,
        categoryId: String?,
    ): Flow<Long> =
        flow {
            val ast = QueryParser(query).parse() ?: QueryExpr.TextSearch(query)
            val builder = DynamicQueryBuilder()
            val whereClause = builder.buildWhereClause(ast, categoryId)
            val fromClause = "FROM reference_item_view"
            val sql = "SELECT COUNT(*) $fromClause $whereClause"
            val binds = builder.binds

            val count =
                withContext(dispatcher) {
                    var resultCount = 0L
                    driver.executeQuery(
                        identifier = null,
                        sql = sql,
                        mapper = { cursor ->
                            if (cursor.next().value) {
                                resultCount = cursor.getLong(0) ?: 0L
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
                                    is Float -> bindDouble(i, bind.toDouble())
                                    is Boolean -> bindLong(i, if (bind) 1L else 0L)
                                    else -> bindString(i, bind.toString())
                                }
                            }
                        },
                    ).value
                    resultCount
                }

            emit(count)
        }

    override fun getReferenceItemById(id: String): Flow<ReferenceItemModel?> {
        return queries.getReferenceItemById(id)
            .asFlow()
            .mapToList(dispatcher)
            .map { list -> list.firstOrNull()?.toDomainModel() }
    }

    override fun getReferenceItemByIdSync(id: String): ReferenceItemModel? {
        return queries.getReferenceItemById(id).executeAsOneOrNull()?.toDomainModel()
    }

    override fun getReferenceItemsByIds(ids: List<String>): Flow<List<ReferenceItemModel>> {
        if (ids.isEmpty()) return flowOf(emptyList())
        val chunks = ids.chunked(500)
        if (chunks.size == 1) {
            return queries.getReferenceItemsByIds(chunks[0])
                .asFlow()
                .mapToList(dispatcher)
                .map { list -> list.map { it.toDomainModel() } }
        }
        val flows =
            chunks.map { chunk ->
                queries.getReferenceItemsByIds(chunk)
                    .asFlow()
                    .mapToList(dispatcher)
                    .map { list -> list.map { it.toDomainModel() } }
            }
        return combine(flows) { chunkLists ->
            chunkLists.flatMap { it }
        }
    }

    override fun getReferenceItemIdBySource(
        sourceId: String,
        sourceRef: String,
    ): String? {
        return queries.getReferenceItemIdBySource(sourceId, sourceRef).executeAsOneOrNull()
    }

    override fun findReferenceItemIdsByImageFilename(fileName: String): List<String> {
        return queries.findReferenceItemIdsByImageFilename(fileName).executeAsList()
    }

    override fun getReferenceItemIdsByDataSourceItemId(sourceRef: String): List<String> {
        return queries.findReferenceItemIdsByDataSourceItemId(sourceRef).executeAsList()
    }

    override fun getReferenceItemsForBulkImageIndex(): List<org.edranor.omnix.feature.catalog.domain.BulkImageReferenceRow> {
        return queries.getReferenceItemsForBulkImageIndex().executeAsList().map { row ->
            org.edranor.omnix.feature.catalog.domain.BulkImageReferenceRow(
                id = row.id,
                dataSourceId = row.data_source_id,
                dataSourceItemId = row.data_source_item_id,
                details = row.details,
            )
        }
    }

    override fun getReferenceItemIdByPublisherCode(
        publisherCode: String,
        codeValue: String,
        countryCode: String?,
        countryName: String?,
        categoryCode: String?,
    ): String? {
        return queries.getReferenceItemIdByPublisherCode(
            publisherCode = publisherCode,
            codeValue = codeValue,
            countryCode = countryCode,
            countryName = countryName,
            categoryCode = categoryCode,
        ).executeAsOneOrNull()
    }

    override fun getReferenceItemIdByNaturalKey(
        countryCode: String?,
        countryName: String?,
        issueYear: Long?,
        title: String?,
        categoryCode: String?,
        faceValue: String?,
        faceValueNum: Double?,
    ): String? {
        return queries.getReferenceItemIdByNaturalKey(
            countryCode = countryCode,
            countryName = countryName,
            issueYear = issueYear,
            title = title,
            categoryCode = categoryCode,
            faceValue = faceValue,
            faceValueNum = faceValueNum,
        ).executeAsOneOrNull()
    }

    override fun findEzEntryReferenceItemId(
        countryCode: String?,
        countryName: String?,
        issueYear: Long?,
        title: String?,
        subject: String?,
        additionalText: String?,
        categoryCode: String?,
        faceValue: String?,
        faceValueNum: Double?,
    ): String? {
        return queries.getReferenceItemIdByEzEntryNaturalKey(
            countryCode = countryCode,
            countryName = countryName,
            issueYear = issueYear,
            title = title,
            subject = subject,
            additionalText = additionalText,
            categoryCode = categoryCode,
            faceValue = faceValue,
            faceValueNum = faceValueNum,
        ).executeAsOneOrNull()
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

    private fun deleteLinkedInventoryForReferenceItem(id: String) {
        queries.deleteInventoryItemFinancialByReferenceItemId(id)
        queries.deleteInventoryItemLocationQuantityByReferenceItemId(id)
        queries.deleteInventoryItemStorefrontByReferenceItemId(id)
        queries.deleteInventoryItemImagesByReferenceItemId(id)
        queries.deleteInventoryItemCertificationByReferenceItemId(id)
        queries.deleteInventoryItemsByReferenceItemId(id)
    }

    override fun deleteReferenceItem(id: String) {
        queries.transaction {
            deleteLinkedInventoryForReferenceItem(id)
            variantsRepository.deleteVariantsForItem(id)
            publishersRepository.deletePublisherCodesForItem(id)
            queries.deleteReferenceItemImages(id)
            queries.deleteReferenceItem(id)
        }
    }

    override fun deleteReferenceItems(ids: List<String>) {
        queries.transaction {
            ids.forEach { id ->
                deleteLinkedInventoryForReferenceItem(id)
                variantsRepository.deleteVariantsForItem(id)
                publishersRepository.deletePublisherCodesForItem(id)
                queries.deleteReferenceItemImages(id)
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
            val sql = "SELECT DISTINCT $column $fromClause $finalWhere ORDER BY $column ASC LIMIT 500"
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
        queries.transaction {
            queries.deleteInventoryItemFinancialByCategoryId(id)
            queries.deleteInventoryItemLocationQuantityByCategoryId(id)
            queries.deleteInventoryItemStorefrontByCategoryId(id)
            queries.deleteInventoryItemImagesByCategoryId(id)
            queries.deleteInventoryItemCertificationByCategoryId(id)
            queries.deleteInventoryItemsByCategoryId(id)
            queries.deleteCategory(id)
        }
    }

    @Suppress("LongParameterList")
    override suspend fun updateReferenceItem(
        id: String,
        title: String?,
        subject: String?,
        issueYear: Long?,
        issueDate: String?,
        issueDateNum: Long?,
        faceValue: String?,
        faceValueNum: Double?,
        faceValueInscription: String?,
        additionalText: String?,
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
        sectionId: String?,
        updateSection: Boolean,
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
                    subject = subject,
                    issue_year = issueYear,
                    issue_date = issueDate,
                    issue_date_num = issueDateNum,
                    face_value = faceValue,
                    face_value_num = calculatedFaceValueNum,
                    face_value_inscription = faceValueInscription,
                    additional_text = additionalText,
                    denomination_id = denominationId,
                    details = detailsJson,
                    id = id,
                )
                if (updateVariants) {
                    variantsRepository.deleteVariantsForItem(id)
                    if (!majorVariantRootSourceRef.isNullOrBlank()) {
                        variantsRepository.insertVariant(
                            referenceItemId = id,
                            variantType = "MAJOR",
                            rootDataSourceId = majorVariantRootSourceId,
                            rootDataSourceItemId = majorVariantRootSourceRef,
                        )
                    }
                    if (!minorVariantRootSourceRef.isNullOrBlank()) {
                        variantsRepository.insertVariant(
                            referenceItemId = id,
                            variantType = "MINOR",
                            rootDataSourceId = minorVariantRootSourceId,
                            rootDataSourceItemId = minorVariantRootSourceRef,
                        )
                    }
                    if (!overprintRootSourceRef.isNullOrBlank()) {
                        variantsRepository.insertVariant(
                            referenceItemId = id,
                            variantType = "OVERPRINT",
                            rootDataSourceId = overprintRootSourceId,
                            rootDataSourceItemId = overprintRootSourceRef,
                        )
                    }
                }
                if (countryId != null) {
                    queries.updateReferenceItemCountry(countryId, id)
                }
                if (updateSection) {
                    queries.updateReferenceItemSection(sectionId, id)
                }
                if (catalogs != null) {
                    publishersRepository.deletePublisherCodesForItem(id)
                    for (catalog in catalogs) {
                        publishersRepository.insertPublisherCode(id, catalog.code, catalog.value)
                    }
                }
                queries.healForSaleValidationByReferenceItem(id)
            }
        }
        eventBus?.emit(OmnixEvent.ItemUpdated(itemId = id))
    }

    override fun updateReferenceItemSection(
        itemId: String,
        sectionId: String?,
    ) {
        queries.updateReferenceItemSection(section_id = sectionId, id = itemId)
        eventBus?.emit(OmnixEvent.ItemUpdated(itemId = itemId))
    }

    override fun resolveSectionId(
        categoryId: String,
        countryId: String?,
        issueDateNum: Long?,
        issueYear: Long?,
    ): String? {
        return queries.resolveSectionForTemporalItem(
            categoryId = categoryId,
            countryId = countryId,
            issueDateNum = issueDateNum,
            issueYear = issueYear,
        ).executeAsOneOrNull()
    }

    override fun getSectionIdByName(
        name: String,
        categoryId: String,
        countryId: String?,
    ): String? {
        return queries.getCatalogSectionByNameAndCategory(
            categoryId = categoryId,
            name = name,
            countryId = countryId,
        ).executeAsOneOrNull()?.id
    }

    override suspend fun backfillSectionIds(categoryId: String?) {
        withContext(dispatcher) {
            try {
                queries.backfillSectionIdsForCategory(categoryId)
            } catch (e: Exception) {
                OmnixLogger.w("ReferenceItemsRepository", "backfillSectionIds skipped due to lock/error: ${e.message}")
            }
        }
    }

    override fun insertReferenceItem(item: ReferenceItemModel) {
        val resolvedSectionId =
            item.sectionId ?: if (item.categoryId != null && (item.issueDateNum != null || item.issueYear != null)) {
                resolveSectionId(
                    categoryId = item.categoryId.value,
                    countryId = item.countryId?.value,
                    issueDateNum = item.issueDateNum,
                    issueYear = item.issueYear,
                )
            } else {
                null
            }

        queries.transaction {
            queries.insertReferenceItemWithSection(
                id = item.id,
                category_id = item.categoryId?.value,
                country_id = item.countryId?.value,
                section_id = resolvedSectionId,
                title = item.title,
                subject = item.subject,
                issue_year = item.issueYear,
                issue_date = item.issueDate,
                issue_date_num = item.issueDateNum,
                face_value = item.faceValue,
                face_value_num = item.faceValueNum,
                face_value_inscription = item.faceValueInscription,
                additional_text = item.additionalText,
                denomination_id = item.denominationId?.value,
                data_source_id = item.dataSourceId?.value,
                data_source_item_id = item.dataSourceItemId,
                details = Json.encodeToString(item.details),
            )
            variantsRepository.deleteVariantsForItem(item.id)
            if (!item.majorVariantRootDataSourceItemId.isNullOrBlank()) {
                variantsRepository.insertVariant(
                    referenceItemId = item.id,
                    variantType = "MAJOR",
                    rootDataSourceId = item.majorVariantRootDataSourceId?.value,
                    rootDataSourceItemId = item.majorVariantRootDataSourceItemId,
                )
            }
            if (!item.minorVariantRootDataSourceItemId.isNullOrBlank()) {
                variantsRepository.insertVariant(
                    referenceItemId = item.id,
                    variantType = "MINOR",
                    rootDataSourceId = item.minorVariantRootDataSourceId?.value,
                    rootDataSourceItemId = item.minorVariantRootDataSourceItemId,
                )
            }
            if (!item.overprintRootDataSourceItemId.isNullOrBlank()) {
                variantsRepository.insertVariant(
                    referenceItemId = item.id,
                    variantType = "OVERPRINT",
                    rootDataSourceId = item.overprintRootDataSourceId?.value,
                    rootDataSourceItemId = item.overprintRootDataSourceItemId,
                )
            }
        }
        eventBus?.emit(OmnixEvent.ItemImported(itemId = item.id, categoryId = item.categoryId?.value))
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
                                    "face_value" to (item.face_value ?: ""),
                                    "denomination" to (item.denomination_name ?: item.denomination_symbol ?: ""),
                                    "catalog_code" to (item.catalog_code ?: item.source_code ?: item.data_source_item_id ?: ""),
                                    "data_source_item_id" to (item.data_source_item_id ?: ""),
                                    "source_ref" to (item.data_source_item_id ?: ""),
                                    "data_source" to (item.source_full_name ?: item.source_code ?: ""),
                                    "data_source_code" to (item.source_code ?: ""),
                                    "country" to (item.country_display_name?.takeIf { it.isNotBlank() } ?: item.country_name ?: ""),
                                    "country_name" to (item.country_name ?: ""),
                                    "country_display_name" to (item.country_display_name?.takeIf { it.isNotBlank() } ?: item.country_name ?: ""),
                                    "country_short_name" to (item.country_short_name ?: ""),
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
                                subject = item.subject,
                                issue_year = item.issue_year,
                                issue_date = item.issue_date,
                                issue_date_num = item.issue_date_num,
                                face_value = item.face_value,
                                face_value_num = item.face_value_num,
                                face_value_inscription = item.face_value_inscription,
                                additional_text = item.additional_text,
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

                queries.insertReferenceItemWithSection(
                    id = item.id,
                    category_id = item.category_id,
                    country_id = item.country_id,
                    section_id = item.section_id,
                    title = item.title,
                    subject = item.subject,
                    issue_year = item.issue_year,
                    issue_date = item.issue_date,
                    issue_date_num = item.issue_date_num,
                    face_value = newFaceValue,
                    face_value_num = finalFaceValueNum,
                    face_value_inscription = item.face_value_inscription,
                    additional_text = item.additional_text,
                    denomination_id = targetDenominationId,
                    data_source_id = item.data_source_id,
                    data_source_item_id = item.data_source_item_id,
                    details = item.details,
                )
            }
        }
    }

    override suspend fun getAllDenominations(): List<String> =
        withContext(dispatcher) {
            queries.getAllDenominations(10000L, 0L)
                .executeAsList()
                .mapNotNull { it.name }
                .filter { it.isNotBlank() }
                .distinct()
                .sorted()
        }

    override suspend fun getDenominationsByCountryId(countryId: String): List<String> =
        withContext(dispatcher) {
            queries.getCountryDenominations(countryId).executeAsList()
                .mapNotNull { it.display_name?.takeIf { d -> d.isNotBlank() } ?: it.name }
                .distinct()
                .sorted()
        }

    override suspend fun getOrCreateDenominationId(
        denom: String,
        countryId: String,
        symbol: String?,
    ): String =
        withContext(dispatcher) {
            val existing =
                queries.getDenominationByNameOrDisplayNameAndCountry(denom, countryId).executeAsOneOrNull()
                    ?: queries.getDenominationByNameAndCountry(denom, countryId).executeAsOneOrNull()
            if (existing != null) {
                existing.id
            } else {
                val newId = "denom_" + generateUuidString()
                queries.insertCountryDenomination(
                    id = newId,
                    country_id = countryId,
                    name = denom,
                    symbol = symbol ?: denom,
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

    override fun getAllDataSources(): List<DataSourceModel> {
        return queries.getAllDataSources().executeAsList().map { it.toDomainModel() }
    }

    override fun getAllDataSourceItemIdsForDataSource(sourceId: String): List<String> {
        return queries.getAllDataSourceItemIdsForDataSource(sourceId).executeAsList().mapNotNull { it.data_source_item_id }
    }

    override suspend fun getAllPublishers(): List<PublisherModel> = publishersRepository.getAllPublishersList()

    override suspend fun getAllCountries(): List<CountryModel> =
        withContext(dispatcher) {
            queries.getAllCountries(10000L, 0L).executeAsList().map { it.toDomainModel() }
        }

    override fun getOrCreateCountryId(name: String): String {
        val existing = queries.getCountryByName(name).executeAsOneOrNull()
        if (existing != null) return existing.id
        val newId = "co_${name.hashCode().toUInt()}"
        val defaultChannel = org.edranor.omnix.feature.referencedata.data.resolveDefaultCountryChannel(name, null)
        queries.insertCountryWithChannel(newId, name, null, name, defaultChannel)
        return newId
    }

    override fun insertPublisherCode(
        itemId: String,
        catalogId: String,
        code: String,
    ) {
        publishersRepository.insertPublisherCode(itemId, catalogId, code)
    }

    override fun deletePublisherCodesForItem(itemId: String) {
        publishersRepository.deletePublisherCodesForItem(itemId)
    }

    override fun deletePublisherCode(
        itemId: String,
        publisherId: String,
    ) {
        publishersRepository.deletePublisherCode(itemId, publisherId)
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

    override suspend fun reapplyFormattingRules(rules: List<TransformationRule>) {
        transformationRulesRepository.reapplyFormattingRules(rules)
    }

    override suspend fun setBaseCurrency(currencyCode: String) {
        val clean = currencyCode.trim().uppercase()
        if (clean.isBlank()) return
        withContext(dispatcher) {
            database.transaction {
                queries.clearBaseCurrency()
                val existing = queries.getCurrencyRateByCode(clean).executeAsOneOrNull()
                if (existing != null) {
                    queries.setBaseCurrency(clean)
                } else {
                    val symbol = getCurrencySymbol(clean)
                    val name =
                        when (clean) {
                            "GBP" -> "British Pound"
                            "EUR" -> "Euro"
                            "USD" -> "US Dollar"
                            "CAD" -> "Canadian Dollar"
                            "AUD" -> "Australian Dollar"
                            "CHF" -> "Swiss Franc"
                            "JPY" -> "Japanese Yen"
                            else -> clean
                        }
                    queries.insertCurrencyRate(
                        code = clean,
                        name = name,
                        symbol = symbol,
                        rate_to_base = 1.0,
                        is_base = 1L,
                    )
                }
            }
        }
    }
}

/**
 * Factory function for creating a [ReferenceItemsRepository] instance.
 *
 * @param database Omnix database instance.
 * @param driver SQLDelight driver instance.
 * @param dispatcher Coroutine dispatcher for database operations.
 * @param variantsRepository Repository for managing variants.
 * @param publishersRepository Repository for managing publishers.
 * @param transformationRulesRepository Repository for managing transformation rules.
 * @param eventBus Optional event bus for emitting domain events.
 * @return Fully configured [ReferenceItemsRepository].
 */
@Suppress("FunctionNaming", "ktlint:standard:function-naming")
fun ReferenceItemsRepository(
    database: OmnixDatabase,
    driver: app.cash.sqldelight.db.SqlDriver,
    dispatcher: CoroutineDispatcher = Dispatchers.IO,
    variantsRepository: VariantsRepository = VariantsRepository(database, dispatcher),
    publishersRepository: PublishersRepository = PublishersRepository(database, dispatcher),
    transformationRulesRepository: TransformationRulesRepository =
        TransformationRulesRepository(
            database,
            org.edranor.omnix.data.repository.DatabaseSettingsRepository(database, dispatcher),
            dispatcher,
        ),
    eventBus: OmnixEventBus? = null,
): ReferenceItemsRepositoryImpl =
    ReferenceItemsRepositoryImpl(
        database = database,
        driver = driver,
        dispatcher = dispatcher,
        variantsRepository = variantsRepository,
        publishersRepository = publishersRepository,
        transformationRulesRepository = transformationRulesRepository,
        eventBus = eventBus,
    )

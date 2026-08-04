package org.edranor.timbrix.shared.domain

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.coroutines.mapToOne
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import org.edranor.timbrix.shared.db.TimbrixDatabase

class CatalogItemsRepository(
    private val database: TimbrixDatabase,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
) {
    private val queries = database.collectiblesQueries

    fun getCatalogItemsPaged(
        limit: Long,
        offset: Long,
        categoryId: String? = null,
    ): Flow<List<CatalogItemModel>> {
        return queries.getCatalogItemsPaged(categoryId = categoryId, limit = limit, offset = offset)
            .asFlow()
            .mapToList(dispatcher)
            .map { list -> list.map { it.toDomainModel() } }
    }

    fun getAllCatalogItems(
        limit: Long = 1000,
        offset: Long = 0,
    ): Flow<List<CatalogItemModel>> {
        return queries.getAllCatalogItems(limit, offset)
            .asFlow()
            .mapToList(dispatcher)
            .map { list -> list.map { it.toDomainModel() } }
    }

    fun searchCatalogItemsPaged(
        query: String,
        limit: Long,
        offset: Long,
        categoryId: String? = null,
    ): Flow<List<CatalogItemModel>> {
        return queries.searchCatalogItemsPaged(categoryId = categoryId, query = query, limit = limit, offset = offset)
            .asFlow()
            .mapToList(dispatcher)
            .map { list -> list.map { it.toDomainModel() } }
    }

    fun getCatalogItemsCount(categoryId: String? = null): Flow<Long> {
        return queries.getCatalogItemsCount(categoryId)
            .asFlow()
            .mapToOne(dispatcher)
    }

    fun searchCatalogItemsCount(
        query: String,
        categoryId: String? = null,
    ): Flow<Long> {
        return queries.searchCatalogItemsCount(categoryId, query)
            .asFlow()
            .mapToOne(dispatcher)
    }

    fun getCatalogItemById(id: String): Flow<CatalogItemModel?> {
        return queries.getCatalogItemById(id)
            .asFlow()
            .mapToList(dispatcher)
            .map { list -> list.firstOrNull()?.toDomainModel() }
    }

    fun getMinorVariants(
        rootColnectId: String,
        limit: Long = 1000,
        offset: Long = 0,
    ): Flow<List<CatalogItemModel>> {
        return queries.getMinorVariants(rootColnectId, limit, offset)
            .asFlow()
            .mapToList(dispatcher)
            .map { list -> list.map { it.toDomainModel() } }
    }

    fun getMajorVariants(
        rootColnectId: String,
        limit: Long = 1000,
        offset: Long = 0,
    ): Flow<List<CatalogItemModel>> {
        return queries.getMajorVariants(rootColnectId, limit, offset)
            .asFlow()
            .mapToList(dispatcher)
            .map { list -> list.map { it.toDomainModel() } }
    }

    fun getOverprintVariants(
        rootColnectId: String,
        limit: Long = 1000,
        offset: Long = 0,
    ): Flow<List<CatalogItemModel>> {
        return queries.getOverprintVariants(rootColnectId, limit, offset)
            .asFlow()
            .mapToList(dispatcher)
            .map { list -> list.map { it.toDomainModel() } }
    }

    fun getPhysicalItemsForCatalogItem(catalogItemId: String): Flow<List<org.edranor.timbrix.shared.db.Physical_item>> {
        return queries.getPhysicalItemsForCatalogItem(catalogItemId)
            .asFlow()
            .mapToList(dispatcher)
    }

    suspend fun getDistinctDetailKeys(categoryId: String? = null): List<String> =
        kotlinx.coroutines.withContext(dispatcher) {
            val detailsList = queries.getAllCatalogItemDetails(categoryId).executeAsList()
            val keys = mutableSetOf<String>()
            detailsList.forEach { detailsJson ->
                try {
                    val obj = Json.parseToJsonElement(detailsJson).jsonObject
                    keys.addAll(obj.keys)
                } catch (e: kotlin.coroutines.cancellation.CancellationException) {
                    throw e
                } catch (e: Exception) {
                    // Ignore malformed JSON
                }
            }
            keys.toList().sorted()
        }

    fun insertCatalogItem(item: CatalogItemModel) {
        queries.insertCatalogItem(
            id = item.id,
            category_id = item.categoryId,
            country_id = item.countryId,
            title = item.title,
            issue_year = item.issueYear,
            issue_date = item.issueDate,
            face_value = item.faceValue,
            denomination_id = item.denominationId,
            colnect_id = item.colnectId,
            major_variant_root_colnect_id = item.majorVariantRootColnectId,
            minor_variant_root_colnect_id = item.minorVariantRootColnectId,
            overprint_root_colnect_id = item.overprintRootColnectId,
            details = item.details.toString(),
        )
    }

    fun insertCatalogCode(
        itemId: String,
        catalogId: String,
        codeValue: String,
    ) {
        queries.insertCatalogCode(itemId, catalogId, codeValue)
    }

    fun transaction(block: () -> Unit) {
        database.transaction {
            block()
        }
    }

    fun applyDenominationRuleRetroactively(
        sourceDenominationId: String,
        targetDenominationId: String,
        multiplier: Double,
    ) {
        transaction {
            // Find all items
            val items = queries.getItemsByDenominationId(sourceDenominationId).executeAsList()
            for (item in items) {
                var finalFaceValue = item.face_value
                if (finalFaceValue != null) {
                    val parsed = org.edranor.timbrix.shared.domain.utils.FractionalMath.parseToDouble(finalFaceValue)
                    if (parsed != null) {
                        val newVal = parsed * multiplier
                        finalFaceValue = org.edranor.timbrix.shared.domain.utils.FractionalMath.formatFraction(newVal)
                    }
                }

                // Update item
                queries.insertCatalogItem(
                    id = item.id,
                    category_id = item.category_id,
                    country_id = item.country_id,
                    title = item.title,
                    issue_year = item.issue_year,
                    issue_date = item.issue_date,
                    face_value = finalFaceValue,
                    denomination_id = targetDenominationId,
                    colnect_id = item.colnect_id,
                    major_variant_root_colnect_id = item.major_variant_root_colnect_id,
                    minor_variant_root_colnect_id = item.minor_variant_root_colnect_id,
                    overprint_root_colnect_id = item.overprint_root_colnect_id,
                    details = item.details,
                )
            }

            // Delete old denomination
            queries.deleteCountryDenomination(sourceDenominationId)
        }
    }
}

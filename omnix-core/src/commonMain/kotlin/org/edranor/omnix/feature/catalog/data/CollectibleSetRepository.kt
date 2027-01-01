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

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.coroutines.mapToOneOrNull
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.edranor.omnix.core.utils.generateUuidString
import org.edranor.omnix.database.Collectible_set_view
import org.edranor.omnix.database.GetCollectibleSetItems
import org.edranor.omnix.database.GetValuationsForSet
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.catalog.domain.CollectibleSetItemComparator
import org.edranor.omnix.feature.catalog.domain.CollectibleSetItemModel
import org.edranor.omnix.feature.catalog.domain.CollectibleSetModel
import org.edranor.omnix.feature.catalog.domain.CollectibleSetValuationModel
import org.edranor.omnix.feature.catalog.domain.SetDiscoveryEngine
import org.edranor.omnix.feature.catalog.domain.SuggestedSetCandidate
import org.edranor.omnix.feature.catalog.domain.repository.CollectibleSetRepository
import org.edranor.omnix.feature.catalog.domain.repository.ReferenceItemsRepository
import org.edranor.omnix.feature.catalog.domain.repository.SavedDatasetsRepository

typealias CollectibleSetRepository = org.edranor.omnix.feature.catalog.domain.repository.CollectibleSetRepository

/**
 * Implementation of [CollectibleSetRepository] using SQLDelight and SQLite.
 *
 * @param database Omnix database instance.
 * @param dispatcher Coroutine dispatcher for database queries.
 * @param savedDatasetsRepository Optional repository for loading saved dataset filters.
 * @param referenceItemsRepository Optional repository for querying reference items matching dataset queries.
 */
class CollectibleSetRepositoryImpl(
    private val database: OmnixDatabase,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val savedDatasetsRepository: SavedDatasetsRepository? = null,
    private val referenceItemsRepository: ReferenceItemsRepository? = null,
) : CollectibleSetRepository {
    private val queries = database.collectiblesQueries
    private val discoveryEngine =
        SetDiscoveryEngine(
            database = database,
            savedDatasetsRepository = savedDatasetsRepository,
            referenceItemsRepository = referenceItemsRepository,
        )

    override fun getAllSets(): Flow<List<CollectibleSetModel>> =
        queries.getAllCollectibleSets()
            .asFlow()
            .mapToList(dispatcher)
            .map { list -> list.map { it.toDomainModel() } }

    override fun getSetsByCategory(categoryId: String): Flow<List<CollectibleSetModel>> =
        queries.getCollectibleSetsByCategory(categoryId)
            .asFlow()
            .mapToList(dispatcher)
            .map { list -> list.map { it.toDomainModel() } }

    override fun getSetById(id: String): Flow<CollectibleSetModel?> =
        queries.getCollectibleSetById(id)
            .asFlow()
            .mapToOneOrNull(dispatcher)
            .map { it?.toDomainModel() }

    override fun getSubSetsByParentId(parentId: String): Flow<List<CollectibleSetModel>> =
        queries.getCollectibleSubSetsByParentId(parentId)
            .asFlow()
            .mapToList(dispatcher)
            .map { list -> list.map { it.toDomainModel() } }

    override suspend fun saveSet(set: CollectibleSetModel): String =
        withContext(dispatcher) {
            val id = if (set.id.isBlank()) generateUuidString() else set.id
            val normalizedSetType = CollectibleSetModel.normalizeSetType(set.setType)
            val existing = queries.getCollectibleSetById(id).executeAsOneOrNull()
            if (existing != null) {
                queries.updateCollectibleSet(
                    category_id = set.categoryId,
                    country_id = set.countryId,
                    parent_set_id = set.parentSetId,
                    name = set.name,
                    code = set.code,
                    set_type = normalizedSetType,
                    description = set.description,
                    start_year = set.startYear,
                    end_year = set.endYear,
                    expected_items_count = set.expectedItemsCount,
                    is_auto_discovered = if (set.isAutoDiscovered) 1L else 0L,
                    is_imported = if (set.isImported) 1L else 0L,
                    id = id,
                )
            } else {
                queries.insertCollectibleSet(
                    id = id,
                    category_id = set.categoryId,
                    country_id = set.countryId,
                    parent_set_id = set.parentSetId,
                    name = set.name,
                    code = set.code,
                    set_type = normalizedSetType,
                    description = set.description,
                    start_year = set.startYear,
                    end_year = set.endYear,
                    expected_items_count = set.expectedItemsCount,
                    is_auto_discovered = if (set.isAutoDiscovered) 1L else 0L,
                    is_imported = if (set.isImported) 1L else 0L,
                )
            }
            database.valuationQueries.updateCollectibleSetPremiumPercent(
                premiumPercent = set.completeSetPremiumPercent?.coerceAtLeast(0.0),
                setId = id,
            )
            if (set.sectionId != null) {
                queries.updateReferenceItemsSectionBySetId(
                    sectionId = set.sectionId,
                    setId = id,
                )
            }
            id
        }

    override suspend fun deleteSet(id: String) =
        withContext(dispatcher) {
            database.transaction {
                queries.clearCollectibleSetItems(id)
                queries.deleteValuationsForSet(id)
                queries.deleteCollectibleSet(id)
            }
        }

    override suspend fun mergeSets(
        targetSetId: String,
        sourceSetId: String,
        preserveTargetMetadata: Boolean,
    ) = withContext(dispatcher) {
        if (targetSetId == sourceSetId) return@withContext
        database.transaction {
            val targetSet = queries.getCollectibleSetById(targetSetId).executeAsOneOrNull() ?: return@transaction
            val sourceSet = queries.getCollectibleSetById(sourceSetId).executeAsOneOrNull() ?: return@transaction

            val targetItems = queries.getCollectibleSetItems(targetSetId).executeAsList()
            val targetItemIds = targetItems.map { it.reference_item_id }.toSet()
            val sourceItems = queries.getCollectibleSetItems(sourceSetId).executeAsList()

            var maxSeq = targetItems.maxOfOrNull { it.sequence_order } ?: 0L

            for (item in sourceItems) {
                if (item.reference_item_id !in targetItemIds) {
                    maxSeq++
                    queries.insertCollectibleSetItem(
                        set_id = targetSetId,
                        reference_item_id = item.reference_item_id,
                        sequence_order = maxSeq,
                    )
                }
            }

            if (!preserveTargetMetadata) {
                queries.updateCollectibleSet(
                    category_id = targetSet.category_id,
                    country_id = sourceSet.country_id ?: targetSet.country_id,
                    parent_set_id = sourceSet.parent_set_id ?: targetSet.parent_set_id,
                    name = sourceSet.name,
                    code = sourceSet.code ?: targetSet.code,
                    set_type = sourceSet.set_type,
                    description = sourceSet.description ?: targetSet.description,
                    start_year = sourceSet.start_year ?: targetSet.start_year,
                    end_year = sourceSet.end_year ?: targetSet.end_year,
                    expected_items_count =
                        maxOf(
                            targetSet.expected_items_count ?: 0L,
                            sourceSet.expected_items_count ?: 0L,
                        ).takeIf { it > 0 },
                    is_auto_discovered = 0L,
                    is_imported = targetSet.is_imported,
                    id = targetSetId,
                )
            } else {
                val totalItems = (targetItemIds + sourceItems.map { it.reference_item_id }).size.toLong()
                val expectedCount = maxOf(targetSet.expected_items_count ?: 0L, sourceSet.expected_items_count ?: 0L, totalItems)
                if (expectedCount > (targetSet.expected_items_count ?: 0L)) {
                    queries.updateCollectibleSet(
                        category_id = targetSet.category_id,
                        country_id = targetSet.country_id,
                        parent_set_id = targetSet.parent_set_id,
                        name = targetSet.name,
                        code = targetSet.code,
                        set_type = targetSet.set_type,
                        description = targetSet.description,
                        start_year = targetSet.start_year,
                        end_year = targetSet.end_year,
                        expected_items_count = expectedCount,
                        is_auto_discovered = 0L,
                        is_imported = targetSet.is_imported,
                        id = targetSetId,
                    )
                }
            }

            val childSubSets = queries.getCollectibleSubSetsByParentId(sourceSetId).executeAsList()
            for (child in childSubSets) {
                queries.updateCollectibleSet(
                    category_id = child.category_id,
                    country_id = child.country_id,
                    parent_set_id = targetSetId,
                    name = child.name,
                    code = child.code,
                    set_type = child.set_type,
                    description = child.description,
                    start_year = child.start_year,
                    end_year = child.end_year,
                    expected_items_count = child.expected_items_count,
                    is_auto_discovered = child.is_auto_discovered,
                    is_imported = child.is_imported,
                    id = child.id,
                )
            }

            queries.clearCollectibleSetItems(sourceSetId)
            queries.deleteValuationsForSet(sourceSetId)
            queries.deleteCollectibleSet(sourceSetId)
        }
    }

    override fun getSetItems(setId: String): Flow<List<CollectibleSetItemModel>> =
        queries.getCollectibleSetItems(setId)
            .asFlow()
            .mapToList(dispatcher)
            .map { list -> list.map { it.toDomainModel() }.sortedWith(CollectibleSetItemComparator) }

    override suspend fun setItems(
        setId: String,
        itemIds: List<String>,
    ) = withContext(dispatcher) {
        database.transaction {
            queries.clearCollectibleSetItems(setId)
            itemIds.forEachIndexed { index, itemId ->
                queries.insertCollectibleSetItem(
                    set_id = setId,
                    reference_item_id = itemId,
                    sequence_order = index.toLong(),
                )
            }
        }
    }

    override suspend fun assignSectionToSetItems(
        setId: String,
        sectionId: String?,
    ) {
        withContext(dispatcher) {
            queries.updateReferenceItemsSectionBySetId(
                sectionId = sectionId,
                setId = setId,
            )
        }
    }

    override suspend fun addItemToSet(
        setId: String,
        referenceItemId: String,
        sequenceOrder: Long,
    ) = withContext(dispatcher) {
        database.transaction {
            val existingSet = queries.getCollectibleSetById(setId).executeAsOneOrNull()
            val existingSectionId = existingSet?.section_id

            queries.insertCollectibleSetItem(
                set_id = setId,
                reference_item_id = referenceItemId,
                sequence_order = sequenceOrder,
            )
            val item = queries.getReferenceItemById(referenceItemId).executeAsOneOrNull()
            if (item != null && item.section_id == null && existingSectionId != null) {
                queries.updateReferenceItemSection(
                    section_id = existingSectionId,
                    id = referenceItemId,
                )
            }
        }
    }

    override suspend fun removeItemFromSet(
        setId: String,
        referenceItemId: String,
    ) {
        withContext(dispatcher) {
            queries.removeCollectibleSetItem(
                set_id = setId,
                reference_item_id = referenceItemId,
            )
        }
    }

    override fun getSetsForReferenceItem(referenceItemId: String): Flow<List<CollectibleSetModel>> =
        queries.getSetsForReferenceItem(referenceItemId)
            .asFlow()
            .mapToList(dispatcher)
            .map { list -> list.map { it.toDomainModel() } }

    override fun getValuationsForSet(setId: String): Flow<List<CollectibleSetValuationModel>> =
        queries.getValuationsForSet(setId)
            .asFlow()
            .mapToList(dispatcher)
            .map { list -> list.map { it.toDomainModel() } }

    override suspend fun saveValuation(valuation: CollectibleSetValuationModel): String =
        withContext(dispatcher) {
            val id = if (valuation.id.isBlank()) generateUuidString() else valuation.id
            val dateNum =
                valuation.valuationDateNum
                    ?: valuation.valuationDate.replace("-", "").toLongOrNull()
            queries.insertCollectibleSetValuation(
                id = id,
                set_id = valuation.setId,
                condition_id = valuation.conditionId,
                publisher_id = valuation.publisherId,
                valuation_date = valuation.valuationDate,
                valuation_date_num = dateNum,
                price = valuation.price,
                currency = valuation.currency,
                valuation_type = valuation.valuationType,
                distribution_mode = valuation.distributionMode,
                notes = valuation.notes,
            )
            id
        }

    override suspend fun deleteValuation(id: String) {
        withContext(dispatcher) {
            queries.deleteCollectibleSetValuation(id)
        }
    }

    override suspend fun discoverCandidates(
        categoryId: String?,
        onProgress: (suspend (String) -> Unit)?,
    ): List<SuggestedSetCandidate> =
        withContext(dispatcher) {
            discoveryEngine.discoverCandidates(categoryId, onProgress)
        }

    override suspend fun confirmDiscoveredSet(
        candidate: SuggestedSetCandidate,
        confirmedItemIds: List<String>,
    ): CollectibleSetModel =
        withContext(dispatcher) {
            val setId = generateUuidString()
            val newSet =
                CollectibleSetModel(
                    id = setId,
                    categoryId = candidate.categoryId,
                    countryId = candidate.countryId,
                    name = candidate.name,
                    setType = candidate.setType,
                    description = candidate.description,
                    startYear = candidate.startYear,
                    endYear = candidate.endYear,
                    expectedItemsCount = confirmedItemIds.size.toLong(),
                    isAutoDiscovered = true,
                )
            database.transaction {
                queries.insertCollectibleSet(
                    id = setId,
                    category_id = newSet.categoryId,
                    country_id = newSet.countryId,
                    name = newSet.name,
                    code = newSet.code,
                    set_type = newSet.setType,
                    description = newSet.description,
                    start_year = newSet.startYear,
                    end_year = newSet.endYear,
                    expected_items_count = newSet.expectedItemsCount,
                    is_auto_discovered = 1L,
                    is_imported = 0L,
                    parent_set_id = newSet.parentSetId,
                )
                confirmedItemIds.forEachIndexed { index, itemId ->
                    queries.insertCollectibleSetItem(
                        set_id = setId,
                        reference_item_id = itemId,
                        sequence_order = index.toLong(),
                    )
                }
            }
            newSet.copy(memberItemsCount = confirmedItemIds.size.toLong())
        }

    override suspend fun confirmAllDiscoveredSets(candidates: List<Pair<SuggestedSetCandidate, List<String>>>): List<CollectibleSetModel> =
        withContext(dispatcher) {
            val createdSets = mutableListOf<CollectibleSetModel>()
            database.transaction {
                for ((candidate, confirmedItemIds) in candidates) {
                    val setId = generateUuidString()
                    val newSet =
                        CollectibleSetModel(
                            id = setId,
                            categoryId = candidate.categoryId,
                            countryId = candidate.countryId,
                            name = candidate.name,
                            setType = candidate.setType,
                            description = candidate.description,
                            startYear = candidate.startYear,
                            endYear = candidate.endYear,
                            expectedItemsCount = confirmedItemIds.size.toLong(),
                            isAutoDiscovered = true,
                        )
                    queries.insertCollectibleSet(
                        id = setId,
                        category_id = newSet.categoryId,
                        country_id = newSet.countryId,
                        name = newSet.name,
                        code = newSet.code,
                        set_type = newSet.setType,
                        description = newSet.description,
                        start_year = newSet.startYear,
                        end_year = newSet.endYear,
                        expected_items_count = newSet.expectedItemsCount,
                        is_auto_discovered = 1L,
                        is_imported = 0L,
                        parent_set_id = newSet.parentSetId,
                    )
                    confirmedItemIds.forEachIndexed { index, itemId ->
                        queries.insertCollectibleSetItem(
                            set_id = setId,
                            reference_item_id = itemId,
                            sequence_order = index.toLong(),
                        )
                    }
                    createdSets.add(newSet.copy(memberItemsCount = confirmedItemIds.size.toLong()))
                }
            }
            createdSets
        }

    override suspend fun applyAllocatedValuationsToPriceHistory(
        setId: String,
        allocatedValues: Map<String, Double>,
        valuation: CollectibleSetValuationModel,
        setName: String,
    ): Int =
        withContext(dispatcher) {
            var count = 0
            val catalogSource = "Allocated from set: $setName"
            val conditionCode =
                valuation.conditionCode?.takeIf { it.isNotBlank() }
                    ?: valuation.conditionId?.let { cid ->
                        queries.getAllConditions(1000L, 0L).executeAsList().firstOrNull { it.id == cid }?.code
                    }
            val marketState =
                org.edranor.omnix.feature.valuation.domain.ValuationWorkbenchEngine
                    .inferMarketStateFromCondition(conditionCode)
                    ?: conditionCode?.trim()?.lowercase()?.takeIf { it.isNotEmpty() }
                    ?: org.edranor.omnix.feature.valuation.domain.ValuationTriageEngine.DEFAULT_MARKET_STATE
            database.transaction {
                allocatedValues.forEach { (refItemId, price) ->
                    database.valuationQueries.deleteCatalogBaselinesByItemAndSource(
                        referenceItemId = refItemId,
                        catalogSource = catalogSource,
                    )
                    database.valuationQueries.upsertCatalogBaseline(
                        id = generateUuidString(),
                        referenceItemId = refItemId,
                        marketState = marketState,
                        catalogValue = price,
                        currencyCode = valuation.currency,
                        catalogSource = catalogSource,
                    )
                    count++
                }
            }
            count
        }
}

private fun Collectible_set_view.toDomainModel() =
    CollectibleSetModel(
        id = id,
        categoryId = category_id,
        countryId = country_id,
        sectionId = section_id,
        parentSetId = parent_set_id,
        name = name,
        code = code,
        setType = set_type,
        description = description,
        startYear = start_year,
        endYear = end_year,
        expectedItemsCount = expected_items_count,
        completeSetPremiumPercent = complete_set_premium_percent,
        isAutoDiscovered = is_auto_discovered == 1L,
        isImported = is_imported == 1L,
        createdAt = created_at,
        categoryName = category_name,
        categoryCode = category_code,
        countryName = country_name,
        countryCode = country_code,
        countryDisplayName = country_display_name,
        sectionName = section_name,
        sectionDisplayName = section_display_name,
        parentSetName = parent_set_name,
        memberItemsCount = member_items_count,
        ownedItemsCount = owned_items_count,
        latestValuationPrice = latest_valuation_price,
        latestValuationCurrency = latest_valuation_currency,
        latestValuationDate = latest_valuation_date,
        latestDistributionMode = latest_distribution_mode,
    )

private fun GetCollectibleSetItems.toDomainModel() =
    CollectibleSetItemModel(
        setId = set_id,
        referenceItemId = reference_item_id,
        sequenceOrder = sequence_order,
        title = title,
        issueYear = issue_year,
        issueDate = issue_date,
        issueDateNum = issue_date_num,
        faceValue = face_value,
        faceValueNum = face_value_num,
        details = details,
        catalogCode = catalog_code,
        denominationSymbol = denomination_symbol,
        denominationIsSymbolPrefix = denomination_is_symbol_prefix,
        catalogPrice = catalog_price,
        catalogCurrency = catalog_currency,
        ownedQuantity = owned_quantity,
        primaryImage = primary_image_path,
        images = all_images_string.split("|||").filter { it.isNotBlank() },
    )

private fun GetValuationsForSet.toDomainModel() =
    CollectibleSetValuationModel(
        id = id,
        setId = set_id,
        conditionId = condition_id,
        conditionCode = condition_code,
        conditionName = condition_name,
        publisherId = publisher_id,
        publisherName = publisher_name,
        valuationDate = valuation_date,
        valuationDateNum = valuation_date_num,
        price = price,
        currency = currency,
        valuationType = valuation_type,
        distributionMode = distribution_mode,
        notes = notes,
        createdAt = created_at,
    )

/**
 * Factory function creating a [CollectibleSetRepository] instance.
 *
 * @param database Omnix database instance.
 * @param dispatcher Coroutine dispatcher for database queries.
 * @param savedDatasetsRepository Optional repository for loading saved dataset filters.
 * @param referenceItemsRepository Optional repository for querying reference items matching dataset queries.
 */
fun CollectibleSetRepository(
    database: OmnixDatabase,
    dispatcher: CoroutineDispatcher = Dispatchers.Default,
    savedDatasetsRepository: SavedDatasetsRepository? = null,
    referenceItemsRepository: ReferenceItemsRepository? = null,
): CollectibleSetRepository =
    CollectibleSetRepositoryImpl(
        database = database,
        dispatcher = dispatcher,
        savedDatasetsRepository = savedDatasetsRepository,
        referenceItemsRepository = referenceItemsRepository,
    )

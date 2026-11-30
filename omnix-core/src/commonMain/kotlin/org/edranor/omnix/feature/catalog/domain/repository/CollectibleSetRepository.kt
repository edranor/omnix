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

package org.edranor.omnix.feature.catalog.domain.repository

import kotlinx.coroutines.flow.Flow
import org.edranor.omnix.feature.catalog.domain.CollectibleSetItemModel
import org.edranor.omnix.feature.catalog.domain.CollectibleSetModel
import org.edranor.omnix.feature.catalog.domain.CollectibleSetValuationModel
import org.edranor.omnix.feature.catalog.domain.SuggestedSetCandidate

/**
 * Domain interface for managing collectible sets, member items, valuations, and discovery.
 */
interface CollectibleSetRepository {
    /**
     * Observes all collectible sets ordered by name.
     */
    fun getAllSets(): Flow<List<CollectibleSetModel>>

    /**
     * Observes collectible sets belonging to a specific category.
     *
     * @param categoryId Category identifier.
     */
    fun getSetsByCategory(categoryId: String): Flow<List<CollectibleSetModel>>

    /**
     * Observes a specific collectible set by its identifier.
     *
     * @param id Set identifier.
     */
    fun getSetById(id: String): Flow<CollectibleSetModel?>

    /**
     * Observes direct child sub-sets belonging to a parent set.
     *
     * @param parentId Parent set identifier.
     */
    fun getSubSetsByParentId(parentId: String): Flow<List<CollectibleSetModel>> = kotlinx.coroutines.flow.flowOf(emptyList())

    /**
     * Persists a new or updated collectible set.
     *
     * @param set The set model to save.
     * @return The ID of the saved set.
     */
    suspend fun saveSet(set: CollectibleSetModel): String

    /**
     * Deletes a collectible set and all its associations.
     *
     * @param id The set identifier.
     */
    suspend fun deleteSet(id: String)

    /**
     * Merges two collectible sets into one.
     * All reference items from [sourceSetId] are transferred to [targetSetId], avoiding duplicate items.
     * Child sub-sets are reassigned to [targetSetId].
     * [sourceSetId] is then deleted.
     *
     * @param targetSetId ID of the surviving target set.
     * @param sourceSetId ID of the set being merged and deleted.
     * @param preserveTargetMetadata If true, target set's metadata is preserved. If false, source set's metadata is used.
     */
    suspend fun mergeSets(
        targetSetId: String,
        sourceSetId: String,
        preserveTargetMetadata: Boolean = true,
    )

    /**
     * Observes member reference items and their inventory ownership status for a set.
     *
     * @param setId Set identifier.
     */
    fun getSetItems(setId: String): Flow<List<CollectibleSetItemModel>>

    /**
     * Replaces the entire member list of a set with the specified reference item IDs.
     *
     * @param setId Target set identifier.
     * @param itemIds Ordered list of reference item IDs.
     */
    suspend fun setItems(
        setId: String,
        itemIds: List<String>,
    )

    /**
     * Batch assigns a catalog section to all member items of a set.
     *
     * @param setId Target set identifier.
     * @param sectionId Section identifier to assign, or null to clear section from all member items.
     */
    suspend fun assignSectionToSetItems(
        setId: String,
        sectionId: String?,
    )

    /**
     * Adds an individual item to a set.
     *
     * @param setId Set identifier.
     * @param referenceItemId Reference item identifier.
     * @param sequenceOrder Optional ordering sequence.
     */
    suspend fun addItemToSet(
        setId: String,
        referenceItemId: String,
        sequenceOrder: Long = 0,
    )

    /**
     * Removes an individual item from a set.
     *
     * @param setId Set identifier.
     * @param referenceItemId Reference item identifier.
     */
    suspend fun removeItemFromSet(
        setId: String,
        referenceItemId: String,
    )

    /**
     * Observes all sets to which a specific reference item belongs.
     *
     * @param referenceItemId Reference item identifier.
     */
    fun getSetsForReferenceItem(referenceItemId: String): Flow<List<CollectibleSetModel>>

    /**
     * Observes valuation records for a specific set.
     *
     * @param setId Set identifier.
     */
    fun getValuationsForSet(setId: String): Flow<List<CollectibleSetValuationModel>>

    /**
     * Saves a valuation record for a set.
     *
     * @param valuation Valuation record to save.
     * @return Valuation ID.
     */
    suspend fun saveValuation(valuation: CollectibleSetValuationModel): String

    /**
     * Deletes a valuation record by identifier.
     *
     * @param id Valuation record ID.
     */
    suspend fun deleteValuation(id: String)

    /**
     * Executes auto-discovery heuristics across the catalog to identify candidate sets.
     *
     * @param categoryId Optional category ID to restrict discovery to.
     * @param onProgress Optional callback invoked with progress stage messages.
     */
    suspend fun discoverCandidates(
        categoryId: String? = null,
        onProgress: (suspend (String) -> Unit)? = null,
    ): List<SuggestedSetCandidate>

    /**
     * Confirms and creates a new collectible set from a discovered candidate.
     *
     * @param candidate Discovered set candidate.
     * @param confirmedItemIds Reference item IDs confirmed by the user.
     * @return Created [CollectibleSetModel].
     */
    suspend fun confirmDiscoveredSet(
        candidate: SuggestedSetCandidate,
        confirmedItemIds: List<String>,
    ): CollectibleSetModel

    /**
     * Confirms and creates multiple collectible sets from discovered candidates.
     *
     * @param candidates List of discovered set candidates paired with confirmed item IDs.
     * @return List of created [CollectibleSetModel] instances.
     */
    suspend fun confirmAllDiscoveredSets(candidates: List<Pair<SuggestedSetCandidate, List<String>>>): List<CollectibleSetModel>

    /**
     * Persists distributed set valuations to the reference item price history table.
     *
     * @param setId Identifier of the parent set.
     * @param allocatedValues Map of reference item ID to allocated pro-rata price.
     * @param valuation Set valuation model holding date, currency, condition, and publisher.
     * @param setName Name of the set for reference notes.
     * @return Number of price history records created or updated.
     */
    suspend fun applyAllocatedValuationsToPriceHistory(
        setId: String,
        allocatedValues: Map<String, Double>,
        valuation: CollectibleSetValuationModel,
        setName: String,
    ): Int
}

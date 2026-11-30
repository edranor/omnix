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
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel

/**
 * Domain interface for managing collectible variant relationships.
 */
interface VariantsRepository {
    /**
     * Observes major variants of an item identified by source ID and reference.
     *
     * @param sourceId Data source ID.
     * @param sourceRef Item reference in the data source.
     * @return Flow emitting list of variant [ReferenceItemModel].
     */
    fun getMajorVariants(
        sourceId: String,
        sourceRef: String,
    ): Flow<List<ReferenceItemModel>>

    /**
     * Observes minor variants of an item identified by source ID and reference.
     *
     * @param sourceId Data source ID.
     * @param sourceRef Item reference in the data source.
     * @return Flow emitting list of variant [ReferenceItemModel].
     */
    fun getMinorVariants(
        sourceId: String,
        sourceRef: String,
    ): Flow<List<ReferenceItemModel>>

    /**
     * Observes overprint variants of an item identified by source ID and reference.
     *
     * @param sourceId Data source ID.
     * @param sourceRef Item reference in the data source.
     * @return Flow emitting list of variant [ReferenceItemModel].
     */
    fun getOverprintVariants(
        sourceId: String,
        sourceRef: String,
    ): Flow<List<ReferenceItemModel>>

    /**
     * Normalizes minor variant root references across reference item records.
     */
    suspend fun normalizeMinorVariantRoots()

    /**
     * Inserts a variant relationship record for a reference item.
     *
     * @param referenceItemId The reference item ID.
     * @param variantType The variant type string ("MAJOR", "MINOR", "OVERPRINT").
     * @param rootDataSourceId The root item data source ID.
     * @param rootDataSourceItemId The root item data source item ID.
     */
    fun insertVariant(
        referenceItemId: String,
        variantType: String,
        rootDataSourceId: String?,
        rootDataSourceItemId: String,
    )

    /**
     * Deletes all variant relationships associated with a reference item.
     *
     * @param referenceItemId The reference item ID.
     */
    fun deleteVariantsForItem(referenceItemId: String)

    /**
     * Deletes variant relationships of a specific type for a reference item.
     *
     * @param referenceItemId The reference item ID.
     * @param variantType The variant type string ("MAJOR", "MINOR", "OVERPRINT").
     */
    fun deleteVariantByType(
        referenceItemId: String,
        variantType: String,
    )
}

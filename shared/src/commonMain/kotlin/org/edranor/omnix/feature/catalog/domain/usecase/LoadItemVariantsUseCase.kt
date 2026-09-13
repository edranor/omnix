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

package org.edranor.omnix.feature.catalog.domain.usecase

import kotlinx.coroutines.flow.Flow
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.catalog.domain.VariantType
import org.edranor.omnix.feature.catalog.domain.repository.ReferenceItemsRepository

/**
 * Use case resolving and observing major, minor, and overprint variants for a given item.
 *
 * @property repository Repository providing variant queries.
 */
class LoadItemVariantsUseCase(
    private val repository: ReferenceItemsRepository,
) {
    /**
     * Observes major variants linked to the item's major root reference.
     *
     * @param item Reference item.
     * @return Flow emitting major variant items, or null if item has no root reference.
     */
    fun getMajorVariants(item: ReferenceItemModel?): Flow<List<ReferenceItemModel>>? {
        if (item == null) return null
        val ref = item.majorVariantRootDataSourceItemId ?: item.dataSourceItemId ?: return null
        val srcId = item.majorVariantRootDataSourceId?.value ?: item.dataSourceId?.value ?: ""
        return repository.getMajorVariants(srcId, ref)
    }

    /**
     * Observes minor variants linked to the item's minor root reference.
     *
     * @param item Reference item.
     * @return Flow emitting minor variant items, or null if item has no root reference.
     */
    fun getMinorVariants(item: ReferenceItemModel?): Flow<List<ReferenceItemModel>>? {
        if (item == null) return null
        val ref = item.minorVariantRootDataSourceItemId ?: item.dataSourceItemId ?: return null
        val srcId = item.minorVariantRootDataSourceId?.value ?: item.dataSourceId?.value ?: ""
        return repository.getMinorVariants(srcId, ref)
    }

    /**
     * Observes overprint variants linked to the item's overprint root reference.
     *
     * @param item Reference item.
     * @return Flow emitting overprint variant items, or null if item has no root reference.
     */
    fun getOverprintVariants(item: ReferenceItemModel?): Flow<List<ReferenceItemModel>>? {
        if (item == null) return null
        val ref = item.overprintRootDataSourceItemId ?: item.dataSourceItemId ?: return null
        val srcId = item.overprintRootDataSourceId?.value ?: item.dataSourceId?.value ?: ""
        return repository.getOverprintVariants(srcId, ref)
    }

    /**
     * Observes variants of the specified [VariantType] for the given item.
     *
     * @param type The type of variant relationship.
     * @param item Reference item.
     * @return Flow emitting variant items, or null if reference is absent.
     */
    fun getVariants(
        type: VariantType,
        item: ReferenceItemModel?,
    ): Flow<List<ReferenceItemModel>>? =
        when (type) {
            VariantType.MAJOR -> getMajorVariants(item)
            VariantType.MINOR -> getMinorVariants(item)
            VariantType.OVERPRINT -> getOverprintVariants(item)
        }
}

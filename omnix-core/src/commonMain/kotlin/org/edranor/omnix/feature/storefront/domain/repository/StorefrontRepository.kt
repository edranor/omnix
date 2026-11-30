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

package org.edranor.omnix.feature.storefront.domain.repository

import kotlinx.coroutines.flow.Flow
import org.edranor.omnix.feature.storefront.domain.InventoryItemStorefrontModel
import org.edranor.omnix.feature.storefront.domain.StorefrontListingStatus

interface StorefrontRepository {
    fun getStorefrontListing(inventoryItemId: String): Flow<InventoryItemStorefrontModel?>

    /** Retrieves the storefront listing for [inventoryItemId], or null if none exists. */
    suspend fun getStorefrontListingSync(inventoryItemId: String): InventoryItemStorefrontModel?

    fun getAllActiveStorefrontListings(): Flow<List<InventoryItemStorefrontModel>>

    suspend fun saveStorefrontListing(listing: InventoryItemStorefrontModel)

    /**
     * Persists a batch of storefront listings transactionally in chunks.
     */
    suspend fun saveStorefrontListings(listings: List<InventoryItemStorefrontModel>)

    suspend fun updateListingStatus(
        inventoryItemId: String,
        status: StorefrontListingStatus,
        errorMessage: String? = null,
        syncedAt: String? = null,
    )

    suspend fun updateRemoteDetails(
        inventoryItemId: String,
        storefrontListingId: String,
        externalListingId: String?,
        externalUrl: String?,
        showcaseUrl: String?,
        status: StorefrontListingStatus,
        sku: String? = null,
        errorMessage: String? = null,
        syncedAt: String? = null,
    )

    suspend fun deleteStorefrontListing(inventoryItemId: String)

    suspend fun getNextSku(categoryPrefix: String): String

    /** Looks up a storefront listing by its unique [sku], or null if not found. */
    suspend fun getStorefrontListingBySku(sku: String): InventoryItemStorefrontModel?
}

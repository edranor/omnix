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

package org.edranor.omnix.feature.storefront.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.coroutines.mapToOneOrNull
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.edranor.omnix.database.Inventory_item_storefront
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.storefront.domain.InventoryItemStorefrontModel
import org.edranor.omnix.feature.storefront.domain.StorefrontListingStatus
import org.edranor.omnix.feature.storefront.domain.StorefrontTargetChannel
import org.edranor.omnix.feature.storefront.domain.repository.StorefrontRepository

class StorefrontRepositoryImpl(
    private val database: OmnixDatabase,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO,
) : StorefrontRepository {
    override fun getStorefrontListing(inventoryItemId: String): Flow<InventoryItemStorefrontModel?> {
        return database.storefrontQueries
            .getStorefrontListingByInventoryItemId(inventoryItemId)
            .asFlow()
            .mapToOneOrNull(dispatcher)
            .map { it?.toDomainModel() }
    }

    override suspend fun getStorefrontListingSync(inventoryItemId: String): InventoryItemStorefrontModel? =
        withContext(dispatcher) {
            database.storefrontQueries
                .getStorefrontListingByInventoryItemId(inventoryItemId)
                .executeAsOneOrNull()
                ?.toDomainModel()
        }

    override fun getAllActiveStorefrontListings(): Flow<List<InventoryItemStorefrontModel>> {
        return database.storefrontQueries
            .getAllActiveStorefrontListings()
            .asFlow()
            .mapToList(dispatcher)
            .map { list -> list.map { it.toDomainModel() } }
    }

    override suspend fun saveStorefrontListing(listing: InventoryItemStorefrontModel) {
        withContext(dispatcher) {
            insertOrUpdateStorefrontListing(listing)
        }
    }

    override suspend fun saveStorefrontListings(listings: List<InventoryItemStorefrontModel>) {
        if (listings.isEmpty()) return
        withContext(dispatcher) {
            listings.chunked(500).forEach { chunk ->
                database.storefrontQueries.transaction {
                    chunk.forEach { listing ->
                        insertOrUpdateStorefrontListing(listing)
                    }
                }
            }
        }
    }

    private fun insertOrUpdateStorefrontListing(listing: InventoryItemStorefrontModel) {
        database.storefrontQueries.upsertStorefrontListing(
            inventory_item_id = listing.inventoryItemId,
            storefront_listing_id = listing.storefrontListingId,
            target_channel = listing.effectiveChannel,
            external_listing_id = listing.externalListingId,
            external_listing_url = listing.externalListingUrl,
            showcase_url = listing.showcaseUrl,
            listing_status = listing.listingStatus.name,
            sku = listing.sku,
            asking_price = listing.askingPrice,
            currency = listing.currency,
            allow_best_offer = if (listing.allowBestOffer) 1L else 0L,
            auto_accept_price = listing.autoAcceptPrice,
            minimum_offer_price = listing.minimumOfferPrice,
            listing_title_override = listing.listingTitleOverride,
            seller_notes = listing.sellerNotes,
            last_error_message = listing.lastErrorMessage,
            last_synced_at = listing.lastSyncedAt,
            created_at = listing.createdAt,
        )
    }

    override suspend fun updateListingStatus(
        inventoryItemId: String,
        status: StorefrontListingStatus,
        errorMessage: String?,
        syncedAt: String?,
    ) {
        withContext(dispatcher) {
            database.storefrontQueries.updateStorefrontListingStatus(
                listing_status = status.name,
                last_error_message = errorMessage,
                last_synced_at = syncedAt,
                inventory_item_id = inventoryItemId,
            )
        }
    }

    override suspend fun updateRemoteDetails(
        inventoryItemId: String,
        storefrontListingId: String,
        externalListingId: String?,
        externalUrl: String?,
        showcaseUrl: String?,
        status: StorefrontListingStatus,
        sku: String?,
        errorMessage: String?,
        syncedAt: String?,
    ) {
        withContext(dispatcher) {
            database.storefrontQueries.updateStorefrontListingRemoteDetails(
                storefront_listing_id = storefrontListingId,
                external_listing_id = externalListingId,
                external_listing_url = externalUrl,
                showcase_url = showcaseUrl,
                listing_status = status.name,
                sku = sku,
                last_error_message = errorMessage,
                last_synced_at = syncedAt,
                inventory_item_id = inventoryItemId,
            )
        }
    }

    override suspend fun deleteStorefrontListing(inventoryItemId: String) {
        withContext(dispatcher) {
            database.storefrontQueries.deleteStorefrontListing(inventoryItemId)
        }
    }

    override suspend fun getNextSku(categoryPrefix: String): String {
        return withContext(dispatcher) {
            val maxNum = database.storefrontQueries.getMaxSkuNumber().executeAsOneOrNull()?.MAX ?: 10000L
            val nextNum = maxOf(maxNum, 10000L) + 1L
            "$categoryPrefix-$nextNum"
        }
    }

    override suspend fun getStorefrontListingBySku(sku: String): InventoryItemStorefrontModel? =
        withContext(dispatcher) {
            database.storefrontQueries.getStorefrontListingBySku(sku).executeAsOneOrNull()?.toDomainModel()
        }

    private fun Inventory_item_storefront.toDomainModel(): InventoryItemStorefrontModel {
        val (parsedChannel, customName) =
            when (val upper = target_channel.uppercase()) {
                "DIRECT", "SHOWCASE" -> StorefrontTargetChannel.DIRECT to null
                "EBAY" -> StorefrontTargetChannel.EBAY to null
                "COLNECT" -> StorefrontTargetChannel.COLNECT to null
                else -> StorefrontTargetChannel.DIRECT to upper
            }

        val parsedStatus =
            try {
                StorefrontListingStatus.valueOf(listing_status.uppercase())
            } catch (_: Exception) {
                StorefrontListingStatus.DRAFT
            }

        return InventoryItemStorefrontModel(
            inventoryItemId = inventory_item_id,
            storefrontListingId = storefront_listing_id,
            targetChannel = parsedChannel,
            channelCustomName = customName,
            externalListingId = external_listing_id,
            externalListingUrl = external_listing_url,
            showcaseUrl = showcase_url,
            listingStatus = parsedStatus,
            sku = sku,
            askingPrice = asking_price,
            currency = currency,
            allowBestOffer = allow_best_offer == 1L,
            autoAcceptPrice = auto_accept_price,
            minimumOfferPrice = minimum_offer_price,
            listingTitleOverride = listing_title_override,
            sellerNotes = seller_notes,
            lastErrorMessage = last_error_message,
            lastSyncedAt = last_synced_at,
            createdAt = created_at,
            updatedAt = updated_at,
        )
    }
}

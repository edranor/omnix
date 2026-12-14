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

package org.edranor.omnix.feature.storefront.domain

import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.inventory.domain.InventoryItemModel

/**
 * Builds normalized [ListingPayload] instances for the Omnix Storefront API by combining
 * catalog metadata from [ReferenceItemModel] with physical copy details from [InventoryItemModel].
 *
 * Image Policy:
 * Physical specimen photographs ([inventoryItemImageHashes]) are prioritized. When an inventory item
 * has no individual specimen photos, catalog images ([catalogImageHashes]) are used as a fallback
 * (e.g. Coins on a Budget catalog photos which are actual inventory photos taken by the seller).
 */
object StorefrontPayloadBuilder {
    /**
     * Internal/sensitive attributes that should never be published to public storefront listings.
     * Prevents accidental leakage of historical buyer PII, private transactional notes, or order records.
     */
    private val SENSITIVE_ATTRIBUTE_KEYS =
        setOf(
            "buyer",
            "email",
            "buyer_email",
            "sold to",
            "sold_to",
            "sold date",
            "sold_date",
            "sold price",
            "sold_price",
            "order id",
            "order_id",
            "order",
            "status",
            "channel",
            "sku",
            "drupal nid",
            "drupal_nid",
            "price",
            "source",
            "images",
            "image",
            "original_filename",
            "filename",
            "grade",
            "condition_grade",
            "raw_condition_grade",
        )

    @Suppress("DEPRECATION")
    fun buildListingPayload(
        referenceItem: ReferenceItemModel,
        inventoryItem: InventoryItemModel,
        storefrontListing: InventoryItemStorefrontModel,
        inventoryItemImageHashes: List<String>,
        catalogImageHashes: List<String> = emptyList(),
        categoryCode: String? = null,
        sectionName: String? = null,
        setName: String? = null,
        themeName: String? = null,
    ): ListingPayload {
        // Physical specimen photographs (inventory_item_image) take priority.
        // Catalog reference images are used as fallback when no specimen photos exist.
        val effectiveHashes =
            if (inventoryItemImageHashes.isNotEmpty()) {
                inventoryItemImageHashes
            } else {
                catalogImageHashes
            }
        val imageHashes =
            effectiveHashes.mapIndexed { index, hash ->
                ListingImageHash(
                    hash = hash,
                    role =
                        when (index) {
                            0 -> "PRIMARY_OBVERSE"
                            1 -> "REVERSE"
                            else -> "ADDITIONAL"
                        },
                    caption = null,
                )
            }

        val pricing =
            ListingPricing(
                askingPrice = storefrontListing.askingPrice ?: inventoryItem.purchasePrice,
                currency = storefrontListing.currency,
                listingFormat = if (storefrontListing.allowBestOffer) ListingFormat.BEST_OFFER else ListingFormat.FIXED_PRICE,
                bestOffer =
                    if (storefrontListing.allowBestOffer) {
                        BestOfferConfig(
                            enabled = true,
                            autoAcceptPrice = storefrontListing.autoAcceptPrice,
                            minimumOfferPrice = storefrontListing.minimumOfferPrice,
                        )
                    } else {
                        null
                    },
            )

        val certification =
            inventoryItem.certification?.let { cert ->
                ListingCertification(
                    service = cert.service,
                    certNumber = cert.certNumber,
                    grade = cert.grade,
                    verificationUrl = cert.url,
                )
            }

        val catalogReferences =
            referenceItem.allCatalogs.map { ref ->
                StorefrontCatalogRef(
                    publisher = ref.code.ifBlank { ref.name },
                    code = ref.value,
                )
            }

        val sRef = referenceItem.sourceRef
        val dataSource =
            if (!sRef.isNullOrBlank()) {
                val provider =
                    referenceItem.sourceCode?.takeIf { it.isNotBlank() }
                        ?: referenceItem.sourceId?.toString()?.takeIf { it.isNotBlank() }
                        ?: "COLNECT"
                DataSourceRef(
                    provider = provider,
                    externalId = sRef,
                )
            } else {
                null
            }

        val attributes =
            referenceItem.details
                .filter { it.value.isNotBlank() }
                .filterNot { (key, _) ->
                    val normalizedKey = key.trim().lowercase()
                    SENSITIVE_ATTRIBUTE_KEYS.contains(normalizedKey)
                }

        val itemTitle =
            storefrontListing.listingTitleOverride?.takeIf { it.isNotBlank() }
                ?: referenceItem.displayTitle

        val itemDetails =
            ListingItemDetails(
                title = itemTitle,
                subject = referenceItem.subject,
                categoryCode = categoryCode?.uppercase(),
                countryCode = referenceItem.countryShortName,
                countryName = referenceItem.countryName,
                section = sectionName,
                set = setName,
                theme = themeName,
                issueYear = referenceItem.issueYear,
                faceValue = referenceItem.faceValue,
                faceValueInscription = referenceItem.faceValueInscription,
                additionalText = referenceItem.additionalText,
                sku = storefrontListing.sku,
                conditionCode = inventoryItem.conditionCode,
                conditionName = inventoryItem.conditionName,
                certification = certification,
                catalogReferences = catalogReferences,
                dataSource = dataSource,
                attributes = attributes,
                sellerNotes = storefrontListing.sellerNotes,
                imageHashes = imageHashes,
            )

        val channelStr =
            storefrontListing.channelCustomName?.lowercase() ?: when (storefrontListing.targetChannel) {
                StorefrontTargetChannel.EBAY -> "ebay"
                StorefrontTargetChannel.COLNECT -> "colnect"
                StorefrontTargetChannel.DIRECT -> "direct"
                StorefrontTargetChannel.SHOWCASE -> "direct"
            }

        return ListingPayload(
            inventoryItemId = inventoryItem.id,
            targetChannel = channelStr,
            pricing = pricing,
            item = itemDetails,
            sku = storefrontListing.sku,
        )
    }
}

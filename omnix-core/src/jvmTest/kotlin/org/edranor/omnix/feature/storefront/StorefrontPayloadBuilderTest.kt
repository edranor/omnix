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

package org.edranor.omnix.feature.storefront

import org.edranor.omnix.feature.catalog.domain.CatalogReference
import org.edranor.omnix.feature.catalog.domain.CategoryId
import org.edranor.omnix.feature.catalog.domain.CountryId
import org.edranor.omnix.feature.catalog.domain.DataSourceId
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.inventory.domain.CertificationDetails
import org.edranor.omnix.feature.inventory.domain.FinancialDetails
import org.edranor.omnix.feature.inventory.domain.InventoryItemModel
import org.edranor.omnix.feature.inventory.domain.InventoryStatus
import org.edranor.omnix.feature.storefront.domain.InventoryItemStorefrontModel
import org.edranor.omnix.feature.storefront.domain.ListingFormat
import org.edranor.omnix.feature.storefront.domain.StorefrontPayloadBuilder
import org.edranor.omnix.feature.storefront.domain.StorefrontTargetChannel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class StorefrontPayloadBuilderTest {
    @Test
    fun testBuildListingPayloadFullMapping() {
        val detailsMap =
            mapOf(
                "metal" to "Gold (.917)",
                "weightGrams" to "7.988",
                "diameterMm" to "22.05",
            )

        val refItem =
            ReferenceItemModel(
                id = "ref_101",
                categoryId = CategoryId("cat_coins"),
                countryId = CountryId("c_gb"),
                countryName = "Great Britain",
                countryShortName = "GB",
                title = "1902 Edward VII Sovereign",
                issueYear = 1902,
                faceValue = "1 Sovereign",
                faceValueInscription = "ONE SOVEREIGN",
                additionalText = "MATTE PROOF",
                dataSourceId = DataSourceId("COLNECT"),
                dataSourceItemId = "149823",
                dataSourceCode = "COLNECT",
                allCatalogs =
                    listOf(
                        CatalogReference(code = "KM", name = "Krause Mishler", value = "805"),
                        CatalogReference(code = "Spink", name = "Spink Coins of England", value = "3969"),
                    ),
                primaryImage = "catalog_stock_image_hash_do_not_use",
                details = detailsMap,
            )

        val invItem =
            InventoryItemModel(
                id = "inv_202",
                referenceItemId = "ref_101",
                conditionId = 1L,
                conditionCode = "PF62",
                conditionName = "Proof 62",
                status = InventoryStatus.FOR_SALE,
                customAttributes = "{}",
                primaryImage = "catalog_stock_image_hash_do_not_use",
                inventoryImages = listOf("actual_photo_hash_1", "actual_photo_hash_2"),
                financialDetails =
                    FinancialDetails(
                        purchasePrice = 400.0,
                        currency = "GBP",
                    ),
                certification =
                    CertificationDetails(
                        service = "PCGS",
                        certNumber = "45891203",
                        grade = "PR62",
                        url = "https://www.pcgs.com/cert/45891203",
                    ),
            )

        val storefrontListing =
            InventoryItemStorefrontModel(
                inventoryItemId = "inv_202",
                targetChannel = StorefrontTargetChannel.EBAY,
                askingPrice = 485.0,
                currency = "GBP",
                allowBestOffer = true,
                autoAcceptPrice = 465.0,
                minimumOfferPrice = 440.0,
                listingTitleOverride = "1902 Great Britain Edward VII Gold Sovereign Matte Proof",
                sellerNotes = "Crisp edge milling. Slab is scratch-free.",
                sku = "COIN-10001",
            )

        val payload =
            StorefrontPayloadBuilder.buildListingPayload(
                referenceItem = refItem,
                inventoryItem = invItem,
                storefrontListing = storefrontListing,
                inventoryItemImageHashes = listOf("actual_photo_hash_1", "actual_photo_hash_2"),
                categoryCode = "COINS",
                sectionName = "Milled Gold",
                setName = "1902 Proof Set",
                themeName = "Coronations",
            )

        assertEquals("inv_202", payload.inventoryItemId)
        assertEquals("ebay", payload.targetChannel)
        assertEquals(485.0, payload.pricing.askingPrice)
        assertEquals("GBP", payload.pricing.currency)
        assertEquals(ListingFormat.BEST_OFFER, payload.pricing.listingFormat)
        assertNotNull(payload.pricing.bestOffer)
        assertTrue(payload.pricing.bestOffer!!.enabled)
        assertEquals(465.0, payload.pricing.bestOffer!!.autoAcceptPrice)
        assertEquals(440.0, payload.pricing.bestOffer!!.minimumOfferPrice)

        assertEquals("1902 Great Britain Edward VII Gold Sovereign Matte Proof", payload.item.title)
        assertEquals("COINS", payload.item.categoryCode)
        assertEquals("GB", payload.item.countryCode)
        assertEquals("Great Britain", payload.item.countryName)
        assertEquals("Milled Gold", payload.item.section)
        assertEquals("1902 Proof Set", payload.item.set)
        assertEquals("Coronations", payload.item.theme)
        assertEquals(1902L, payload.item.issueYear)
        assertEquals("1 Sovereign", payload.item.faceValue)
        assertEquals("ONE SOVEREIGN", payload.item.faceValueInscription)
        assertEquals("MATTE PROOF", payload.item.additionalText)
        assertEquals("COIN-10001", payload.item.sku)
        assertEquals("COIN-10001", payload.sku)
        assertEquals("PF62", payload.item.conditionCode)
        assertEquals("Proof 62", payload.item.conditionName)
        assertEquals("Crisp edge milling. Slab is scratch-free.", payload.item.sellerNotes)

        assertNotNull(payload.item.certification)
        assertEquals("PCGS", payload.item.certification!!.service)
        assertEquals("45891203", payload.item.certification!!.certNumber)
        assertEquals("PR62", payload.item.certification!!.grade)

        assertEquals(2, payload.item.catalogReferences.size)
        assertEquals("KM", payload.item.catalogReferences[0].publisher)
        assertEquals("805", payload.item.catalogReferences[0].code)

        assertNotNull(payload.item.dataSource)
        assertEquals("COLNECT", payload.item.dataSource!!.provider)
        assertEquals("149823", payload.item.dataSource!!.externalId)

        assertEquals("Gold (.917)", payload.item.attributes["metal"])
        assertEquals("7.988", payload.item.attributes["weightGrams"])
    }

    @Test
    fun testSensitivePurchaserAttributesAreFilteredFromPayload() {
        val refItem =
            ReferenceItemModel(
                id = "ref_101",
                categoryId = CategoryId("cat_coins"),
                countryId = null,
                title = "Test Coin",
                details =
                    mapOf(
                        "metal" to "Silver",
                        "Buyer" to "John Doe",
                        "Email" to "johndoe@example.com",
                        "Sold To" to "John Doe (Order #123)",
                        "Sold Date" to "2021-04-12",
                        "Sold Price" to "25.00 GBP",
                        "Order Id" to "123",
                        "Drupal NID" to "7060",
                        "Status" to "SOLD",
                        "SKU" to "7060",
                        "Notes" to "Nice collectible specimen",
                    ),
            )

        val invItem =
            InventoryItemModel(
                id = "inv_202",
                referenceItemId = "ref_101",
                conditionId = null,
                status = InventoryStatus.FOR_SALE,
                customAttributes = "{}",
            )

        val storefrontListing =
            InventoryItemStorefrontModel(
                inventoryItemId = "inv_202",
                targetChannel = StorefrontTargetChannel.DIRECT,
                askingPrice = 25.0,
            )

        val payload =
            StorefrontPayloadBuilder.buildListingPayload(
                referenceItem = refItem,
                inventoryItem = invItem,
                storefrontListing = storefrontListing,
                inventoryItemImageHashes = emptyList(),
            )

        // Allowed public attributes are kept
        assertEquals("Silver", payload.item.attributes["metal"])
        assertEquals("Nice collectible specimen", payload.item.attributes["Notes"])

        // Sensitive purchaser/order details MUST be excluded
        assertNull(payload.item.attributes["Buyer"])
        assertNull(payload.item.attributes["Email"])
        assertNull(payload.item.attributes["Sold To"])
        assertNull(payload.item.attributes["Sold Date"])
        assertNull(payload.item.attributes["Sold Price"])
        assertNull(payload.item.attributes["Order Id"])
        assertNull(payload.item.attributes["Drupal NID"])
        assertNull(payload.item.attributes["Status"])
        assertNull(payload.item.attributes["SKU"])
    }

    @Test
    fun testImageHygieneGuardrailExclusivelyUsesInventoryItemImages() {
        val refItem =
            ReferenceItemModel(
                id = "ref_101",
                categoryId = CategoryId("cat_coins"),
                countryId = null,
                title = "Penny Black",
                primaryImage = "reference_stock_image_hash_do_not_use",
            )

        val invItem =
            InventoryItemModel(
                id = "inv_202",
                referenceItemId = "ref_101",
                conditionId = null,
                status = InventoryStatus.FOR_SALE,
                customAttributes = "{}",
                primaryImage = "reference_stock_image_hash_do_not_use",
                inventoryImages = listOf("actual_physical_specimen_hash_A", "actual_physical_specimen_hash_B"),
            )

        val storefrontListing =
            InventoryItemStorefrontModel(
                inventoryItemId = "inv_202",
                targetChannel = StorefrontTargetChannel.DIRECT,
                askingPrice = 250.0,
            )

        val payload =
            StorefrontPayloadBuilder.buildListingPayload(
                referenceItem = refItem,
                inventoryItem = invItem,
                storefrontListing = storefrontListing,
                inventoryItemImageHashes = listOf("actual_physical_specimen_hash_A", "actual_physical_specimen_hash_B"),
            )

        // Strict guardrail check:
        assertEquals("direct", payload.targetChannel)
        // Must contain physical copy photos only. Must NOT contain reference catalog stock image.
        assertEquals(2, payload.item.imageHashes.size)
        assertEquals("actual_physical_specimen_hash_A", payload.item.imageHashes[0].hash)
        assertEquals("PRIMARY_OBVERSE", payload.item.imageHashes[0].role)
        kotlin.test.assertNull(payload.item.imageHashes[0].caption)

        assertEquals("actual_physical_specimen_hash_B", payload.item.imageHashes[1].hash)
        assertEquals("REVERSE", payload.item.imageHashes[1].role)
        kotlin.test.assertNull(payload.item.imageHashes[1].caption)

        assertFalse(
            payload.item.imageHashes.any { it.hash == "reference_stock_image_hash_do_not_use" },
            "Listing payload must NEVER include reference catalog stock images.",
        )
    }
}

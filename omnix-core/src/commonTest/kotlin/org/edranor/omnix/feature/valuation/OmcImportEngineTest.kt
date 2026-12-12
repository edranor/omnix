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

package org.edranor.omnix.feature.valuation

import org.edranor.omnix.feature.catalog.domain.CatalogReference
import org.edranor.omnix.feature.catalog.domain.CategoryId
import org.edranor.omnix.feature.catalog.domain.CollectibleSetItemModel
import org.edranor.omnix.feature.catalog.domain.CollectibleSetModel
import org.edranor.omnix.feature.catalog.domain.CollectibleSetValuationModel
import org.edranor.omnix.feature.catalog.domain.CountryId
import org.edranor.omnix.feature.catalog.domain.PublisherModel
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.inventory.domain.FinancialDetails
import org.edranor.omnix.feature.inventory.domain.InventoryItemModel
import org.edranor.omnix.feature.inventory.domain.InventoryStatus
import org.edranor.omnix.feature.referencedata.domain.ConditionModel
import org.edranor.omnix.feature.referencedata.domain.CountryDefaultCatalog
import org.edranor.omnix.feature.referencedata.domain.CountryModel
import org.edranor.omnix.feature.valuation.domain.MarketCompModel
import org.edranor.omnix.feature.valuation.domain.OMC_FORMAT_V1
import org.edranor.omnix.feature.valuation.domain.OmcApplyPreviewContext
import org.edranor.omnix.feature.valuation.domain.OmcImportEngine
import org.edranor.omnix.feature.valuation.domain.OmcImportOptions
import org.edranor.omnix.feature.valuation.domain.OmcMatchStatus
import org.edranor.omnix.feature.valuation.domain.OmcPreviewContext
import org.edranor.omnix.feature.valuation.domain.ValuationBasis
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class OmcImportEngineTest {
    private val sgPublisher = PublisherModel(id = "pub-sg", name = "Stanley Gibbons", code = "SG")
    private val miPublisher = PublisherModel(id = "pub-mi", name = "Michel", code = "Mi")

    private val ukCountry = CountryModel(id = "c-uk", name = "United Kingdom", code = "GB", displayName = "UK")
    private val stHelenaCountry = CountryModel(id = "c-sh", name = "Saint Helena", code = "SH", displayName = "St Helena")
    private val germanyCountry = CountryModel(id = "c-de", name = "Germany", code = "DE", displayName = "Germany")
    private val bechuanalandCountry =
        CountryModel(id = "c-bw", name = "Bechuanaland Protectorate", code = "BW", displayName = "Bechuanaland")

    @Test
    fun testParseOmcJson_rejectsMissingOrWrongFormat() {
        val wrong = OmcImportEngine.parseOmcJson("""{"format":"omnix_common_v1","comps":[]}""")
        assertNotNull(wrong.error)
        assertNull(wrong.document)

        val empty = OmcImportEngine.parseOmcJson("   ")
        assertNotNull(empty.error)
    }

    @Test
    fun testBuildPreview_strictCountryIsolationAndAliases() {
        val gbPennyBlack =
            ReferenceItemModel(
                id = "ref-gb-3",
                categoryId = CategoryId("stamps"),
                countryId = CountryId(ukCountry.id),
                countryName = ukCountry.name,
                title = "1840 1d Grey-Black",
                catalogCode = "3",
                allCatalogs = listOf(CatalogReference(name = "Stanley Gibbons", code = "SG", value = "3")),
            )
        val shStamp =
            ReferenceItemModel(
                id = "ref-sh-10",
                categoryId = CategoryId("stamps"),
                countryId = CountryId(stHelenaCountry.id),
                countryName = stHelenaCountry.name,
                title = "St. Helena 10",
                catalogCode = "10",
                allCatalogs = listOf(CatalogReference(name = "Stanley Gibbons", code = "SG", value = "10")),
            )

        val json =
            """
            {
              "format": "$OMC_FORMAT_V1",
              "source_name": "UPA 103",
              "event_date": "2026-10-06",
              "currency": "GBP",
              "default_catalog_system": "SG",
              "comps": [
                {
                  "lot_number": "20990",
                  "country": "Great Britain",
                  "catalog_code": "3",
                  "lot_scope": "single",
                  "market_state": "used",
                  "sale_price": 435.0,
                  "description": "1840 1d grey-black, 4 large margins, v.f.u."
                },
                {
                  "lot_number": "2589",
                  "country": "Belgium",
                  "catalog_code": "3",
                  "lot_scope": "single",
                  "market_state": "used",
                  "sale_price": 55.0,
                  "description": "1849 10c Medallion"
                },
                {
                  "lot_number": "17100",
                  "country": "St. Helena",
                  "catalog_code": "10",
                  "lot_scope": "single",
                  "market_state": "mint_hinged",
                  "sale_price": 24.0,
                  "has_faults": true,
                  "fault_tags": ["crease"],
                  "description": "light corner crease, m.m."
                }
              ]
            }
            """.trimIndent()

        val parsed = OmcImportEngine.parseOmcJson(json)
        assertNull(parsed.error)

        val preview =
            OmcImportEngine.buildPreview(
                parseResult = parsed,
                context =
                    OmcPreviewContext(
                        referenceItems = listOf(gbPennyBlack, shStamp),
                        countries = listOf(ukCountry, stHelenaCountry),
                        publishers = listOf(sgPublisher),
                    ),
            )

        // Great Britain -> United Kingdom matches; St. Helena -> Saint Helena matches; Belgium SG 3 MUST NOT match GB SG 3!
        assertEquals(2, preview.singleMatches.size)
        val gbMatch = preview.singleMatches.first { it.referenceItemId == "ref-gb-3" }
        assertEquals(435.0, gbMatch.salePrice)
        assertEquals(OmcMatchStatus.NEW, gbMatch.status)
        assertTrue(gbMatch.defaultSelected)

        val shMatch = preview.singleMatches.first { it.referenceItemId == "ref-sh-10" }
        assertTrue(shMatch.hasFaults)
        assertEquals(listOf("crease"), shMatch.faultTags)
        assertFalse(shMatch.defaultSelected, "Faulty comps should default to unchecked")

        assertEquals(1, preview.unmatchedRows.size)
        assertEquals("Belgium", preview.unmatchedRows.first().country)
    }

    @Test
    fun testBuildPreview_publisherMatchingUsesCatalogReferencesAndRespectsCountryDefault() {
        // Germany item has Michel "49" as catalogCode, SG "55" in catalog_references; SG is NOT default for Germany.
        val deItem =
            ReferenceItemModel(
                id = "ref-de-1",
                countryId = CountryId(germanyCountry.id),
                countryName = germanyCountry.name,
                title = "Germany Eagle",
                catalogCode = "49",
                allCatalogs =
                    listOf(
                        CatalogReference(name = "Michel", code = "Mi", value = "49"),
                        CatalogReference(name = "Stanley Gibbons", code = "SG", value = "55"),
                    ),
            )
        // UK item only has catalogCode "127" (no catalog_references), but SG IS configured as UK default catalog.
        val ukDefaultItem =
            ReferenceItemModel(
                id = "ref-uk-127",
                countryId = CountryId(ukCountry.id),
                countryName = ukCountry.name,
                title = "UK 127",
                catalogCode = "127",
            )

        val json =
            """
            {
              "format": "$OMC_FORMAT_V1",
              "source_name": "UPA 103",
              "event_date": "2026-10-06",
              "currency": "GBP",
              "default_catalog_system": "SG",
              "comps": [
                {"lot_number": "1", "country": "Germany", "catalog_code": "49", "lot_scope": "single", "market_state": "used", "sale_price": 12.0},
                {"lot_number": "2", "country": "Germany", "catalog_code": "55", "lot_scope": "single", "market_state": "used", "sale_price": 18.0},
                {"lot_number": "3", "country": "Great Britain", "catalog_code": "127", "lot_scope": "single", "market_state": "mint_hinged", "sale_price": 30.0}
              ]
            }
            """.trimIndent()

        val preview =
            OmcImportEngine.buildPreview(
                parseResult = OmcImportEngine.parseOmcJson(json),
                context =
                    OmcPreviewContext(
                        referenceItems = listOf(deItem, ukDefaultItem),
                        countries = listOf(germanyCountry, ukCountry),
                        publishers = listOf(sgPublisher, miPublisher),
                        countryDefaultCatalogs =
                            listOf(
                                CountryDefaultCatalog(
                                    countryId = ukCountry.id,
                                    categoryId = "stamps",
                                    publisherId = sgPublisher.id,
                                ),
                            ),
                    ),
            )

        // Lot #1 (Germany SG 49) MUST NOT match Michel 49!
        // Lot #2 (Germany SG 55) MUST match via catalog_references!
        // Lot #3 (GB SG 127) MUST match via UK default publisher fallback!
        assertEquals(2, preview.singleMatches.size)
        assertTrue(preview.singleMatches.any { it.lotNumber == "2" && it.referenceItemId == "ref-de-1" })
        assertTrue(preview.singleMatches.any { it.lotNumber == "3" && it.referenceItemId == "ref-uk-127" })
        assertEquals(1, preview.unmatchedRows.size)
        assertEquals("1", preview.unmatchedRows.first().lotNumber)
    }

    @Test
    fun testBuildPreview_detectsDuplicatesAndMatchesCompleteSets() {
        val s1 =
            ReferenceItemModel(
                id = "ref-bw-118",
                countryId = CountryId(bechuanalandCountry.id),
                title = "1/2d KGVI",
                catalogCode = "SG 118",
                allCatalogs = listOf(CatalogReference("Stanley Gibbons", "SG", "118")),
            )
        val s2 =
            ReferenceItemModel(
                id = "ref-bw-119",
                countryId = CountryId(bechuanalandCountry.id),
                title = "1d KGVI",
                catalogCode = "SG 119",
                allCatalogs = listOf(CatalogReference("Stanley Gibbons", "SG", "119")),
            )
        val s3 =
            ReferenceItemModel(
                id = "ref-bw-120",
                countryId = CountryId(bechuanalandCountry.id),
                title = "10s KGVI",
                catalogCode = "SG 120",
                allCatalogs = listOf(CatalogReference("Stanley Gibbons", "SG", "120")),
            )
        val setModel =
            CollectibleSetModel(
                id = "set-bw-kgvi",
                categoryId = "stamps",
                countryId = bechuanalandCountry.id,
                name = "1938 KGVI Definitives",
            )

        val existingComp =
            MarketCompModel(
                id = "comp-1",
                referenceItemId = "ref-bw-120",
                marketState = "mint_hinged",
                salePrice = 16.0,
                currencyCode = "GBP",
                saleDate = "2026-10-06",
                sourceName = "UPA 103",
                notes = "Lot #2557 | 1938 KGVI 10s",
            )
        val existingSetVal =
            CollectibleSetValuationModel(
                id = "sv-1",
                setId = "set-bw-kgvi",
                valuationDate = "2026-10-06",
                price = 21.0,
                currency = "GBP",
                valuationType = "MARKET",
                notes = "UPA 103 | Lot #2556 | State: mint_hinged",
            )

        val json =
            """
            {
              "format": "$OMC_FORMAT_V1",
              "source_name": "UPA 103",
              "event_date": "2026-10-06",
              "currency": "GBP",
              "default_catalog_system": "SG",
              "comps": [
                {"lot_number": "2557", "country": "Bechuanaland", "catalog_code": "120", "lot_scope": "single", "market_state": "mint_hinged", "sale_price": 16.0},
                {"lot_number": "2556", "country": "Bechuanaland", "catalog_code": "118-20", "range_start": "118", "range_end": "120", "item_count": 3, "lot_scope": "set", "market_state": "mint_hinged", "sale_price": 21.0},
                {"lot_number": "2561", "country": "Bechuanaland", "catalog_code": "118/120", "range_start": "118", "range_end": "120", "item_count": 3, "lot_scope": "set", "market_state": "used", "sale_price": 59.0}
              ]
            }
            """.trimIndent()

        val preview =
            OmcImportEngine.buildPreview(
                parseResult = OmcImportEngine.parseOmcJson(json),
                context =
                    OmcPreviewContext(
                        referenceItems = listOf(s1, s2, s3),
                        countries = listOf(bechuanalandCountry),
                        publishers = listOf(sgPublisher),
                        existingCompsByRefId = mapOf("ref-bw-120" to listOf(existingComp)),
                        sets = listOf(setModel),
                        setMembersBySetId = mapOf("set-bw-kgvi" to setOf("ref-bw-118", "ref-bw-119", "ref-bw-120")),
                        existingSetValuationsBySetId = mapOf("set-bw-kgvi" to listOf(existingSetVal)),
                    ),
                options = OmcImportOptions(includeSets = true),
            )

        assertEquals(1, preview.singleMatches.size)
        assertEquals(OmcMatchStatus.DUPLICATE, preview.singleMatches.first().status)
        assertFalse(preview.singleMatches.first().defaultSelected)

        assertEquals(2, preview.setMatches.size)
        val dupSet = preview.setMatches.first { it.lotNumber == "2556" }
        assertEquals(OmcMatchStatus.DUPLICATE, dupSet.status)
        assertFalse(dupSet.defaultSelected)

        val newSet = preview.setMatches.first { it.lotNumber == "2561" }
        assertEquals(OmcMatchStatus.NEW, newSet.status)
        assertEquals("set-bw-kgvi", newSet.setId)
        assertTrue(newSet.defaultSelected)
    }

    @Test
    fun testBuildInventoryApplyPreview_appliesCompsMedianSetProrataAndRespectsLocks() {
        val refA = ReferenceItemModel(id = "ref-a", countryId = CountryId(ukCountry.id), title = "Stamp A", catalogCode = "SG 1")
        val refB = ReferenceItemModel(id = "ref-b", countryId = CountryId(ukCountry.id), title = "Stamp B", catalogCode = "SG 2")
        val setModel = CollectibleSetModel(id = "set-ab", categoryId = "stamps", countryId = ukCountry.id, name = "Pair Set")

        val condUsed =
            ConditionModel(
                id = 1L,
                categoryId = "stamps",
                code = "FU",
                description = "Fine Used",
                marketState = "used",
            )
        val condMnh =
            ConditionModel(
                id = 2L,
                categoryId = "stamps",
                code = "MNH",
                description = "Mint Never Hinged",
                marketState = "mint_unhinged",
            )

        val invAUsed =
            InventoryItemModel(
                id = "inv-a-used",
                referenceItemId = "ref-a",
                conditionId = 1L,
                status = InventoryStatus.OWNED,
                customAttributes = "{}",
                financialDetails = FinancialDetails(currentValue = 10.0, currency = "USD"),
            )
        val invAMnh =
            InventoryItemModel(
                id = "inv-a-mnh",
                referenceItemId = "ref-a",
                conditionId = 2L,
                status = InventoryStatus.OWNED,
                customAttributes = "{}",
                financialDetails = FinancialDetails(currentValue = 50.0, currency = "USD"),
            )
        val invBUsed =
            InventoryItemModel(
                id = "inv-b-used",
                referenceItemId = "ref-b",
                conditionId = 1L,
                status = InventoryStatus.OWNED,
                customAttributes = "{}",
                financialDetails = FinancialDetails(currentValue = 5.0, currency = "USD"),
            )
        val invBUsedLocked =
            InventoryItemModel(
                id = "inv-b-locked",
                referenceItemId = "ref-b",
                conditionId = 1L,
                status = InventoryStatus.OWNED,
                customAttributes = "{}",
                financialDetails = FinancialDetails(currentValue = 5.0, currency = "USD", valuationLocked = true),
            )

        val json =
            """
            {
              "format": "$OMC_FORMAT_V1",
              "source_name": "UPA 103",
              "event_date": "2026-10-06",
              "currency": "GBP",
              "default_catalog_system": "SG",
              "comps": [
                {"lot_number": "10", "country": "Great Britain", "catalog_code": "1", "lot_scope": "single", "market_state": "used", "sale_price": 20.0},
                {"lot_number": "11", "country": "Great Britain", "catalog_code": "1-2", "range_start": "1", "range_end": "2", "item_count": 2, "lot_scope": "set", "market_state": "used", "sale_price": 40.0}
              ]
            }
            """.trimIndent()

        val preview =
            OmcImportEngine.buildPreview(
                parseResult = OmcImportEngine.parseOmcJson(json),
                context =
                    OmcPreviewContext(
                        referenceItems = listOf(refA, refB),
                        countries = listOf(ukCountry),
                        publishers = listOf(sgPublisher),
                        sets = listOf(setModel),
                        setMembersBySetId = mapOf("set-ab" to setOf("ref-a", "ref-b")),
                    ),
            )

        // Exchange rate: 1 GBP = 1.25 USD, 1 USD = 1.0 USD
        val applyItems =
            OmcImportEngine.buildInventoryApplyPreview(
                selectedSingles = preview.singleMatches,
                selectedSets = preview.setMatches,
                context =
                    OmcApplyPreviewContext(
                        inventoryItems = listOf(invAUsed, invAMnh, invBUsed, invBUsedLocked),
                        referenceItemsById = mapOf("ref-a" to refA, "ref-b" to refB),
                        existingCompsByRefId = emptyMap(),
                        setItemsBySetId =
                            mapOf(
                                "set-ab" to
                                    listOf(
                                        CollectibleSetItemModel(setId = "set-ab", referenceItemId = "ref-a", catalogPrice = 60.0),
                                        CollectibleSetItemModel(setId = "set-ab", referenceItemId = "ref-b", catalogPrice = 40.0),
                                    ),
                            ),
                        conditionsById = mapOf(1L to condUsed, 2L to condMnh),
                        ratesToBase = mapOf("GBP" to 1.25, "USD" to 1.0),
                        baseCurrency = "USD",
                        valuationRoundingStep = 0.01,
                    ),
            )

        // inv-a-used gets COMPS_MEDIAN: £20 * 1.25 = $25.00 (takes precedence over set pro-rata)
        // inv-a-mnh is untouched because comps are 'used', not 'mint_unhinged'
        // inv-b-used gets SET_PRORATA: 40% of £40 = £16 * 1.25 = $20.00
        // inv-b-locked is present but flagged isLockedOrProtected = true
        assertEquals(3, applyItems.size)
        assertTrue(applyItems.none { it.inventoryItemId == "inv-a-mnh" })

        val aUpdate = applyItems.first { it.inventoryItemId == "inv-a-used" }
        assertEquals(ValuationBasis.COMPS_MEDIAN, aUpdate.basis)
        assertEquals(25.0, aUpdate.proposedValue)
        assertFalse(aUpdate.isLockedOrProtected)

        val bUpdate = applyItems.first { it.inventoryItemId == "inv-b-used" }
        assertEquals(ValuationBasis.SET_PRORATA, bUpdate.basis)
        assertEquals(20.0, bUpdate.proposedValue)
        assertFalse(bUpdate.isLockedOrProtected)

        val bLocked = applyItems.first { it.inventoryItemId == "inv-b-locked" }
        assertTrue(bLocked.isLockedOrProtected)
        assertEquals("Valuation locked", bLocked.lockReason)
    }

    @Test
    fun testColnectCountryPrefixedCodes_publisherIdAndLongCountryNameMatchSinglesAndSets() {
        val colnectUk =
            CountryModel(
                id = "co-uk",
                name = "United Kingdom of Great Britain & Northern Ireland",
                code = "GB",
            )
        val sgUuidPublisher =
            PublisherModel(
                id = "uuid-pub-sg",
                code = "SG",
                name = "Stanley Gibbons Concise",
            )
        val ref465b =
            ReferenceItemModel(
                id = "ref-465b",
                categoryId = CategoryId("cat-stamps"),
                countryId = CountryId("co-uk"),
                countryName = colnectUk.name,
                countryCode = "GB",
                title = "KGVI 2½d Bisect",
                catalogCode = "GB 465b",
                allCatalogs = listOf(CatalogReference(code = "uuid-pub-sg", name = "Stanley Gibbons Concise", value = "GB 465b")),
            )
        val ref493 =
            ReferenceItemModel(
                id = "ref-493",
                categoryId = CategoryId("cat-stamps"),
                countryId = CountryId("co-uk"),
                countryName = colnectUk.name,
                countryCode = "GB",
                title = "1948 Silver Wedding 2½d",
                catalogCode = "GB 493",
                allCatalogs = listOf(CatalogReference(code = "uuid-pub-sg", name = "Stanley Gibbons Concise", value = "GB 493")),
            )
        val ref494 =
            ReferenceItemModel(
                id = "ref-494",
                categoryId = CategoryId("cat-stamps"),
                countryId = CountryId("co-uk"),
                countryName = colnectUk.name,
                countryCode = "GB",
                title = "1948 Silver Wedding £1",
                catalogCode = "GB 494",
                allCatalogs = listOf(CatalogReference(code = "uuid-pub-sg", name = "Stanley Gibbons Concise", value = "GB 494")),
            )
        val ref462a =
            ReferenceItemModel(
                id = "ref-462a",
                categoryId = CategoryId("cat-stamps"),
                countryId = CountryId("co-uk"),
                countryName = colnectUk.name,
                countryCode = "GB",
                title = "1937 ½d Sideways",
                catalogCode = "GB 462a",
                allCatalogs = listOf(CatalogReference(code = "uuid-pub-sg", name = "Stanley Gibbons Concise", value = "GB 462a")),
            )
        val ref466a =
            ReferenceItemModel(
                id = "ref-466a",
                categoryId = CategoryId("cat-stamps"),
                countryId = CountryId("co-uk"),
                countryName = colnectUk.name,
                countryCode = "GB",
                title = "1937 2½d Sideways",
                catalogCode = "GB 466a",
                allCatalogs = listOf(CatalogReference(code = "uuid-pub-sg", name = "Stanley Gibbons Concise", value = "GB 466a")),
            )
        val ref462Plain =
            ReferenceItemModel(
                id = "ref-462",
                categoryId = CategoryId("cat-stamps"),
                countryId = CountryId("co-uk"),
                countryName = colnectUk.name,
                countryCode = "GB",
                title = "1937 ½d Normal",
                catalogCode = "GB 462",
                allCatalogs = listOf(CatalogReference(code = "uuid-pub-sg", name = "Stanley Gibbons Concise", value = "GB 462")),
            )
        val ref466Plain =
            ReferenceItemModel(
                id = "ref-466",
                categoryId = CategoryId("cat-stamps"),
                countryId = CountryId("co-uk"),
                countryName = colnectUk.name,
                countryCode = "GB",
                title = "1937 2½d Normal",
                catalogCode = "GB 466",
                allCatalogs = listOf(CatalogReference(code = "uuid-pub-sg", name = "Stanley Gibbons Concise", value = "GB 466")),
            )
        val refMs =
            ReferenceItemModel(
                id = "ref-ms3272",
                categoryId = CategoryId("cat-stamps"),
                countryId = CountryId("co-uk"),
                countryName = colnectUk.name,
                countryCode = "GB",
                title = "2012 Diamond Jubilee MS",
                catalogCode = "GB MS3272",
                allCatalogs = listOf(CatalogReference(code = "uuid-pub-sg", name = "Stanley Gibbons Concise", value = "GB MS3272")),
            )

        val rswSet =
            CollectibleSetModel(
                id = "set-rsw",
                name = "1948 Royal Silver Wedding",
                categoryId = "cat-stamps",
                countryId = "co-uk",
            )
        val sidewaysSet =
            CollectibleSetModel(
                id = "set-sideways",
                name = "1937-47 Watermark Sideways",
                categoryId = "cat-stamps",
                countryId = "co-uk",
            )
        val plainSet =
            CollectibleSetModel(
                id = "set-plain",
                name = "1937-47 Low Values Normal",
                categoryId = "cat-stamps",
                countryId = "co-uk",
            )

        val json =
            """
            {
              "format": "$OMC_FORMAT_V1",
              "source_name": "UPA 103",
              "event_date": "2026-10-06",
              "currency": "GBP",
              "default_catalog_system": "SG",
              "comps": [
                {"lot_number": "10536", "country": "Great Britain", "catalog_code": "465b", "lot_scope": "single", "market_state": "on_cover", "sale_price": 25.0},
                {"lot_number": "10306", "country": "Great Britain", "catalog_code": "MS3272", "lot_scope": "single", "market_state": "used", "sale_price": 125.0},
                {"lot_number": "10247", "country": "Great Britain", "catalog_code": "493-4", "range_start": "493", "range_end": "494", "item_count": 2, "lot_scope": "set", "market_state": "used", "sale_price": 11.2},
                {"lot_number": "10225", "country": "Great Britain", "catalog_code": "462a-66a", "range_start": "462a", "range_end": "466a", "item_count": 2, "lot_scope": "set", "market_state": "mint_unhinged", "sale_price": 35.2}
              ]
            }
            """.trimIndent()

        val preview =
            OmcImportEngine.buildPreview(
                parseResult = OmcImportEngine.parseOmcJson(json),
                context =
                    OmcPreviewContext(
                        referenceItems = listOf(ref465b, ref493, ref494, ref462a, ref466a, ref462Plain, ref466Plain, refMs),
                        countries = listOf(colnectUk),
                        publishers = listOf(sgUuidPublisher),
                        sets = listOf(rswSet, sidewaysSet, plainSet),
                        setMembersBySetId =
                            mapOf(
                                "set-rsw" to setOf("ref-493", "ref-494"),
                                "set-sideways" to setOf("ref-462a", "ref-466a"),
                                "set-plain" to setOf("ref-462", "ref-466"),
                            ),
                    ),
            )

        assertEquals(2, preview.singleMatches.size)
        assertTrue(preview.singleMatches.any { it.referenceItemId == "ref-465b" && it.matchedCatalogCode == "SG GB 465b" })
        assertTrue(preview.singleMatches.any { it.referenceItemId == "ref-ms3272" })
        assertEquals(2, preview.setMatches.size)
        assertTrue(preview.setMatches.any { it.setId == "set-rsw" && it.salePrice == 11.2 })
        assertTrue(preview.setMatches.any { it.setId == "set-sideways" && it.salePrice == 35.2 })
        assertTrue(preview.setMatches.none { it.setId == "set-plain" })
    }

    @Test
    fun testEbaySoldOmcFeed_preservesPerCompSaleDateShippingUrlAndFaultFlags() {
        val ref509 =
            ReferenceItemModel(
                id = "ref-gb-509",
                categoryId = CategoryId("cat-stamps"),
                countryId = CountryId(ukCountry.id),
                countryName = ukCountry.name,
                countryCode = "GB",
                title = "1951 2s6d yellow-green",
                catalogCode = "GB 509",
                allCatalogs = listOf(CatalogReference(code = sgPublisher.id, name = sgPublisher.name, value = "GB 509")),
            )

        val ebayOmcJson =
            """
            {
              "format": "$OMC_FORMAT_V1",
              "generator": "omnix-ebay-to-omc/1.0",
              "source_name": "eBay Sold",
              "source_type": "marketplace",
              "event_date": "2026-12-10",
              "currency": "GBP",
              "default_catalog_system": "SG",
              "comps": [
                {
                  "lot_number": "387000000509",
                  "country": "Great Britain",
                  "catalog_system": "SG",
                  "catalog_code": "509",
                  "lot_scope": "single",
                  "market_state": "mint_unhinged",
                  "grade_label": "U/M",
                  "sale_price": 3.25,
                  "shipping_cost": 1.50,
                  "currency": "GBP",
                  "sale_date": "2026-12-10",
                  "catalog_value": 7.50,
                  "has_faults": false,
                  "fault_tags": [],
                  "description": "GB 1951 KGVI SG 509 2s6d yellow-green U/M",
                  "source_url": "https://www.ebay.co.uk/itm/387000000509"
                },
                {
                  "lot_number": "387000000513",
                  "country": "Great Britain",
                  "catalog_system": "SG",
                  "catalog_code": "509",
                  "lot_scope": "single",
                  "market_state": "used",
                  "sale_price": 0.99,
                  "shipping_cost": 1.20,
                  "currency": "GBP",
                  "sale_date": "2026-12-05",
                  "has_faults": true,
                  "fault_tags": ["short_perf", "crease"],
                  "description": "GB 1951 SG 509 Used short perf and light crease",
                  "source_url": "https://www.ebay.co.uk/itm/387000000513"
                }
              ]
            }
            """.trimIndent()

        val preview =
            OmcImportEngine.buildPreview(
                parseResult = OmcImportEngine.parseOmcJson(ebayOmcJson),
                context =
                    OmcPreviewContext(
                        referenceItems = listOf(ref509),
                        countries = listOf(ukCountry),
                        publishers = listOf(sgPublisher),
                    ),
            )

        assertEquals(2, preview.singleMatches.size)
        val clean = preview.singleMatches.first { it.lotNumber == "387000000509" }
        assertTrue(clean.defaultSelected)
        assertEquals("2026-12-10", clean.saleDate)
        assertEquals(3.25, clean.salePrice)
        assertEquals(1.50, clean.shippingCost)
        assertEquals("https://www.ebay.co.uk/itm/387000000509", clean.sourceUrl)

        val faulty = preview.singleMatches.first { it.lotNumber == "387000000513" }
        assertTrue(faulty.hasFaults)
        assertFalse(faulty.defaultSelected, "Faulty eBay comp must be unchecked by default")
        assertEquals("2026-12-05", faulty.saleDate)
    }
}

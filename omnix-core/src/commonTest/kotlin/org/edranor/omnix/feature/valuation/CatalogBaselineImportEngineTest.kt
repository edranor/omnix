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
import org.edranor.omnix.feature.catalog.domain.CountryId
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.valuation.domain.BaselineImportOptions
import org.edranor.omnix.feature.valuation.domain.BaselineImportRowStatus
import org.edranor.omnix.feature.valuation.domain.CatalogBaselineImportEngine
import org.edranor.omnix.feature.valuation.domain.CatalogBaselineModel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CatalogBaselineImportEngineTest {
    @Test
    fun parsePriceTokenHandlesSymbolsCommasAndBritishPence() {
        assertEquals(0.10 to "GBP", CatalogBaselineImportEngine.parsePriceToken("10p"))
        assertEquals(0.25 to "GBP", CatalogBaselineImportEngine.parsePriceToken("25P"))
        assertEquals(1200.50 to "GBP", CatalogBaselineImportEngine.parsePriceToken("£1,200.50"))
        assertEquals(12.50 to "USD", CatalogBaselineImportEngine.parsePriceToken("$12.50"))
        assertEquals(4.0 to "EUR", CatalogBaselineImportEngine.parsePriceToken("€4"))
        assertEquals(0.40 to null, CatalogBaselineImportEngine.parsePriceToken("0.40"))
        assertNull(CatalogBaselineImportEngine.parsePriceToken("—"))
        assertNull(CatalogBaselineImportEngine.parsePriceToken("-"))
        assertNull(CatalogBaselineImportEngine.parsePriceToken(""))
        assertNull(CatalogBaselineImportEngine.parsePriceToken("N/A"))
    }

    @Test
    fun parseWideCsvMapsMintColumnAndHandlesBritishPenceAndDashes() {
        val csv =
            """
            catalog_code,mint,used
            465,40p,20p
            465a,"£1,200.00",—
            466,invalid,0.15
            """.trimIndent()

        val result =
            CatalogBaselineImportEngine.parseAuto(
                rawContent = csv,
                options =
                    BaselineImportOptions(
                        defaultCatalogSource = "SG Commonwealth 2026",
                        defaultEditionYear = 2026,
                        defaultCurrencyCode = "GBP",
                        defaultMintMarketState = "mint_hinged",
                    ),
            )

        assertEquals(4, result.rows.size)
        assertEquals(1, result.warnings.size)
        assertEquals("mint_hinged", result.rows[0].marketState)
        assertEquals(0.40, result.rows[0].catalogValue, 0.0001)
        assertEquals("GBP", result.rows[0].currencyCode)
        assertEquals("used", result.rows[1].marketState)
        assertEquals(0.20, result.rows[1].catalogValue, 0.0001)
        assertEquals(1200.0, result.rows[2].catalogValue, 0.0001)
        assertEquals("466", result.rows[3].rawCatalogCode)
        assertEquals("used", result.rows[3].marketState)
        assertEquals(0.15, result.rows[3].catalogValue, 0.0001)
    }

    @Test
    fun parseJsonWrapperObjectSupportsBothLongAndWideEntries() {
        val json =
            """
            {
              "catalog_source": "SG 2026",
              "edition_year": 2026,
              "currency": "GBP",
              "country": "Great Britain",
              "baselines": [
                { "catalog_code": "SG 465", "mint": 0.40, "used": 0.20 },
                { "catalog_code": "SG 466", "market_state": "mnh", "catalog_value": "£1.50" }
              ]
            }
            """.trimIndent()

        val result =
            CatalogBaselineImportEngine.parseAuto(
                rawContent = json,
                options = BaselineImportOptions(defaultMintMarketState = "mint_unhinged"),
            )

        assertTrue(result.warnings.isEmpty())
        assertEquals(3, result.rows.size)
        assertEquals("SG 2026", result.rows[0].catalogSource)
        assertEquals(2026, result.rows[0].editionYear)
        assertEquals("Great Britain", result.rows[0].countryHint)
        assertEquals("mint_unhinged", result.rows[2].marketState)
        assertEquals(1.50, result.rows[2].catalogValue, 0.0001)
    }

    @Test
    fun buildPreviewMatchesTolerantCodesDetectsUpdatesUnchangedAndUnmatched() {
        val gbStamp1 =
            ReferenceItemModel(
                id = "ref_1",
                title = "Wilding 2½d",
                categoryId = CategoryId("cat_stamps"),
                countryId = CountryId("gb"),
                countryName = "Great Britain",
                catalogCode = "SG 465",
            )
        val gbStamp2 =
            ReferenceItemModel(
                id = "ref_2",
                title = "Wilding 3d",
                categoryId = CategoryId("cat_stamps"),
                countryId = CountryId("gb"),
                countryName = "Great Britain",
                catalogCode = "SG 466",
            )
        val existingBaselines =
            mapOf(
                "ref_1" to
                    listOf(
                        CatalogBaselineModel(
                            id = "b1",
                            referenceItemId = "ref_1",
                            marketState = "used",
                            catalogValue = 0.20,
                            currencyCode = "GBP",
                            catalogSource = "SG 2026",
                        ),
                        CatalogBaselineModel(
                            id = "b2",
                            referenceItemId = "ref_1",
                            marketState = "mint_unhinged",
                            catalogValue = 0.30,
                            currencyCode = "GBP",
                            catalogSource = "SG 2026",
                        ),
                    ),
            )
        val csv =
            """
            catalog_code,mint,used
            465,0.40,0.20
            SG 466,0.50,0.25
            9999,1.00,0.50
            """.trimIndent()
        val options =
            BaselineImportOptions(
                categoryId = "cat_stamps",
                countryId = "gb",
                defaultCatalogSource = "SG 2026",
                defaultEditionYear = 2026,
                defaultCurrencyCode = "GBP",
                defaultMintMarketState = "mint_unhinged",
            )

        val parsed = CatalogBaselineImportEngine.parseAuto(csv, options)
        val preview =
            CatalogBaselineImportEngine.buildPreview(
                parseResult = parsed,
                referenceItems = listOf(gbStamp1, gbStamp2),
                baselinesByRefId = existingBaselines,
                options = options,
            )

        assertEquals(2, preview.newCount) // ref_2 mint + used
        assertEquals(1, preview.updateCount) // ref_1 mint 0.30 -> 0.40
        assertEquals(1, preview.unchangedCount) // ref_1 used 0.20 -> 0.20
        assertEquals(2, preview.unmatchedRows.size) // 9999 mint + used

        val ref1Mint = preview.matchedRows.first { it.referenceItemId == "ref_1" && it.marketState == "mint_unhinged" }
        assertEquals(BaselineImportRowStatus.UPDATE, ref1Mint.status)
        assertEquals(0.30, ref1Mint.oldValue!!, 0.0001)
        assertEquals(0.40, ref1Mint.newValue, 0.0001)
    }

    @Test
    fun buildPreviewDisambiguatesUsingPublisherCodeAndName() {
        val sgItem =
            ReferenceItemModel(
                id = "ref_sg",
                title = "SG 100 Stamp",
                categoryId = CategoryId("cat_stamps"),
                countryId = CountryId("gb"),
                catalogCode = "Mi 500",
                allCatalogs =
                    listOf(
                        CatalogReference(code = "SG", name = "Stanley Gibbons", value = "100"),
                        CatalogReference(code = "Mi", name = "Michel", value = "500"),
                    ),
            )
        val scottItem =
            ReferenceItemModel(
                id = "ref_sc",
                title = "Scott 100 Stamp",
                categoryId = CategoryId("cat_stamps"),
                countryId = CountryId("gb"),
                catalogCode = "Sc 100",
                allCatalogs =
                    listOf(
                        CatalogReference(code = "Sc", name = "Scott", value = "100"),
                    ),
            )

        val csv = "catalog_code,used\n100,1.25"
        val options =
            BaselineImportOptions(
                categoryId = "cat_stamps",
                countryId = "gb",
                publisherName = "Stanley Gibbons",
                publisherCode = "SG",
                defaultCatalogSource = "SG 2026",
                defaultCurrencyCode = "GBP",
            )
        val preview =
            CatalogBaselineImportEngine.buildPreview(
                parseResult = CatalogBaselineImportEngine.parseAuto(csv, options),
                referenceItems = listOf(sgItem, scottItem),
                baselinesByRefId = emptyMap(),
                options = options,
            )

        assertEquals(1, preview.matchedRows.size)
        assertEquals("ref_sg", preview.matchedRows.first().referenceItemId)
        assertEquals("100", preview.matchedRows.first().matchedCatalogCode)
        assertTrue(preview.unmatchedRows.isEmpty())
    }

    @Test
    fun buildPreviewWithSpecificPublisherDoesNotFallbackToOtherPublishers() {
        val sg509 =
            ReferenceItemModel(
                id = "ref_sg_509",
                title = "2s.6d. yellow-green",
                categoryId = CategoryId("cat_stamps"),
                countryId = CountryId("gb"),
                catalogCode = "GB 509",
                allCatalogs =
                    listOf(
                        CatalogReference(code = "uuid-pub-sg", name = "Stanley Gibbons", value = "GB 509"),
                        CatalogReference(code = "uuid-pub-sc", name = "Scott", value = "GB 286"),
                    ),
            )
        val scottAndMichel510 =
            ReferenceItemModel(
                id = "ref_other_510",
                title = "Unrelated Stamp With Scott/Michel 510",
                categoryId = CategoryId("cat_stamps"),
                countryId = CountryId("gb"),
                catalogCode = "GB 510",
                allCatalogs =
                    listOf(
                        CatalogReference(code = "uuid-pub-sc", name = "Scott", value = "GB 510"),
                        CatalogReference(code = "uuid-pub-mi", name = "Michel", value = "GB 510"),
                    ),
            )
        val unattributedBare511 =
            ReferenceItemModel(
                id = "ref_bare_511",
                title = "Unattributed Item 511",
                categoryId = CategoryId("cat_stamps"),
                countryId = CountryId("gb"),
                catalogCode = "511",
            )

        val csv =
            """
            catalog_code,mint
            509,7.50
            510,35.00
            511,15.00
            9999,1.00
            """.trimIndent()
        val sgOptions =
            BaselineImportOptions(
                categoryId = "cat_stamps",
                countryId = "gb",
                publisherId = "uuid-pub-sg",
                publisherName = "Stanley Gibbons",
                publisherCode = "SG",
                defaultCatalogSource = "Stanley Gibbons 2016",
                defaultCurrencyCode = "GBP",
            )

        val preview =
            CatalogBaselineImportEngine.buildPreview(
                parseResult = CatalogBaselineImportEngine.parseAuto(csv, sgOptions),
                referenceItems = listOf(sg509, scottAndMichel510, unattributedBare511),
                baselinesByRefId = emptyMap(),
                options = sgOptions,
            )

        assertEquals(1, preview.matchedRows.size)
        assertEquals("ref_sg_509", preview.matchedRows.single().referenceItemId)
        assertEquals("GB 509", preview.matchedRows.single().matchedCatalogCode)

        assertEquals(3, preview.unmatchedRows.size)
        val unmatchedByCode = preview.unmatchedRows.associateBy { it.rawCatalogCode }
        assertTrue(unmatchedByCode.getValue("510").reason.contains("Stanley Gibbons"))
        assertTrue(unmatchedByCode.getValue("510").reason.contains("another publisher"))
        assertTrue(unmatchedByCode.getValue("511").reason.contains("another publisher"))
        assertEquals("No matching Stanley Gibbons catalog item", unmatchedByCode.getValue("9999").reason)

        // Without a publisher filter ("Any Publisher"), cross-publisher matching still works.
        val anyPublisherOptions =
            sgOptions.copy(
                publisherId = null,
                publisherName = null,
                publisherCode = null,
            )
        val anyPreview =
            CatalogBaselineImportEngine.buildPreview(
                parseResult = CatalogBaselineImportEngine.parseAuto("catalog_code,mint\n510,35.00", anyPublisherOptions),
                referenceItems = listOf(sg509, scottAndMichel510, unattributedBare511),
                baselinesByRefId = emptyMap(),
                options = anyPublisherOptions,
            )
        assertEquals(1, anyPreview.matchedRows.size)
        assertEquals("ref_other_510", anyPreview.matchedRows.single().referenceItemId)
    }

    @Test
    fun buildPreviewWithSpecificPublisherMatchesByIdPrefixAndDefaultCatalogAttribution() {
        val byPublisherId =
            ReferenceItemModel(
                id = "ref_by_id",
                title = "Matched By Publisher UUID",
                categoryId = CategoryId("cat_stamps"),
                countryId = CountryId("gb"),
                catalogCode = "Mi 999",
                allCatalogs =
                    listOf(
                        CatalogReference(code = "uuid-pub-sg", name = "SG Concise", value = "GB 465"),
                    ),
            )
        val byExplicitPrefix =
            ReferenceItemModel(
                id = "ref_by_prefix",
                title = "Matched By Explicit SG Prefix",
                categoryId = CategoryId("cat_stamps"),
                countryId = CountryId("gb"),
                catalogCode = "SG 466",
            )
        val byDefaultCatalog =
            ReferenceItemModel(
                id = "ref_by_default",
                title = "Matched By Default Catalog Name",
                categoryId = CategoryId("cat_stamps"),
                countryId = CountryId("gb"),
                catalogCode = "467",
                defaultCatalogName = "SG",
                defaultCatalogFullName = "Stanley Gibbons",
            )
        val wrongPrefix =
            ReferenceItemModel(
                id = "ref_scott_prefix",
                title = "Scott Prefixed Stamp",
                categoryId = CategoryId("cat_stamps"),
                countryId = CountryId("gb"),
                catalogCode = "Sc 468",
            )

        val csv =
            """
            catalog_code,used
            465,0.20
            466,0.30
            467,0.40
            468,0.50
            """.trimIndent()
        val options =
            BaselineImportOptions(
                categoryId = "cat_stamps",
                countryId = "gb",
                publisherId = "uuid-pub-sg",
                publisherName = "Stanley Gibbons",
                publisherCode = "SG",
                defaultCatalogSource = "SG 2026",
                defaultCurrencyCode = "GBP",
            )

        val preview =
            CatalogBaselineImportEngine.buildPreview(
                parseResult = CatalogBaselineImportEngine.parseAuto(csv, options),
                referenceItems = listOf(byPublisherId, byExplicitPrefix, byDefaultCatalog, wrongPrefix),
                baselinesByRefId = emptyMap(),
                options = options,
            )

        val matchedIds = preview.matchedRows.map { it.referenceItemId }.toSet()
        assertEquals(setOf("ref_by_id", "ref_by_prefix", "ref_by_default"), matchedIds)
        assertEquals("GB 465", preview.matchedRows.first { it.referenceItemId == "ref_by_id" }.matchedCatalogCode)
        assertEquals(listOf("468"), preview.unmatchedRows.map { it.rawCatalogCode })
    }

    @Test
    fun baselineExtractorResponseFeedsDirectlyIntoImportEngine() {
        val json = kotlinx.serialization.json.Json { ignoreUnknownKeys = true }
        val rawStdout =
            """
            {
              "status": "success",
              "format": "json",
              "content": "{\"catalog_source\":\"SG 2026\",\"currency\":\"GBP\",\"baselines\":[{\"catalog_code\":\"465\",\"mint\":0.40,\"used\":0.20}]}",
              "savedPath": "/tmp/sg_2026_baselines.json",
              "warnings": []
            }
            """.trimIndent()
        val response =
            json.decodeFromString(
                org.edranor.omnix.feature.valuation.domain.BaselineExtractorResponse.serializer(),
                rawStdout,
            )
        assertTrue(response.isSuccess)
        assertEquals("/tmp/sg_2026_baselines.json", response.savedPath)

        val parsed = CatalogBaselineImportEngine.parseAuto(response.content!!)
        assertEquals(2, parsed.rows.size)
        assertEquals("SG 2026", parsed.rows[0].catalogSource)
        assertEquals(0.40, parsed.rows[0].catalogValue, 0.0001)
        assertEquals(0.20, parsed.rows[1].catalogValue, 0.0001)
    }

    @Test
    fun normalizeCatalogCode_stripsTrailingAndVarietySuffixDotsWhilePreservingNumericDecimals() {
        assertEquals("462wi", CatalogBaselineImportEngine.normalizeCatalogCode("462Wi."))
        assertEquals("462wi", CatalogBaselineImportEngine.normalizeCatalogCode("462.Wi"))
        assertEquals("gb462wi", CatalogBaselineImportEngine.normalizeCatalogCode("GB 462 wi."))
        assertEquals("123.1", CatalogBaselineImportEngine.normalizeCatalogCode("123.1"))
    }
}

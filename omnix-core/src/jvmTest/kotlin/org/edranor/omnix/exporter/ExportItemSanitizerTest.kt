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

package org.edranor.omnix.exporter

import org.edranor.omnix.feature.catalog.domain.CatalogReference
import org.edranor.omnix.feature.catalog.domain.CategoryId
import org.edranor.omnix.feature.catalog.domain.DataSourceId
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ExportItemSanitizerTest {
    private fun sampleItem(
        id: String = "item-uuid-1",
        sourceRef: String = "10001",
        majorRootRef: String? = null,
        minorRootRef: String? = null,
        overprintRootRef: String? = null,
    ): ReferenceItemModel =
        ReferenceItemModel(
            id = id,
            categoryId = CategoryId("stamps"),
            countryName = "Great Britain",
            title = "Penny Black",
            issueYear = 1840,
            faceValue = "1d",
            dataSourceId = DataSourceId("src_colnect"),
            dataSourceItemId = sourceRef,
            dataSourceCode = "colnect",
            dataSource = "Colnect",
            majorVariantRootDataSourceId = majorRootRef?.let { DataSourceId("src_colnect") },
            majorVariantRootDataSourceItemId = majorRootRef,
            minorVariantRootDataSourceId = minorRootRef?.let { DataSourceId("src_colnect") },
            minorVariantRootDataSourceItemId = minorRootRef,
            overprintRootDataSourceId = overprintRootRef?.let { DataSourceId("src_colnect") },
            overprintRootDataSourceItemId = overprintRootRef,
            catalogCode = "SG 1",
            catalogCodePrefix = "SG",
            catalogCodeNumber = 1.0,
            catalogCodeSuffix = null,
            defaultCatalogName = "SG",
            defaultCatalogFullName = "Stanley Gibbons",
            allCatalogs =
                listOf(
                    CatalogReference(code = "SG", name = "Stanley Gibbons", value = "GB 1"),
                    CatalogReference(code = "Sn", name = "Scott", value = "GB 1"),
                ),
            primaryImage = "https://colnect.com/img/10001.jpg",
            altImage = "https://colnect.com/img/10001_wmk.jpg",
            images = listOf("https://colnect.com/img/10001.jpg"),
            details =
                mapOf(
                    "Colors" to "Black",
                    "Perforation" to "imperforate",
                    "Catalog Codes" to "SG:GB 1, Sn:GB 1",
                    "Source" to "Colnect",
                    "Link" to "https://colnect.com/en/stamps/stamp/10001",
                    "ExternalUrl" to "https://colnect.com/en/stamps/stamp/10001",
                    "ColnectGroupId" to "10001",
                    "ColnectVariantGroupId" to "10001",
                    "Description" to "World's first adhesive postage stamp.",
                    "Notes" to "Plate 1a",
                    "Variant Note" to "Double letter",
                    "Images" to "10001.jpg",
                ),
        )

    @Test
    fun testIncludeAllReturnsUnchangedItems() {
        val item = sampleItem()
        val batch = ExportItemSanitizer.sanitizeBatch(listOf(item), ExportRedactionOptions.INCLUDE_ALL, includeImages = true)

        assertEquals(listOf(item), batch.items)
        assertTrue(batch.itemIdRemap.isEmpty())
    }

    @Test
    fun testExcludeCatalogRefsOnlyStripsCatalogFields() {
        val item = sampleItem()
        val batch =
            ExportItemSanitizer.sanitizeBatch(
                items = listOf(item),
                options = ExportRedactionOptions(includeCatalogRefs = false),
                includeImages = true,
            )

        val sanitized = batch.items.single()
        assertTrue(sanitized.allCatalogs.isEmpty())
        assertNull(sanitized.catalogCode)
        assertNull(sanitized.catalogCodePrefix)
        assertNull(sanitized.catalogCodeNumber)
        assertNull(sanitized.defaultCatalogName)
        assertNull(sanitized.defaultCatalogFullName)
        assertFalse(sanitized.details.containsKey("Catalog Codes"))
        // Source refs, descriptions, images, and factual attributes remain intact
        assertEquals("10001", sanitized.dataSourceItemId)
        assertEquals("World's first adhesive postage stamp.", sanitized.details["Description"])
        assertEquals("Black", sanitized.details["Colors"])
        assertEquals("https://colnect.com/img/10001.jpg", sanitized.primaryImage)
    }

    @Test
    fun testExcludeSourceRefsRemapsVariantsAndDropsDanglingLinks() {
        val parent = sampleItem(id = "colnect_10001", sourceRef = "10001")
        val majorChild = sampleItem(id = "child-major-uuid", sourceRef = "10002", majorRootRef = "10001")
        val minorChild = sampleItem(id = "child-minor-uuid", sourceRef = "10003", minorRootRef = "10001")
        val overprintChild = sampleItem(id = "child-overprint-uuid", sourceRef = "10004", overprintRootRef = "10001")
        val orphanChild = sampleItem(id = "child-orphan-uuid", sourceRef = "10005", minorRootRef = "99999")

        var seq = 0
        val batch =
            ExportItemSanitizer.sanitizeBatch(
                items = listOf(parent, majorChild, minorChild, overprintChild, orphanChild),
                options = ExportRedactionOptions(includeSourceRefs = false),
                includeImages = true,
                idGenerator = { "omnix-gen-${++seq}" },
            )

        // Parent had "colnect" in its ID so it gets an opaque UUID and appears in remap
        val sParent = batch.items[0]
        assertEquals("omnix-gen-1", sParent.id)
        assertEquals("omnix-gen-1", batch.itemIdRemap["colnect_10001"])
        assertEquals(DataSourceId("src_omnix"), sParent.dataSourceId)
        assertEquals("omnix-gen-1", sParent.dataSourceItemId)
        assertNull(sParent.dataSourceCode)
        assertNull(sParent.dataSource)
        assertFalse(sParent.details.containsKey("Link"))
        assertFalse(sParent.details.containsKey("ExternalUrl"))
        assertFalse(sParent.details.containsKey("ColnectGroupId"))
        assertFalse(sParent.details.containsKey("ColnectVariantGroupId"))
        assertFalse(sParent.details.containsKey("Source"))

        // Children keep their opaque UUIDs and remap variant roots to parent's exported Omnix ID
        val sMajor = batch.items[1]
        assertEquals("child-major-uuid", sMajor.id)
        assertEquals(DataSourceId("src_omnix"), sMajor.majorVariantRootDataSourceId)
        assertEquals("omnix-gen-1", sMajor.majorVariantRootDataSourceItemId)

        val sMinor = batch.items[2]
        assertEquals(DataSourceId("src_omnix"), sMinor.minorVariantRootDataSourceId)
        assertEquals("omnix-gen-1", sMinor.minorVariantRootDataSourceItemId)

        val sOverprint = batch.items[3]
        assertEquals(DataSourceId("src_omnix"), sOverprint.overprintRootDataSourceId)
        assertEquals("omnix-gen-1", sOverprint.overprintRootDataSourceItemId)

        // Orphan whose parent (99999) was not in the exported batch has its dangling link dropped
        val sOrphan = batch.items[4]
        assertNull(sOrphan.minorVariantRootDataSourceId)
        assertNull(sOrphan.minorVariantRootDataSourceItemId)
    }

    @Test
    fun testExcludeDescriptionsAndImagesPreservesFactualFields() {
        val item = sampleItem()
        val batch =
            ExportItemSanitizer.sanitizeBatch(
                items = listOf(item),
                options = ExportRedactionOptions(includeDescriptions = false),
                includeImages = false,
            )

        val sanitized = batch.items.single()
        assertFalse(sanitized.details.containsKey("Description"))
        assertFalse(sanitized.details.containsKey("Notes"))
        assertFalse(sanitized.details.containsKey("Variant Note"))
        assertFalse(sanitized.details.containsKey("Images"))
        assertNull(sanitized.primaryImage)
        assertNull(sanitized.altImage)
        assertTrue(sanitized.images.isEmpty())
        // Factual fields preserved
        assertEquals("Penny Black", sanitized.title)
        assertEquals("Great Britain", sanitized.countryName)
        assertEquals(1840L, sanitized.issueYear)
        assertEquals("Black", sanitized.details["Colors"])
        assertEquals("imperforate", sanitized.details["Perforation"])
    }

    @Test
    fun testFilenameSuffixForFullPartialAndPublicExports() {
        assertNull(ExportRedactionOptions.INCLUDE_ALL.filenameSuffix(isJson = true, includeImages = true))
        assertNull(ExportRedactionOptions.INCLUDE_ALL.filenameSuffix(isJson = false, includeImages = true))

        assertEquals("public", ExportRedactionOptions.PUBLIC_SAFE.filenameSuffix(isJson = true, includeImages = false))
        assertEquals("public", ExportRedactionOptions.PUBLIC_SAFE.filenameSuffix(isJson = false, includeImages = true))

        // Partial redaction in JSON (PUBLIC_SAFE but images still included)
        assertEquals("redacted", ExportRedactionOptions.PUBLIC_SAFE.filenameSuffix(isJson = true, includeImages = true))
        // Partial redaction in CSV (only catalog refs excluded)
        assertEquals(
            "redacted",
            ExportRedactionOptions(includeCatalogRefs = false).filenameSuffix(isJson = false, includeImages = true),
        )
        // Images excluded only in JSON
        assertEquals("redacted", ExportRedactionOptions.INCLUDE_ALL.filenameSuffix(isJson = true, includeImages = false))
    }

    @Test
    fun testCoinMd5SuffixedSourceRefRemapsBareMajorAndOverprintVariantRoots() {
        // Variant appears BEFORE root to verify root-candidate preference over non-root items in the same group
        val majorVariant =
            sampleItem(
                id = "coin-major-uuid",
                sourceRef = "21245_deadbeef",
                majorRootRef = "21245",
            ).copy(details = mapOf("ColnectGroupId" to "21245", "Composition" to "Gold"))
        val overprintVariant =
            sampleItem(
                id = "note-overprint-uuid",
                sourceRef = "21299_cafebabe",
                overprintRootRef = "21245",
            ).copy(details = mapOf("ColnectGroupId" to "21299"))
        val rootCoin =
            sampleItem(
                id = "coin-root-uuid",
                sourceRef = "21245_a1b2c3d4",
            ).copy(details = mapOf("ColnectGroupId" to "21245", "Composition" to "Gold"))

        val batch =
            ExportItemSanitizer.sanitizeBatch(
                items = listOf(majorVariant, overprintVariant, rootCoin),
                options = ExportRedactionOptions(includeSourceRefs = false),
                includeImages = true,
            )

        val sMajor = batch.items[0]
        val sOverprint = batch.items[1]
        val sRoot = batch.items[2]

        assertEquals("coin-root-uuid", sRoot.id)
        assertEquals(DataSourceId("src_omnix"), sMajor.majorVariantRootDataSourceId)
        assertEquals("coin-root-uuid", sMajor.majorVariantRootDataSourceItemId)
        assertEquals(DataSourceId("src_omnix"), sOverprint.overprintRootDataSourceId)
        assertEquals("coin-root-uuid", sOverprint.overprintRootDataSourceItemId)
        assertEquals("Gold", sRoot.details["Composition"])
    }

    @Test
    fun testExtendedCatalogOrderingAndSourceMetadataKeysStripped() {
        val item =
            sampleItem().copy(
                details =
                    mapOf(
                        "Colors" to "Black",
                        "Ord Mi" to "0001",
                        "Ord Sg" to "0001",
                        "Ord Sn" to "0001",
                        "Ord Yt" to "0001",
                        "Catalog Ref" to "SG 1",
                        "Publisher" to "Stanley Gibbons",
                        "Data Source" to "Colnect",
                        "Data Source Code" to "colnect",
                        "Data Source Item ID" to "10001",
                    ),
            )

        val batch =
            ExportItemSanitizer.sanitizeBatch(
                items = listOf(item),
                options = ExportRedactionOptions(includeCatalogRefs = false, includeSourceRefs = false),
                includeImages = true,
            )

        val details = batch.items.single().details
        assertEquals(mapOf("Colors" to "Black"), details)
    }

    @Test
    fun testNormalizedSelfReferentialRootPreferredOverEarlierVariant() {
        // ColnectVariantNormalizer writes minorVariantRootDataSourceItemId = own dataSourceItemId on the root item.
        val earlierVariant =
            sampleItem(
                id = "coin-variant-uuid",
                sourceRef = "21245_deadbeef",
                minorRootRef = "21245_a1b2c3d4",
                majorRootRef = "21245",
            ).copy(details = mapOf("ColnectGroupId" to "21245"))
        val normalizedRoot =
            sampleItem(
                id = "coin-root-uuid",
                sourceRef = "21245_a1b2c3d4",
                minorRootRef = "21245_a1b2c3d4",
            ).copy(details = mapOf("ColnectGroupId" to "21245"))

        val batch =
            ExportItemSanitizer.sanitizeBatch(
                items = listOf(earlierVariant, normalizedRoot),
                options = ExportRedactionOptions(includeSourceRefs = false),
                includeImages = true,
            )

        val sVariant = batch.items[0]
        val sRoot = batch.items[1]
        assertEquals("coin-root-uuid", sVariant.majorVariantRootDataSourceItemId)
        assertEquals("coin-root-uuid", sVariant.minorVariantRootDataSourceItemId)
        assertEquals("coin-root-uuid", sRoot.minorVariantRootDataSourceItemId)
    }
}

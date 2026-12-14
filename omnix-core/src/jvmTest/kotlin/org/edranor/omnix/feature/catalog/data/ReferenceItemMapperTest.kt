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

package org.edranor.omnix.feature.catalog.data

import org.edranor.omnix.database.GetAllReferenceItemImages
import org.edranor.omnix.database.GetImagesForReferenceItem
import org.edranor.omnix.database.Reference_item
import org.edranor.omnix.database.Reference_item_image
import org.edranor.omnix.database.Reference_item_view
import org.edranor.omnix.feature.catalog.domain.CatalogReference
import org.edranor.omnix.feature.catalog.domain.CategoryId
import org.edranor.omnix.feature.catalog.domain.CountryId
import org.edranor.omnix.feature.catalog.domain.DataSourceId
import org.edranor.omnix.feature.catalog.domain.DenominationId
import org.edranor.omnix.feature.catalog.domain.ReferenceItemImageModel
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ReferenceItemMapperTest {
    @Test
    fun testParseDetailsJson_nullOrBlank() {
        assertEquals(emptyMap(), parseDetailsJson(null))
        assertEquals(emptyMap(), parseDetailsJson(""))
        assertEquals(emptyMap(), parseDetailsJson("   "))
    }

    @Test
    fun testParseDetailsJson_invalidJson() {
        assertEquals(emptyMap(), parseDetailsJson("not json"))
        assertEquals(emptyMap(), parseDetailsJson("{unclosed json"))
        assertEquals(emptyMap(), parseDetailsJson("[1, 2, 3]"))
    }

    @Test
    fun testParseDetailsJson_validJsonPrimitivesAndObjects() {
        val json =
            """
            {
                "color": "blue",
                "width": 25,
                "rare": true,
                "nested": {"key": "val"}
            }
            """.trimIndent()

        val parsed = parseDetailsJson(json)
        assertEquals("blue", parsed["color"])
        assertEquals("25", parsed["width"])
        assertEquals("true", parsed["rare"])
        assertEquals("{\"key\":\"val\"}", parsed["nested"])
    }

    @Test
    fun testMapToDomainModel_full() {
        val model =
            mapToDomainModel(
                id = "item_123",
                category_id = "cat_1",
                category_code = "stamps",
                category_name = "Stamps",
                country_id = "c_1",
                country_name = "United Kingdom",
                country_code = "GB",
                country_short_name = "UK",
                title = "Penny Black",
                issue_year = 1840L,
                issue_date = "1840-05-06",
                issue_date_num = 18400506L,
                face_value = "1d",
                face_value_num = 0.01,
                denomination_id = "denom_1",
                denomination_name = "Penny",
                denomination_symbol = "d",
                denomination_display_name = "One Penny",
                denomination_is_symbol_prefix = 0L,
                data_source_id = "ds_1",
                data_source_item_id = "colnect_123",
                major_variant_root_data_source_id = "ds_root_1",
                major_variant_root_data_source_item_id = "root_item_1",
                minor_variant_root_data_source_id = "ds_min_1",
                minor_variant_root_data_source_item_id = "min_item_1",
                overprint_root_data_source_id = "ds_ovr_1",
                overprint_root_data_source_item_id = "ovr_item_1",
                catalog_code = "SG 1",
                catalog_code_prefix = "SG ",
                catalog_code_number = 1.0,
                catalog_code_suffix = null,
                default_catalog_name = "Stanley Gibbons",
                default_catalog_full_name = "Stanley Gibbons Stamp Catalogue",
                source_code = "COLNECT",
                source_full_name = "Colnect Database",
                all_catalogs_string = "SG::Stanley Gibbons::1|||Mi::Michel::1|||InvalidCatalogPart",
                primary_image_path = "/images/penny_black.jpg",
                alt_image_path = "/images/penny_black_back.jpg",
                all_images_string = "/images/penny_black.jpg|||/images/penny_black_back.jpg|||",
                details = "{\"watermark\": \"Crown\"}",
            )

        assertEquals("item_123", model.id)
        assertEquals(CategoryId("cat_1"), model.categoryId)
        assertEquals("stamps", model.categoryCode)
        assertEquals("Stamps", model.categoryName)
        assertEquals(CountryId("c_1"), model.countryId)
        assertEquals("United Kingdom", model.countryName)
        assertEquals("GB", model.countryCode)
        assertEquals("UK", model.countryShortName)
        assertEquals("Penny Black", model.title)
        assertEquals(1840L, model.issueYear)
        assertEquals("1840-05-06", model.issueDate)
        assertEquals(18400506L, model.issueDateNum)
        assertEquals("1d", model.faceValue)
        assertEquals(0.01, model.faceValueNum)
        assertEquals(DenominationId("denom_1"), model.denominationId)
        assertEquals("Penny", model.denominationName)
        assertEquals("d", model.denominationSymbol)
        assertEquals("One Penny", model.denominationDisplayName)
        assertFalse(model.denominationIsSymbolPrefix)
        assertEquals(DataSourceId("ds_1"), model.dataSourceId)
        assertEquals("colnect_123", model.dataSourceItemId)
        assertEquals(DataSourceId("ds_root_1"), model.majorVariantRootDataSourceId)
        assertEquals("root_item_1", model.majorVariantRootDataSourceItemId)
        assertEquals(DataSourceId("ds_min_1"), model.minorVariantRootDataSourceId)
        assertEquals("min_item_1", model.minorVariantRootDataSourceItemId)
        assertEquals(DataSourceId("ds_ovr_1"), model.overprintRootDataSourceId)
        assertEquals("ovr_item_1", model.overprintRootDataSourceItemId)
        assertEquals("SG 1", model.catalogCode)
        assertEquals("SG ", model.catalogCodePrefix)
        assertEquals(1.0, model.catalogCodeNumber)
        assertNull(model.catalogCodeSuffix)
        assertEquals("Stanley Gibbons", model.defaultCatalogName)
        assertEquals("Stanley Gibbons Stamp Catalogue", model.defaultCatalogFullName)
        assertEquals("COLNECT", model.dataSourceCode)
        assertEquals("Colnect Database", model.dataSource)
        assertEquals(
            listOf(
                CatalogReference(code = "SG", name = "Stanley Gibbons", value = "1"),
                CatalogReference(code = "Mi", name = "Michel", value = "1"),
            ),
            model.allCatalogs,
        )
        assertEquals("/images/penny_black.jpg", model.primaryImage)
        assertEquals("/images/penny_black_back.jpg", model.altImage)
        assertEquals(listOf("/images/penny_black.jpg", "/images/penny_black_back.jpg"), model.images)
        assertEquals("Crown", model.details["watermark"])
    }

    @Test
    fun testMapToDomainModel_denominationIsSymbolPrefixTrue() {
        val model =
            mapToDomainModel(
                id = "item_1",
                category_id = null, category_code = null, category_name = null,
                country_id = null, country_name = null, country_code = null, country_short_name = null,
                title = "Title", issue_year = null, issue_date = null, issue_date_num = null,
                face_value = null, face_value_num = null, denomination_id = null,
                denomination_name = null, denomination_symbol = null, denomination_display_name = null,
                denomination_is_symbol_prefix = 1L,
                data_source_id = null, data_source_item_id = null,
                major_variant_root_data_source_id = null, major_variant_root_data_source_item_id = null,
                minor_variant_root_data_source_id = null, minor_variant_root_data_source_item_id = null,
                overprint_root_data_source_id = null, overprint_root_data_source_item_id = null,
                catalog_code = null, default_catalog_name = null, default_catalog_full_name = null,
                source_code = null, source_full_name = null,
                all_catalogs_string = "", primary_image_path = null, alt_image_path = null,
                all_images_string = "", details = null,
            )
        assertTrue(model.denominationIsSymbolPrefix)
        assertTrue(model.allCatalogs.isEmpty())
        assertTrue(model.images.isEmpty())
        assertNull(model.categoryId)
        assertNull(model.countryId)
    }

    @Test
    fun testReferenceItemToDomainModel() {
        val entity =
            Reference_item(
                id = "raw_1",
                category_id = "c_1",
                country_id = "co_1",
                section_id = null,
                title = "Raw Item",
                issue_year = 1999L,
                issue_date = "1999-01-01",
                issue_date_num = 19990101L,
                face_value = "5",
                face_value_num = 5.0,
                face_value_inscription = "FIVE SHILLINGS",
                additional_text = "Coronation",
                denomination_id = "d_1",
                data_source_id = "ds_1",
                data_source_item_id = "item_99",
                details = "{\"edition\": \"1st\"}",
                created_at = "2026-01-01",
                updated_at = "2026-01-02",
                subject = null,
            )

        val domain = entity.toDomainModel()
        assertEquals("raw_1", domain.id)
        assertEquals(CategoryId("c_1"), domain.categoryId)
        assertEquals(CountryId("co_1"), domain.countryId)
        assertEquals("Raw Item", domain.title)
        assertEquals(1999L, domain.issueYear)
        assertEquals("1999-01-01", domain.issueDate)
        assertEquals(19990101L, domain.issueDateNum)
        assertEquals("5", domain.faceValue)
        assertEquals(5.0, domain.faceValueNum)
        assertEquals("FIVE SHILLINGS", domain.faceValueInscription)
        assertEquals("Coronation", domain.additionalText)
        assertEquals(DenominationId("d_1"), domain.denominationId)
        assertEquals(DataSourceId("ds_1"), domain.dataSourceId)
        assertEquals("item_99", domain.dataSourceItemId)
        assertEquals("1st", domain.details["edition"])
        assertNull(domain.categoryCode)
        assertNull(domain.countryName)
    }

    @Test
    fun testReferenceItemImageToDomainModel() {
        val imageEntity =
            Reference_item_image(
                id = "img_1",
                reference_item_id = "raw_1",
                image_hash = "hash123",
                original_filename = "stamp.png",
                is_primary = 1L,
                is_alt_image = 0L,
                sort_order = 2L,
                created_at = "2026-01-01",
                caption = "Sample caption",
            )

        val domainImage = imageEntity.toDomainModel()
        assertEquals("img_1", domainImage.id)
        assertEquals("raw_1", domainImage.referenceItemId)
        assertEquals("stamp.png", domainImage.originalFilename)
        assertEquals("Sample caption", domainImage.caption)
        assertNull(domainImage.imageData)
        assertEquals(1L, domainImage.isPrimary)
        assertEquals(0L, domainImage.isAltImage)
        assertEquals(2L, domainImage.sortOrder)
        assertEquals("2026-01-01", domainImage.createdAt)
    }

    @Test
    fun testGetImagesForReferenceItemToDomainModel() {
        val dummyBytes = byteArrayOf(1, 2, 3)
        val entity =
            GetImagesForReferenceItem(
                id = "img_1",
                reference_item_id = "raw_1",
                image_hash = "hash123",
                original_filename = "stamp.png",
                caption = null,
                image_data = dummyBytes,
                is_primary = 1L,
                is_alt_image = 0L,
                sort_order = 2L,
                created_at = "2026-01-01",
            )

        val domainImage = entity.toDomainModel()
        assertEquals("img_1", domainImage.id)
        assertEquals("raw_1", domainImage.referenceItemId)
        assertEquals("stamp.png", domainImage.originalFilename)
        assertEquals(dummyBytes.toList(), domainImage.imageData?.toList())
        assertEquals(1L, domainImage.isPrimary)
        assertEquals(0L, domainImage.isAltImage)
        assertEquals(2L, domainImage.sortOrder)
        assertEquals("2026-01-01", domainImage.createdAt)
    }

    @Test
    fun testGetAllReferenceItemImagesToDomainModel() {
        val dummyBytes = byteArrayOf(4, 5, 6)
        val entity =
            GetAllReferenceItemImages(
                id = "img_2",
                reference_item_id = "raw_2",
                image_hash = "hash456",
                original_filename = "stamp2.png",
                caption = null,
                image_data = dummyBytes,
                is_primary = 0L,
                is_alt_image = 1L,
                sort_order = 1L,
                created_at = "2026-01-02",
            )

        val domainImage = entity.toDomainModel()
        assertEquals("img_2", domainImage.id)
        assertEquals("raw_2", domainImage.referenceItemId)
        assertEquals("stamp2.png", domainImage.originalFilename)
        assertEquals(dummyBytes.toList(), domainImage.imageData?.toList())
        assertEquals(0L, domainImage.isPrimary)
        assertEquals(1L, domainImage.isAltImage)
        assertEquals(1L, domainImage.sortOrder)
        assertEquals("2026-01-02", domainImage.createdAt)
    }

    @Test
    fun testReferenceItemViewToDomainModel() {
        val view =
            Reference_item_view(
                id = "v_1",
                category_id = "cat_1",
                country_id = "co_1",
                title = "View Item",
                issue_year = 2020L,
                issue_date = "2020-03-01",
                issue_date_num = 20200301L,
                face_value = "10p",
                face_value_num = 0.1,
                face_value_inscription = "TEN PENCE",
                additional_text = "Machin",
                denomination_id = "den_1",
                data_source_id = "ds_1",
                data_source_item_id = "ref_10",
                major_variant_root_data_source_id = null,
                major_variant_root_data_source_item_id = null,
                minor_variant_root_data_source_id = null,
                minor_variant_root_data_source_item_id = null,
                overprint_root_data_source_id = null,
                overprint_root_data_source_item_id = null,
                details = "{\"Color\":\"Blue\"}",
                created_at = "2026-01-01",
                updated_at = "2026-01-02",
                subject = null,
                category_code = "stamps",
                category_name = "Stamps",
                country_name = "United Kingdom",
                country_code = "GB",
                country_display_name = "UK",
                country_short_name = "UK",
                section_id = null,
                section_name = null,
                section_display_name = null,
                catalog_code = "SG 10",
                catalog_code_prefix = "SG ",
                catalog_code_number = 10.0,
                catalog_code_suffix = null,
                default_catalog_name = "SG",
                default_catalog_full_name = "Stanley Gibbons",
                all_catalogs_string = "SG::Stanley Gibbons::10",
                source_code = "CLN",
                source_full_name = "Colnect",
                denomination_name = "Pence",
                denomination_symbol = "p",
                denomination_display_name = "Ten Pence",
                denomination_is_symbol_prefix = 0L,
                primary_image_path = "/images/view.jpg",
                alt_image_path = null,
                all_images_string = "/images/view.jpg",
            )

        val domain = view.toDomainModel()
        assertEquals("v_1", domain.id)
        assertEquals(CategoryId("cat_1"), domain.categoryId)
        assertEquals("stamps", domain.categoryCode)
        assertEquals("Stamps", domain.categoryName)
        assertEquals(CountryId("co_1"), domain.countryId)
        assertEquals("United Kingdom", domain.countryName)
        assertEquals("GB", domain.countryCode)
        assertEquals("UK", domain.countryShortName)
        assertEquals("View Item", domain.title)
        assertEquals(2020L, domain.issueYear)
        assertEquals("2020-03-01", domain.issueDate)
        assertEquals(20200301L, domain.issueDateNum)
        assertEquals("10p", domain.faceValue)
        assertEquals(0.1, domain.faceValueNum)
        assertEquals("TEN PENCE", domain.faceValueInscription)
        assertEquals("Machin", domain.additionalText)
        assertEquals(DenominationId("den_1"), domain.denominationId)
        assertEquals("Pence", domain.denominationName)
        assertEquals("p", domain.denominationSymbol)
        assertEquals("Ten Pence", domain.denominationDisplayName)
        assertFalse(domain.denominationIsSymbolPrefix)
        assertEquals(DataSourceId("ds_1"), domain.dataSourceId)
        assertEquals("ref_10", domain.dataSourceItemId)
        assertEquals("SG 10", domain.catalogCode)
        assertEquals("SG ", domain.catalogCodePrefix)
        assertEquals(10.0, domain.catalogCodeNumber)
        assertNull(domain.catalogCodeSuffix)
        assertEquals("SG", domain.defaultCatalogName)
        assertEquals("Stanley Gibbons", domain.defaultCatalogFullName)
        assertEquals("CLN", domain.dataSourceCode)
        assertEquals("Colnect", domain.dataSource)
        assertEquals(1, domain.allCatalogs.size)
        assertEquals("/images/view.jpg", domain.primaryImage)
        assertEquals(listOf("/images/view.jpg"), domain.images)
        assertEquals("Blue", domain.details["Color"])
    }

    @Test
    fun testReferenceItemImageModel_equalsAndHashCode() {
        val model1 =
            ReferenceItemImageModel(
                id = "img_1",
                referenceItemId = "item_1",
                originalFilename = "file.png",
                imageData = byteArrayOf(1, 2, 3),
                isPrimary = 1L,
                isAltImage = 0L,
                sortOrder = 1L,
                createdAt = "2026-01-01",
            )
        val model2 =
            ReferenceItemImageModel(
                id = "img_1",
                referenceItemId = "item_1",
                originalFilename = "file.png",
                imageData = byteArrayOf(1, 2, 3),
                isPrimary = 1L,
                isAltImage = 0L,
                sortOrder = 1L,
                createdAt = "2026-01-01",
            )
        val modelPrimaryDifferent = model1.copy(isPrimary = 0L)
        val modelAltDifferent = model1.copy(isAltImage = 1L)
        val modelSortDifferent = model1.copy(sortOrder = 2L)
        val modelDataDifferent = model1.copy(imageData = byteArrayOf(9, 9, 9))

        assertEquals(model1, model2)
        assertEquals(model1.hashCode(), model2.hashCode())

        assertNotEquals(model1, modelPrimaryDifferent)
        assertNotEquals(model1, modelAltDifferent)
        assertNotEquals(model1, modelSortDifferent)
        assertNotEquals(model1, modelDataDifferent)
        assertNotEquals(model1, model1.copy(imageHash = "abc123"))
    }

    @Test
    fun testGetImagesForReferenceItem_mapsImageHash() {
        val row =
            org.edranor.omnix.database.GetImagesForReferenceItem(
                id = "img_ref_1",
                reference_item_id = "ref_coin_61930",
                image_hash = "deadbeef1234",
                original_filename = "coin_61930.jpg",
                caption = null,
                is_primary = 1L,
                is_alt_image = 0L,
                sort_order = 0L,
                created_at = "2026-12-07",
                image_data = byteArrayOf(1, 2, 3),
            )
        val model = row.toDomainModel()
        assertEquals("deadbeef1234", model.imageHash)
    }
}

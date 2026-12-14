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

package org.edranor.omnix.feature.catalog.domain

import org.edranor.omnix.database.Reference_item_view
import org.edranor.omnix.feature.catalog.data.toDomainModel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ReferenceItemModelTest {
    private fun createTestModel(
        id: String = "uuid123",
        categoryId: String? = null,
        categoryCode: String? = null,
        categoryName: String? = null,
        sourceId: String? = null,
        sourceRef: String? = null,
        details: Map<String, String>? = null,
    ): ReferenceItemModel {
        return ReferenceItemModel(
            id = id,
            categoryId = categoryId?.let { org.edranor.omnix.feature.catalog.domain.CategoryId(it) },
            categoryCode = categoryCode,
            categoryName = categoryName,
            countryId = null,
            countryName = null,
            countryShortName = null,
            title = "",
            issueYear = null,
            issueDate = null,
            issueDateNum = null,
            faceValue = null,
            faceValueNum = null,
            denominationId = null,
            denominationName = null,
            denominationSymbol = null,
            denominationDisplayName = null,
            denominationIsSymbolPrefix = false,
            dataSourceId = sourceId?.let { org.edranor.omnix.feature.catalog.domain.DataSourceId(it) },
            dataSourceItemId = sourceRef,
            details = details ?: emptyMap(),
            catalogCode = null,
            defaultCatalogName = null,
            defaultCatalogFullName = null,
            dataSourceCode = null,
            dataSource = null,
            allCatalogs = emptyList(),
            primaryImage = null,
            images = emptyList(),
        )
    }

    @Test
    fun `toDomainModel parses all_catalogs_string correctly`() {
        // Arrange
        val delimitedString = "sg::Stanley Gibbons::123|||sc::Scott::456"
        val mockData =
            Reference_item_view(
                id = "1",
                category_id = "cat1", category_code = "cat_stamps", category_name = "Stamps",
                country_id = "country1",
                title = "Test Stamp",
                subject = null,
                face_value = "1.0",
                face_value_num = 1.0,
                face_value_inscription = null,
                additional_text = null,
                denomination_id = "denom1",
                country_name = "Test Country",
                country_code = "XX",
                country_display_name = "TC",
                country_short_name = "TC",
                section_id = null,
                section_name = null,
                section_display_name = null,
                catalog_code = "123",
                catalog_code_prefix = null,
                catalog_code_number = 123.0,
                catalog_code_suffix = null,
                default_catalog_name = "sg",
                default_catalog_full_name = "Stanley Gibbons",
                all_catalogs_string = delimitedString,
                source_code = "colnect",
                source_full_name = "Colnect",
                denomination_name = "Pound",
                denomination_symbol = "£",
                denomination_display_name = "£",
                denomination_is_symbol_prefix = 1L,
                primary_image_path = null,
                issue_year = 2023,
                issue_date = "2023-01-01",
                issue_date_num = 20230101L,
                data_source_id = "src1",
                data_source_item_id = "ref1",
                major_variant_root_data_source_id = null,
                major_variant_root_data_source_item_id = null,
                minor_variant_root_data_source_id = null,
                minor_variant_root_data_source_item_id = null,
                overprint_root_data_source_id = null,
                overprint_root_data_source_item_id = null,
                details = "{}",
                created_at = "2020-01-01",
                updated_at = "2020-01-01",
                all_images_string = "[]",
                alt_image_path = null,
            )

        // Act
        val domainModel = mockData.toDomainModel()

        // Assert
        assertEquals(2, domainModel.allCatalogs.size)
        assertEquals("sg", domainModel.allCatalogs[0].code)
        assertEquals("Stanley Gibbons", domainModel.allCatalogs[0].name)
        assertEquals("123", domainModel.allCatalogs[0].value)

        assertEquals("sc", domainModel.allCatalogs[1].code)
        assertEquals("Scott", domainModel.allCatalogs[1].name)
        assertEquals("456", domainModel.allCatalogs[1].value)
    }

    @Test
    fun `toDomainModel maps variant root references correctly`() {
        val mockData =
            Reference_item_view(
                id = "item_var_test",
                category_id = "cat1", category_code = "stamps", category_name = "Stamps",
                country_id = "country1", country_name = "Testland", country_code = "TL",
                country_display_name = "TL", country_short_name = "TL",
                section_id = null, section_name = null, section_display_name = null,
                title = "Variant Test Stamp",
                subject = null,
                face_value = "1.0", face_value_num = 1.0,
                face_value_inscription = null, additional_text = null,
                denomination_id = "denom1", denomination_name = "Pound", denomination_symbol = "£",
                denomination_display_name = "£", denomination_is_symbol_prefix = 1L,
                data_source_id = "src1", data_source_item_id = "ds_item_1",
                major_variant_root_data_source_id = "src_maj", major_variant_root_data_source_item_id = "maj_123",
                minor_variant_root_data_source_id = "src_min", minor_variant_root_data_source_item_id = "min_456",
                overprint_root_data_source_id = "src_ovp", overprint_root_data_source_item_id = "ovp_789",
                catalog_code = null,
                catalog_code_prefix = null,
                catalog_code_number = null,
                catalog_code_suffix = null,
                default_catalog_name = null, default_catalog_full_name = null,
                source_code = "colnect", source_full_name = "Colnect",
                all_catalogs_string = "", primary_image_path = null, alt_image_path = null,
                all_images_string = "", issue_year = 2024, issue_date = "2024-01-01", issue_date_num = 20240101L,
                details = "{}", created_at = "2024-01-01", updated_at = "2024-01-01",
            )

        val model = mockData.toDomainModel()
        assertEquals("src_maj", model.majorVariantRootDataSourceId?.value)
        assertEquals("maj_123", model.majorVariantRootDataSourceItemId)
        assertEquals("maj_123", model.majorVariantRootSourceRef)

        assertEquals("src_min", model.minorVariantRootDataSourceId?.value)
        assertEquals("min_456", model.minorVariantRootDataSourceItemId)
        assertEquals("min_456", model.minorVariantRootSourceRef)

        assertEquals("src_ovp", model.overprintRootDataSourceId?.value)
        assertEquals("ovp_789", model.overprintRootDataSourceItemId)
        assertEquals("ovp_789", model.overprintRootSourceRef)
    }

    @Test
    fun `toDomainModel handles empty or null all_catalogs_string safely`() {
        // Arrange
        val mockDataNull =
            Reference_item_view(
                id = "1",
                category_id = "cat1", category_code = "cat_stamps", category_name = "Stamps",
                country_id = "country1",
                title = "Test Stamp",
                subject = null,
                face_value = null,
                face_value_num = null,
                face_value_inscription = null,
                additional_text = null,
                denomination_id = null,
                country_name = null,
                country_code = null,
                country_display_name = null,
                country_short_name = null,
                section_id = null,
                section_name = null,
                section_display_name = null,
                catalog_code = null,
                catalog_code_prefix = null,
                catalog_code_number = null,
                catalog_code_suffix = null,
                default_catalog_name = null,
                default_catalog_full_name = null,
                all_catalogs_string = "",
                source_code = null,
                source_full_name = null,
                denomination_name = "",
                denomination_symbol = "",
                denomination_display_name = "",
                denomination_is_symbol_prefix = 1L,
                primary_image_path = null,
                issue_year = null,
                issue_date = null,
                issue_date_num = null,
                data_source_id = null,
                data_source_item_id = null,
                major_variant_root_data_source_id = null,
                major_variant_root_data_source_item_id = null,
                minor_variant_root_data_source_id = null,
                minor_variant_root_data_source_item_id = null,
                overprint_root_data_source_id = null,
                overprint_root_data_source_item_id = null,
                details = null,
                all_images_string = "",
                created_at = "2020-01-01",
                updated_at = "2020-01-01",
                alt_image_path = null,
            )

        val mockDataEmpty = mockDataNull.copy(all_catalogs_string = "")

        // Act
        val domainModelNull = mockDataNull.toDomainModel()
        val domainModelEmpty = mockDataEmpty.toDomainModel()

        // Assert
        assertTrue(domainModelNull.allCatalogs.isEmpty())
        assertTrue(domainModelEmpty.allCatalogs.isEmpty())
    }

    @Test
    fun `getExternalUrl uses ExternalUrl from details if available`() {
        val model =
            createTestModel(
                id = "uuid123",
                categoryId = "uuid_cat",
                sourceId = "src_colnect",
                sourceRef = "12345",
                details = mapOf("ExternalUrl" to "https://colnect.com/en/stamps/stamp/12345"),
            )
        kotlin.test.assertEquals("https://colnect.com/en/stamps/stamp/12345", model.getExternalUrl())
    }

    @Test
    fun `getExternalUrl falls back to Link from details if ExternalUrl is missing`() {
        val model =
            createTestModel(
                id = "uuid123",
                categoryId = "cat_coins",
                sourceId = "src_colnect",
                sourceRef = "54321",
                details = mapOf("Link" to "https://colnect.com/en/coins/coin/54321"),
            )
        kotlin.test.assertEquals("https://colnect.com/en/coins/coin/54321", model.getExternalUrl())
    }

    @Test
    fun `isBanknote returns true for banknote categories`() {
        assertTrue(createTestModel(categoryCode = "banknotes").isBanknote)
        assertTrue(createTestModel(categoryCode = "banknote").isBanknote)
        assertTrue(createTestModel(categoryCode = "BANKNOTES").isBanknote)
        assertTrue(createTestModel(categoryCode = "paper_money").isBanknote)
        assertTrue(createTestModel(categoryCode = "currency").isBanknote)
        assertTrue(createTestModel(categoryName = "Banknotes").isBanknote)
        assertTrue(createTestModel(categoryName = "Paper Money").isBanknote)
        assertTrue(createTestModel(categoryName = "World Currency").isBanknote)
        assertTrue(createTestModel(categoryId = "cat_banknotes").isBanknote)
        assertTrue(createTestModel(categoryId = "paper_money_1").isBanknote)
    }

    @Test
    fun `isBanknote returns false for non-banknote categories`() {
        kotlin.test.assertFalse(createTestModel(categoryCode = "coins").isBanknote)
        kotlin.test.assertFalse(createTestModel(categoryCode = "stamps").isBanknote)
        kotlin.test.assertFalse(createTestModel(categoryName = "Coins").isBanknote)
        kotlin.test.assertFalse(createTestModel(categoryName = "Stamps").isBanknote)
        kotlin.test.assertFalse(createTestModel().isBanknote)
    }

    @Test
    fun `displayCountry and countryDisplayName use countryShortName when present`() {
        val item =
            ReferenceItemModel(
                id = "ref1",
                title = "Item 1",
                countryName = "United Kingdom of Great Britain & Northern Ireland",
                countryShortName = "Great Britain",
            )
        assertEquals("Great Britain", item.displayCountry)
        assertEquals("Great Britain", item.countryDisplayName)
        assertEquals("Great Britain", item.country_display_name)
        assertEquals("United Kingdom of Great Britain & Northern Ireland", item.country_name)
        assertEquals("Great Britain", item.country_short_name)
    }

    @Test
    fun `displayCountry and countryDisplayName fallback to countryName when short name is null or blank`() {
        val itemNullShort =
            ReferenceItemModel(
                id = "ref2",
                title = "Item 2",
                countryName = "United States",
                countryShortName = null,
            )
        assertEquals("United States", itemNullShort.displayCountry)
        assertEquals("United States", itemNullShort.countryDisplayName)
        assertEquals("United States", itemNullShort.country_display_name)
        assertEquals("United States", itemNullShort.country_name)
        assertEquals(null, itemNullShort.country_short_name)

        val itemEmptyShort =
            ReferenceItemModel(
                id = "ref3",
                title = "Item 3",
                countryName = "Germany",
                countryShortName = "   ",
            )
        assertEquals("Germany", itemEmptyShort.displayCountry)
        assertEquals("Germany", itemEmptyShort.countryDisplayName)
        assertEquals("Germany", itemEmptyShort.country_display_name)
        assertEquals("Germany", itemEmptyShort.country_name)
        assertEquals("   ", itemEmptyShort.country_short_name)
    }
}

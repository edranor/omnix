package org.edranor.timbrix.feature.catalog.domain

import org.edranor.timbrix.database.GetReferenceItemsPaged
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ReferenceItemModelTest {
    @Test
    fun `toDomainModel parses all_catalogs_string correctly`() {
        // Arrange
        val delimitedString = "sg::Stanley Gibbons::123|||sc::Scott::456"
        val mockData =
            GetReferenceItemsPaged(
                id = "1",
                category_id = "cat1",
                country_id = "country1",
                title = "Test Stamp",
                face_value = "1.0",
                face_value_num = 1.0,
                denomination_id = "denom1",
                country_name = "Test Country",
                country_short_name = "TC",
                catalog_code = "123",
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
                source_id = "src1",
                source_ref = "ref1",
                major_variant_root_source_id = null,
                major_variant_root_source_ref = null,
                minor_variant_root_source_id = null,
                minor_variant_root_source_ref = null,
                overprint_root_source_id = null,
                overprint_root_source_ref = null,
                details = "{}",
                created_at = "2020-01-01",
                updated_at = "2020-01-01",
                all_images_string = "[]",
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
    fun `toDomainModel handles empty or null all_catalogs_string safely`() {
        // Arrange
        val mockDataNull =
            GetReferenceItemsPaged(
                id = "1",
                category_id = "cat1",
                country_id = "country1",
                title = "Test Stamp",
                face_value = null,
                face_value_num = null,
                denomination_id = null,
                country_name = null,
                country_short_name = null,
                catalog_code = null,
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
                source_id = null,
                source_ref = null,
                major_variant_root_source_id = null,
                major_variant_root_source_ref = null,
                minor_variant_root_source_id = null,
                minor_variant_root_source_ref = null,
                overprint_root_source_id = null,
                overprint_root_source_ref = null,
                details = null,
                all_images_string = "",
                created_at = "2020-01-01",
                updated_at = "2020-01-01",
            )

        val mockDataEmpty = mockDataNull.copy(all_catalogs_string = "")

        // Act
        val domainModelNull = mockDataNull.toDomainModel()
        val domainModelEmpty = mockDataEmpty.toDomainModel()

        // Assert
        assertTrue(domainModelNull.allCatalogs.isEmpty())
        assertTrue(domainModelEmpty.allCatalogs.isEmpty())
    }
}

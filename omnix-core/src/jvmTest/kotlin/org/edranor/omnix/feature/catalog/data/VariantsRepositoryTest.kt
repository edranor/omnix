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

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.catalog.domain.repository.VariantsRepository
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class VariantsRepositoryTest {
    private lateinit var database: OmnixDatabase
    private lateinit var variantsRepository: VariantsRepository

    @Before
    fun setup() {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        OmnixDatabase.Schema.create(driver)
        database = OmnixDatabase(driver)
        variantsRepository = VariantsRepository(database, UnconfinedTestDispatcher())

        database.collectiblesQueries.insertCategory("cat1", "stamps", "Stamps", "[]", "[]", null)
        database.collectiblesQueries.insertDataSource("src_colnect", "Colnect", "colnect")

        // Insert root item
        database.collectiblesQueries.insertReferenceItem(
            id = "root_item",
            category_id = "cat1",
            country_id = null,
            title = "Penny Black Root",
            issue_year = 1840,
            issue_date = "1840-05-06",
            issue_date_num = 18400506L,
            face_value = "1d",
            face_value_num = 1.0,
            denomination_id = null,
            data_source_id = "src_colnect",
            data_source_item_id = "root_ref",
            details = "{}",
        )

        // Insert variant item
        database.collectiblesQueries.insertReferenceItem(
            id = "variant_item",
            category_id = "cat1",
            country_id = null,
            title = "Penny Black Plate 1b",
            issue_year = 1840,
            issue_date = "1840-05-06",
            issue_date_num = 18400506L,
            face_value = "1d",
            face_value_num = 1.0,
            denomination_id = null,
            data_source_id = "src_colnect",
            data_source_item_id = "var_ref",
            details = "{}",
        )
    }

    @Test
    fun testInsertAndRetrieveVariants() =
        runTest {
            variantsRepository.insertVariant(
                referenceItemId = "variant_item",
                variantType = "MAJOR",
                rootDataSourceId = "src_colnect",
                rootDataSourceItemId = "root_ref",
            )
            variantsRepository.insertVariant(
                referenceItemId = "variant_item",
                variantType = "MINOR",
                rootDataSourceId = "src_colnect",
                rootDataSourceItemId = "root_ref",
            )
            variantsRepository.insertVariant(
                referenceItemId = "variant_item",
                variantType = "OVERPRINT",
                rootDataSourceId = "src_colnect",
                rootDataSourceItemId = "root_ref",
            )

            val major = variantsRepository.getMajorVariants("src_colnect", "root_ref").first()
            val minor = variantsRepository.getMinorVariants("src_colnect", "root_ref").first()
            val overprint = variantsRepository.getOverprintVariants("src_colnect", "root_ref").first()

            assertEquals(2, major.size)
            assertTrue(major.any { it.id == "variant_item" })
            assertTrue(major.any { it.id == "root_item" })

            assertEquals(2, minor.size)
            assertTrue(minor.any { it.id == "variant_item" })
            assertTrue(minor.any { it.id == "root_item" })

            assertEquals(2, overprint.size)
            assertTrue(overprint.any { it.id == "variant_item" })
            assertTrue(overprint.any { it.id == "root_item" })
        }

    @Test
    fun testDeleteVariants() =
        runTest {
            variantsRepository.insertVariant("variant_item", "MAJOR", "src_colnect", "root_ref")
            variantsRepository.insertVariant("variant_item", "MINOR", "src_colnect", "root_ref")

            variantsRepository.deleteVariantByType("variant_item", "MAJOR")
            val major = variantsRepository.getMajorVariants("src_colnect", "root_ref").first()
            val minor = variantsRepository.getMinorVariants("src_colnect", "root_ref").first()

            assertEquals(1, major.size)
            assertEquals("root_item", major[0].id)
            assertEquals(2, minor.size)
            assertTrue(minor.any { it.id == "variant_item" })

            variantsRepository.deleteVariantsForItem("variant_item")
            val minorAfterDelete = variantsRepository.getMinorVariants("src_colnect", "root_ref").first()
            assertEquals(1, minorAfterDelete.size)
            assertEquals("root_item", minorAfterDelete[0].id)
        }

    @Test
    fun testNormalizeMinorVariantRoots() =
        runTest {
            // Update variant_item details to include ColnectGroupId pointing to root_ref
            database.collectiblesQueries.insertReferenceItem(
                id = "variant_item_2",
                category_id = "cat1",
                country_id = null,
                title = "Penny Black Plate 1c",
                issue_year = 1840,
                issue_date = "1840-05-06",
                issue_date_num = 18400506L,
                face_value = "1d",
                face_value_num = 1.0,
                denomination_id = null,
                data_source_id = "src_colnect",
                data_source_item_id = "var_ref_2",
                details = """{"ColnectGroupId":"root_ref"}""",
            )

            variantsRepository.normalizeMinorVariantRoots()

            val minor = variantsRepository.getMinorVariants("src_colnect", "root_ref").first()
            assertTrue(minor.any { it.id == "variant_item_2" })
            assertTrue(minor.any { it.id == "root_item" })
        }
}

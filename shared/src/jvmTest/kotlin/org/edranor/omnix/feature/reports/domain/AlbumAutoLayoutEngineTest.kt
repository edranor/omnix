@file:Suppress("ktlint:standard:max-line-length")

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

package org.edranor.omnix.feature.reports.domain

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.database.Page_element
import org.edranor.omnix.database.Printable_album
import org.edranor.omnix.feature.catalog.data.ReferenceItemsRepository
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.junit.Before
import org.edranor.omnix.feature.catalog.domain.CategoryId
import org.edranor.omnix.feature.catalog.domain.CountryId
import org.edranor.omnix.feature.catalog.domain.SourceId
import org.edranor.omnix.feature.catalog.domain.DenominationId
import org.junit.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class AlbumAutoLayoutEngineTest {
    private lateinit var database: OmnixDatabase
    private lateinit var repository: ReferenceItemsRepository
    private lateinit var engine: AlbumAutoLayoutEngine

    @Before
    fun setup() {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        OmnixDatabase.Schema.create(driver)
        database = OmnixDatabase(driver)

        val testDispatcher = UnconfinedTestDispatcher()
        repository = ReferenceItemsRepository(database, driver, testDispatcher)
        engine = AlbumAutoLayoutEngine(repository)
    }

    private suspend fun setupData() {
        database.collectiblesQueries.insertCategory("cat1", "stamps", "Stamps", "[]", "[]", null)
        database.collectiblesQueries.insertCountry("co1", "United Kingdom", "GB", "UK")

        // 30x40 stamp
        repository.insertReferenceItem(
            ReferenceItemModel(
                id = "item1",
                categoryId = CategoryId("cat1"),
                categoryCode = null, categoryName = null, countryId = CountryId("co1"),
                countryName = "United Kingdom",
                countryShortName = "UK",
                title = "Stamp 1",
                issueYear = 2000,
                issueDate = "2000-01-01",
                issueDateNum = 20000101L,
                faceValue = "1.00",
                faceValueNum = 1.0,
                denominationId = DenominationId("d1"),
                denominationName = "Pound",
                denominationSymbol = "£",
                denominationDisplayName = null,
                denominationIsSymbolPrefix = false,
                sourceId = SourceId("src_colnect"),
                sourceRef = "c1",
                majorVariantRootSourceId = null,
                majorVariantRootSourceRef = null,
                minorVariantRootSourceId = null,
                minorVariantRootSourceRef = null,
                overprintRootSourceId = null,
                overprintRootSourceRef = null,
                catalogCode = null,
                defaultCatalogName = null,
                details = mapOf("Size" to "30 x 40 mm"),
            ),
        )

        // 60x40 stamp
        repository.insertReferenceItem(
            ReferenceItemModel(
                id = "item2",
                categoryId = CategoryId("cat1"),
                categoryCode = null, categoryName = null, countryId = CountryId("co1"),
                countryName = "United Kingdom",
                countryShortName = "UK",
                title = "Stamp 2",
                issueYear = 2000,
                issueDate = "2000-01-01",
                issueDateNum = 20000101L,
                faceValue = "1.00",
                faceValueNum = 1.0,
                denominationId = DenominationId("d1"),
                denominationName = "Pound",
                denominationSymbol = "£",
                denominationDisplayName = null,
                denominationIsSymbolPrefix = false,
                sourceId = SourceId("src_colnect"),
                sourceRef = "c2",
                majorVariantRootSourceId = null,
                majorVariantRootSourceRef = null,
                minorVariantRootSourceId = null,
                minorVariantRootSourceRef = null,
                overprintRootSourceId = null,
                overprintRootSourceRef = null,
                catalogCode = null,
                defaultCatalogName = null,
                details = mapOf("Size" to "60.0 x 40.0 mm"),
            ),
        )
    }

    @Test
    fun testAutoLayoutAddsLineBreaks() =
        runTest {
            setupData()

            // Page width 210, margins 20. Usable width = 170.
            // HSpacing = 5, Mount = 2.
            // item1 width = 30 + (2*2) = 34.
            // item2 width = 60 + (2*2) = 64.

            val album =
                Printable_album(
                    id = "album1",
                    name = "Test Album",
                    template_filename = null,
                    page_width = 210.0,
                    page_height = 297.0,
                    top_margin = 20.0,
                    bottom_margin = 20.0,
                    left_margin = 20.0,
                    right_margin = 20.0,
                    horizontal_spacing = 5.0,
                    vertical_spacing = 5.0,
                    mount_border_size = 2.0,
                    default_header = null,
                    default_sub_header = null,
                    default_footer = null,
                    dataset_id = null,
                    created_at = "2026-01-01T00:00:00Z",
                )

            val elements =
                listOf(
                    // Row 1: item1 (34) + 5 + item1 (34) + 5 + item2 (64) = 137. Fits in 170.
                    Page_element("e1", "p1", 1L, "ITEM", null, "item1", null, null, null, null, null),
                    Page_element("e2", "p1", 2L, "ITEM", null, "item1", null, null, null, null, null),
                    Page_element("e3", "p1", 3L, "ITEM", null, "item2", null, null, null, null, null),
                    // Adding another item2 (64). 137 + 5 + 64 = 206. Greater than 170. Should wrap!
                    Page_element("e4", "p1", 4L, "ITEM", null, "item2", null, null, null, null, null),
                )

            val layouted = engine.applyAutoLayout(album, elements)

            // Output should be: e1, e2, e3, LINE_BREAK, e4
            assertEquals(5, layouted.size)
            assertEquals("ITEM", layouted[0].element_type)
            assertEquals("ITEM", layouted[1].element_type)
            assertEquals("ITEM", layouted[2].element_type)
            assertEquals("LINE_BREAK", layouted[3].element_type)
            assertEquals("ITEM", layouted[4].element_type)

            // Sequences should be fixed
            assertEquals(1L, layouted[0].sequence)
            assertEquals(5L, layouted[4].sequence)
        }

    @Test
    fun testTextElementForcesLineBreak() =
        runTest {
            setupData()

            val album =
                Printable_album(
                    id = "album1",
                    name = "Test Album",
                    template_filename = null,
                    page_width = 210.0,
                    page_height = 297.0,
                    top_margin = 20.0,
                    bottom_margin = 20.0,
                    left_margin = 20.0,
                    right_margin = 20.0,
                    horizontal_spacing = 5.0,
                    vertical_spacing = 5.0,
                    mount_border_size = 2.0,
                    default_header = null,
                    default_sub_header = null,
                    default_footer = null,
                    dataset_id = null,
                    created_at = "2026-01-01T00:00:00Z",
                )

            val elements =
                listOf(
                    Page_element("e1", "p1", 1L, "ITEM", null, "item1", null, null, null, null, null),
                    Page_element("e2", "p1", 2L, "TEXT", null, null, null, "Hello", null, null, null),
                    Page_element("e3", "p1", 3L, "ITEM", null, "item1", null, null, null, null, null),
                )

            val layouted = engine.applyAutoLayout(album, elements)

            // TEXT element should force wrap next element, so it doesn't try to place e3 on same line as e2.
            // e1 (34) + 5 + e2 (170) > 170. So wrap before e2.
            // e2 takes full width, so wrap before e3.

            assertEquals(5, layouted.size)
            assertEquals("ITEM", layouted[0].element_type) // e1
            assertEquals("LINE_BREAK", layouted[1].element_type) // Wrap for TEXT
            assertEquals("TEXT", layouted[2].element_type) // e2
            assertEquals("LINE_BREAK", layouted[3].element_type) // Wrap after TEXT
            assertEquals("ITEM", layouted[4].element_type) // e3
        }
}

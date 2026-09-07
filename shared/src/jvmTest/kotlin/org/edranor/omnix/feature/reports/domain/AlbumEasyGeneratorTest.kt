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
import org.edranor.omnix.database.Printable_page
import org.edranor.omnix.feature.catalog.data.ReferenceItemsRepository
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.junit.Before
import org.edranor.omnix.feature.catalog.domain.CategoryId
import org.edranor.omnix.feature.catalog.domain.CountryId
import org.edranor.omnix.feature.catalog.domain.SourceId
import org.edranor.omnix.feature.catalog.domain.DenominationId
import org.junit.Test
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class AlbumEasyGeneratorTest {
    private lateinit var database: OmnixDatabase
    private lateinit var repository: ReferenceItemsRepository
    private lateinit var generator: AlbumEasyGenerator

    @Before
    fun setup() {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        OmnixDatabase.Schema.create(driver)
        database = OmnixDatabase(driver)

        val testDispatcher = UnconfinedTestDispatcher()
        repository = ReferenceItemsRepository(database, driver, testDispatcher)
        val templateEngine = org.edranor.omnix.core.utils.PebbleTemplateEngine()
        generator = AlbumEasyGenerator(repository, templateEngine)
    }

    private suspend fun setupData() {
        database.collectiblesQueries.insertCategory("cat1", "stamps", "Stamps", "[]", "[]", null)
        database.collectiblesQueries.insertCountry("co1", "United Kingdom", "GB", "UK")

        repository.insertReferenceItem(
            ReferenceItemModel(
                id = "item1",
                categoryId = CategoryId("cat1"),
                categoryCode = null, categoryName = null, countryId = CountryId("co1"),
                countryName = "United Kingdom",
                countryShortName = "UK",
                title = "Penny Black",
                issueYear = 1840,
                issueDate = "1840-05-01",
                issueDateNum = 18400501L,
                faceValue = "1.00",
                faceValueNum = 1.0,
                denominationId = DenominationId("d1"),
                denominationName = "Penny",
                denominationSymbol = "p",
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
                details = mapOf("Size" to "20 x 24 mm"),
            ),
        )
    }

    @Test
    fun testGenerateContent() =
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
                    default_header = "My Stamp Album",
                    default_sub_header = null,
                    default_footer = "Page 1",
                    dataset_id = null,
                    created_at = "2026-01-01T00:00:00Z",
                )

            val page =
                Printable_page(
                    id = "p1",
                    album_id = "album1",
                    sequence = 1L,
                    title = "Page 1",
                    header_ = "Great Britain",
                    sub_header = "1840",
                    footer = null,
                    dataset_id = null,
                    template_filename = null,
                    created_at = "2023-01-01",
                )

            val elements =
                listOf(
                    Page_element("e1", "p1", 1L, "TEXT", null, null, null, "Introduction", "LEFT", null, null),
                    Page_element("e2", "p1", 2L, "LINE_BREAK", null, null, null, null, null, null, null),
                    Page_element("e3", "p1", 3L, "ITEM", null, "item1", null, null, null, null, null),
                    Page_element("e4", "p1", 4L, "SPACER", null, null, 15.0, null, null, null, null),
                )

            val templateContent =
                """
                ALBUM_PAGES_SIZE (215.9 279.4)
                {% for page in pages %}
                PAGE_START
                PAGE_TEXT_CENTRE (HN 14 "{{ page.header }}")
                PAGE_TEXT_CENTRE (HN 12 "{{ page.sub_header }}")
                ROW_START_FS (HN 5.0 5.0 5.0)
                {% for element in page.elements %}
                {% if element.type == "TEXT" %}
                PAGE_TEXT_LEFT (HN 10 "{{ element.text_content }}")
                {% elseif element.type == "ITEM" %}
                STAMP_ADD_BLANK ({{ element.width + album.mount_border * 2 }} {{ element.height + album.mount_border * 2 }} "{{ element.title }}")
                {% elseif element.type == "SPACER" %}
                STAMP_ADD_BLANK ({{ element.width }} 0.1 "")
                {% endif %}
                {% endfor %}
                PAGE_TEXT_CENTRE (HN 10 "{{ page.footer }}")
                {% endfor %}
                """.trimIndent()

            val pagesWithElements = listOf(Pair(page, elements))

            val output = generator.generateContent(album, pagesWithElements, templateContent)
            println("GENERATED OUTPUT:\n" + output)

            assertTrue(output.contains("ALBUM_PAGES_SIZE (215.9 279.4)"))
            assertTrue(output.contains("PAGE_START"))
            assertTrue(output.contains("PAGE_TEXT_CENTRE (HN 14 \"Great Britain\")"))
            assertTrue(output.contains("PAGE_TEXT_CENTRE (HN 12 \"1840\")"))
            assertTrue(output.contains("ROW_START_FS (HN 5.0 5.0 5.0)"))
            assertTrue(output.contains("PAGE_TEXT_LEFT (HN 10 \"Introduction\")"))

            // Item check - w=20, h=24. Mount = 2. w = 24, h = 28.
            assertTrue(output.contains("STAMP_ADD_BLANK (24.0 28.0 \"Penny Black\")"))

            // Spacer check
            assertTrue(output.contains("STAMP_ADD_BLANK (40.0 0.1 \"\")"))

            // Footer fallback to default footer
            assertTrue(output.contains("PAGE_TEXT_CENTRE (HN 10 \"Page 1\")"))
        }
}

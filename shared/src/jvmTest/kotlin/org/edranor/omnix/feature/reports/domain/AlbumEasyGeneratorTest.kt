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
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.catalog.data.ReferenceItemsRepository
import org.edranor.omnix.feature.catalog.domain.CategoryId
import org.edranor.omnix.feature.catalog.domain.CountryId
import org.edranor.omnix.feature.catalog.domain.DataSourceId
import org.edranor.omnix.feature.catalog.domain.DenominationId
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.junit.Before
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
                dataSourceId = DataSourceId("src_colnect"),
                dataSourceItemId = "c1",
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
                org.edranor.omnix.feature.reports.domain.PageSetModel(
                    id = "album1",
                    name = "Test Album",
                    templateFilename = null,
                    pageWidth = 215.9,
                    pageHeight = 279.4,
                    topMargin = 20.0,
                    bottomMargin = 20.0,
                    leftMargin = 20.0,
                    rightMargin = 20.0,
                    horizontalSpacing = 5.0,
                    verticalSpacing = 5.0,
                    mountBorderSize = 2.0,
                    defaultHeader = null,
                    defaultSubHeader = null,
                    defaultFooter = "Page 1",
                    datasetId = null,
                )

            val page =
                org.edranor.omnix.feature.reports.domain.PageModel(
                    id = "p1",
                    pageSetId = "album1",
                    sequence = 1L,
                    title = "Page 1",
                    header = "Great Britain",
                    subHeader = "1840",
                    footer = null,
                    datasetId = null,
                    templateFilename = null,
                    rowSpacing = 8.0,
                    fontFamily = "TR",
                    fontSize = 11.0,
                )

            val elements =
                listOf(
                    org.edranor.omnix.feature.reports.domain.PageElementModel(
                        "e1",
                        "p1",
                        1L,
                        "TEXT",
                        null,
                        null,
                        "Introduction with \"quotes\"\nand newlines",
                        "LEFT",
                        fontFamily = "AR",
                        fontSize = 12.0,
                    ),
                    org.edranor.omnix.feature.reports.domain.PageElementModel(
                        "e2",
                        "p1",
                        2L,
                        "LINE_BREAK",
                        null,
                        null,
                        null,
                        null,
                        fontFamily = "CD",
                        fontSize = 7.0,
                    ),
                    org.edranor.omnix.feature.reports.domain.PageElementModel("e3", "p1", 3L, "ITEM", "item1", null, null, null, null, null),
                    org.edranor.omnix.feature.reports.domain.PageElementModel("e4", "p1", 4L, "SPACER", null, 15.0, null, null, null, null),
                )

            val templateContent =
                """
                ALBUM_TITLE ("{{ page_set.title }}")
                ALBUM_PAGES_SIZE (215.9 279.4)
                {% for page in pages %}
                PAGE_START
                ALBUM_PAGES_SPACING ({{ page_set.h_spacing }} {{ page.row_spacing }})
                PAGE_TEXT_CENTRE ({{ page.font_family }} {{ page.font_size }} "{{ page.header }}")
                PAGE_TEXT_CENTRE ({{ page.font_family }} 12 "{{ page.sub_header }}")
                {% for element in page.elements %}
                {% if element.type == "LINE_BREAK" %}
                ROW_START_FS ({{ element.font_family }} {{ element.font_size }} 5.0)
                {% elseif element.type == "TEXT" %}
                PAGE_TEXT ({{ element.font_family }} {{ element.font_size }} "{{ element.text_content }}")
                {% elseif element.type == "ITEM" %}
                STAMP_ADD_BLANK ({{ element.width + page_set.mount_border * 2 }} {{ element.height + page_set.mount_border * 2 }} "{{ element.title }}" "{{ element.catalog_code }}")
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

            assertTrue(output.contains("ALBUM_TITLE (\"Test Album\")"))
            assertTrue(output.contains("ALBUM_PAGES_SIZE (215.9 279.4)"))
            assertTrue(output.contains("PAGE_START"))
            assertTrue(output.contains("ALBUM_PAGES_SPACING (5.0 8.0)"))
            assertTrue(output.contains("PAGE_TEXT_CENTRE (TR 11.0 \"Great Britain\")"))
            assertTrue(output.contains("PAGE_TEXT_CENTRE (TR 12 \"1840\")"))
            assertTrue(output.contains("PAGE_TEXT (AR 12.0 \"Introduction with \\\"quotes\\\"\\nand newlines\")"))
            assertTrue(output.contains("ROW_START_FS (CD 7.0 5.0)"))

            // Item check - w=20, h=24. Mount = 2. w = 24, h = 28.
            assertTrue(output.contains("STAMP_ADD_BLANK (24.0 28.0 \"Penny Black\" \"\")"))

            // Spacer check
            assertTrue(output.contains("STAMP_ADD_BLANK (40.0 0.1 \"\")"))

            // Footer fallback to default footer
            assertTrue(output.contains("PAGE_TEXT_CENTRE (HN 10 \"Page 1\")"))
        }
}

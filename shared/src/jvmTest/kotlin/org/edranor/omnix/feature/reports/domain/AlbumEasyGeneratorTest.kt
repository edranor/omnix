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
                        id = "e1",
                        pageId = "p1",
                        sequence = 1L,
                        elementType = "TEXT",
                        referenceItemId = null,
                        width = null,
                        textContent = "Introduction with \"quotes\"\nand newlines",
                        textAlignment = "LEFT",
                        fontFamily = "AR",
                        fontSize = 12.0,
                    ),
                    org.edranor.omnix.feature.reports.domain.PageElementModel(
                        id = "e2",
                        pageId = "p1",
                        sequence = 2L,
                        elementType = "LINE_BREAK",
                        referenceItemId = null,
                        width = null,
                        textContent = null,
                        textAlignment = null,
                        fontFamily = "CD",
                        fontSize = 7.0,
                    ),
                    org.edranor.omnix.feature.reports.domain.PageElementModel(
                        id = "e3",
                        pageId = "p1",
                        sequence = 3L,
                        elementType = "ITEM",
                        referenceItemId = "item1",
                        width = null,
                        textContent = null,
                        textAlignment = null,
                    ),
                    org.edranor.omnix.feature.reports.domain.PageElementModel(
                        id = "e4",
                        pageId = "p1",
                        sequence = 4L,
                        elementType = "SPACER",
                        referenceItemId = null,
                        width = 15.0,
                        textContent = null,
                        textAlignment = null,
                    ),
                    org.edranor.omnix.feature.reports.domain.PageElementModel(
                        id = "e5",
                        pageId = "p1",
                        sequence = 5L,
                        elementType = "VSPACER",
                        referenceItemId = null,
                        width = null,
                        height = 20.0,
                        textContent = null,
                        textAlignment = null,
                    ),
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
                {% elseif element.type == "VSPACER" %}
                PAGE_VSPACE ({{ element.height }})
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
            assertTrue(output.contains("PAGE_VSPACE (20.0)"))

            // Item check - w=20, h=24. Mount = 2. w = 24, h = 28.
            assertTrue(output.contains("STAMP_ADD_BLANK (24.0 28.0 \"Penny Black\" \"\")"))

            // Spacer check
            assertTrue(output.contains("STAMP_ADD_BLANK (15.0 0.1 \"\")"))

            // Footer fallback to default footer
            assertTrue(output.contains("PAGE_TEXT_CENTRE (HN 10 \"Page 1\")"))
        }

    @Test
    fun testGenerateContentAutoInjectsVSpacerWhenMissingFromTemplate() =
        runTest {
            setupData()

            val album =
                PageSetModel(
                    id = "ps1",
                    name = "Test Album",
                    title = "Test Album",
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
                    defaultFooter = null,
                    datasetId = null,
                )

            val page =
                PageModel(
                    id = "p1",
                    pageSetId = "ps1",
                    sequence = 1L,
                    title = "Page 1",
                    header = null,
                    subHeader = null,
                    footer = null,
                    datasetId = null,
                    templateFilename = null,
                )

            val elements =
                listOf(
                    PageElementModel(
                        id = "e1",
                        pageId = "p1",
                        sequence = 1L,
                        elementType = "VSPACER",
                        height = 15.0,
                    ),
                    PageElementModel(
                        id = "e2",
                        pageId = "p1",
                        sequence = 2L,
                        elementType = "TEXT",
                        textContent = "Hello World",
                    ),
                )

            // Legacy template without VSPACER branch
            val legacyTemplate =
                """
                {% for page in pages %}
                PAGE_START
                {% for element in page.elements %}
                {% if element.type == "ITEM" %}
                STAMP_ADD (10 10 "" "" "" "")
                {% elseif element.type == "TEXT" %}
                PAGE_TEXT (HN 10 "{{ element.text_content }}")
                {% endif %}
                {% endfor %}
                {% endfor %}
                """.trimIndent()

            val output = generator.generateContent(album, listOf(Pair(page, elements)), legacyTemplate)
            println("LEGACY TEMPLATE OUTPUT:\n" + output)

            assertTrue(output.contains("PAGE_VSPACE (15.0)"))
            assertTrue(output.contains("PAGE_TEXT (HN 10 \"Hello World\")"))
        }

    @Test
    fun testGenerateContentWithDynamicPageDimensionsAndMargins() =
        runTest {
            setupData()

            val album =
                PageSetModel(
                    id = "ps_a4",
                    name = "A4 Album",
                    title = "A4 European Stamps",
                    templateFilename = null,
                    pageWidth = 210.0,
                    pageHeight = 297.0,
                    topMargin = 15.0,
                    bottomMargin = 15.0,
                    leftMargin = 25.0,
                    rightMargin = 25.0,
                    horizontalSpacing = 4.0,
                    verticalSpacing = 6.0,
                    mountBorderSize = 1.0,
                    defaultHeader = "Header",
                    defaultSubHeader = null,
                    defaultFooter = null,
                    datasetId = null,
                )

            val page =
                PageModel(
                    id = "p1",
                    pageSetId = "ps_a4",
                    sequence = 1L,
                    title = "Page 1",
                    header = null,
                    subHeader = null,
                    footer = null,
                    datasetId = null,
                    templateFilename = null,
                )

            val template =
                """
                ALBUM_TITLE ("{{ page_set.title }}")
                ALBUM_PAGES_SIZE ({{ page_set.page_width }} {{ page_set.page_height }})
                ALBUM_PAGES_MARGINS ({{ page_set.top_margin }} {{ page_set.bottom_margin }} {{ page_set.left_margin }} {{ page_set.right_margin }})
                {% for page in pages %}
                PAGE_START
                {% endfor %}
                """.trimIndent()

            val output = generator.generateContent(album, listOf(Pair(page, emptyList())), template)

            assertTrue(output.contains("ALBUM_TITLE (\"A4 European Stamps\")"))
            assertTrue(output.contains("ALBUM_PAGES_SIZE (210.0 297.0)"))
            assertTrue(output.contains("ALBUM_PAGES_MARGINS (15.0 15.0 25.0 25.0)"))
            assertTrue(output.contains("PAGE_START"))
        }

    @Test
    fun testPageLevelDimensionOverrides() =
        runTest {
            setupData()

            val album =
                PageSetModel(
                    id = "ps_letter",
                    name = "Letter Album",
                    title = "US Stamps",
                    templateFilename = null,
                    pageWidth = 215.9,
                    pageHeight = 279.4,
                    topMargin = 20.0,
                    bottomMargin = 20.0,
                    leftMargin = 20.0,
                    rightMargin = 20.0,
                    horizontalSpacing = 5.0,
                    verticalSpacing = 5.0,
                    mountBorderSize = 1.0,
                    defaultHeader = null,
                    defaultSubHeader = null,
                    defaultFooter = null,
                    datasetId = null,
                )

            val pageDefault =
                PageModel(
                    id = "p1",
                    pageSetId = "ps_letter",
                    sequence = 1L,
                    title = "Page 1",
                    header = null,
                    subHeader = null,
                    footer = null,
                    datasetId = null,
                    templateFilename = null,
                    pageWidth = null,
                    pageHeight = null,
                )

            val pageOverride =
                PageModel(
                    id = "p2",
                    pageSetId = "ps_letter",
                    sequence = 2L,
                    title = "Page 2 A4 Override",
                    header = null,
                    subHeader = null,
                    footer = null,
                    datasetId = null,
                    templateFilename = null,
                    pageWidth = 210.0,
                    pageHeight = 297.0,
                )

            val template =
                """
                ALBUM_PAGES_SIZE ({{ page_set.page_width }} {{ page_set.page_height }})
                {% for page in pages %}
                PAGE_START
                {% if page.page_width != page_set.page_width or page.page_height != page_set.page_height %}
                ALBUM_PAGES_SIZE ({{ page.page_width }} {{ page.page_height }})
                {% endif %}
                {% endfor %}
                """.trimIndent()

            val output =
                generator.generateContent(
                    album,
                    listOf(Pair(pageDefault, emptyList()), Pair(pageOverride, emptyList())),
                    template,
                )

            assertTrue(output.contains("ALBUM_PAGES_SIZE (215.9 279.4)"))
            assertTrue(output.contains("ALBUM_PAGES_SIZE (210.0 297.0)"))
        }

    @Test
    fun testGenerateContent_faceValueIncludesCurrencySymbol() =
        runTest {
            database.collectiblesQueries.insertCategory("cat_stamps", "stamps", "Stamps", "[]", "[]", null)
            database.collectiblesQueries.insertCountry("co_gb", "Great Britain", "GB", "GB")

            database.collectiblesQueries.insertCountryDenomination("den_d", "co_gb", "Penny", "d", "Penny", 0L, 1.0)
            database.collectiblesQueries.insertCountryDenomination("den_s", "co_gb", "Shilling", "s", "Shilling", 0L, 12.0)
            database.collectiblesQueries.insertCountryDenomination("den_dollar", "co_gb", "Dollar", "$", "Dollar", 1L, 1.0)

            repository.insertReferenceItem(
                ReferenceItemModel(
                    id = "item_2_6d",
                    categoryId = CategoryId("cat_stamps"),
                    countryId = CountryId("co_gb"),
                    title = "King George VI 2/6d",
                    faceValue = "2/6",
                    faceValueNum = 2.5,
                    denominationId = DenominationId("den_d"),
                ),
            )
            repository.insertReferenceItem(
                ReferenceItemModel(
                    id = "item_10s",
                    categoryId = CategoryId("cat_stamps"),
                    countryId = CountryId("co_gb"),
                    title = "King George VI 10s",
                    faceValue = "10",
                    faceValueNum = 10.0,
                    denominationId = DenominationId("den_s"),
                ),
            )
            repository.insertReferenceItem(
                ReferenceItemModel(
                    id = "item_dollar",
                    categoryId = CategoryId("cat_stamps"),
                    countryId = CountryId("co_gb"),
                    title = "One Dollar",
                    faceValue = "1",
                    faceValueNum = 1.0,
                    denominationId = DenominationId("den_dollar"),
                ),
            )

            val album =
                PageSetModel(
                    id = "album_face_val",
                    name = "Album",
                    title = "Album",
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
                    defaultFooter = null,
                    datasetId = null,
                )

            val page =
                PageModel(
                    id = "page_face_val",
                    pageSetId = "album_face_val",
                    sequence = 1L,
                    title = "Stamps",
                    header = null,
                    subHeader = null,
                    footer = null,
                    datasetId = null,
                    templateFilename = null,
                )

            val elements =
                listOf(
                    PageElementModel(
                        id = "el_1",
                        pageId = "page_face_val",
                        sequence = 1L,
                        elementType = "ITEM",
                        referenceItemId = "item_2_6d",
                        width = 25.0,
                        height = 30.0,
                    ),
                    PageElementModel(
                        id = "el_2",
                        pageId = "page_face_val",
                        sequence = 2L,
                        elementType = "ITEM",
                        referenceItemId = "item_10s",
                        width = 25.0,
                        height = 30.0,
                    ),
                    PageElementModel(
                        id = "el_3",
                        pageId = "page_face_val",
                        sequence = 3L,
                        elementType = "ITEM",
                        referenceItemId = "item_dollar",
                        width = 25.0,
                        height = 30.0,
                    ),
                )

            val template =
                """
                {% for page in pages %}
                {% for element in page.elements %}
                STAMP_ADD ({{ element.width }} {{ element.height }} "" "" "{{ element.face_value }}" "raw:{{ element.raw_face_value }}")
                {% endfor %}
                {% endfor %}
                """.trimIndent()

            val output = generator.generateContent(album, listOf(Pair(page, elements)), template)
            assertTrue(output.contains("""STAMP_ADD (25.0 30.0 "" "" "2/6d" "raw:2/6")"""))
            assertTrue(output.contains("""STAMP_ADD (25.0 30.0 "" "" "10s" "raw:10")"""))
            assertTrue(output.contains("""STAMP_ADD (25.0 30.0 "" "" "$1" "raw:1")"""))
        }

    @Test
    fun testPageTemplateFilenameOverrideInContext() =
        runTest {
            val album =
                PageSetModel(
                    id = "album_tpl",
                    name = "Album With Template",
                    templateFilename = "pageset_default.jinja",
                    pageWidth = 215.9,
                    pageHeight = 279.4,
                    topMargin = 10.0,
                    bottomMargin = 10.0,
                    leftMargin = 10.0,
                    rightMargin = 10.0,
                    horizontalSpacing = 5.0,
                    verticalSpacing = 5.0,
                    mountBorderSize = 0.0,
                    defaultHeader = null,
                    defaultSubHeader = null,
                    defaultFooter = null,
                    datasetId = null,
                )
            val page1WithOverride =
                PageModel(
                    id = "p1",
                    pageSetId = "album_tpl",
                    sequence = 1L,
                    title = "Page 1",
                    header = null,
                    subHeader = null,
                    footer = null,
                    datasetId = null,
                    templateFilename = "custom_page_override.jinja",
                )
            val page2Inheriting =
                PageModel(
                    id = "p2",
                    pageSetId = "album_tpl",
                    sequence = 2L,
                    title = "Page 2",
                    header = null,
                    subHeader = null,
                    footer = null,
                    datasetId = null,
                    templateFilename = null,
                )

            val template =
                """
                {% for page in pages %}
                PAGE {{ page.sequence }}: {{ page.template_filename }}
                {% endfor %}
                """.trimIndent()

            val output =
                generator.generateContent(
                    album,
                    listOf(
                        Pair(page1WithOverride, emptyList()),
                        Pair(page2Inheriting, emptyList()),
                    ),
                    template,
                )
            assertTrue(output.contains("PAGE 1: custom_page_override.jinja"))
            assertTrue(output.contains("PAGE 2: pageset_default.jinja"))
        }
}

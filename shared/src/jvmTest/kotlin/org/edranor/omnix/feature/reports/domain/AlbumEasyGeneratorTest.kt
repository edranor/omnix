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
import org.edranor.omnix.core.utils.BuiltInTemplates
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.catalog.data.ReferenceItemsRepository
import org.edranor.omnix.feature.catalog.domain.CategoryId
import org.edranor.omnix.feature.catalog.domain.CountryId
import org.edranor.omnix.feature.catalog.domain.DataSourceId
import org.edranor.omnix.feature.catalog.domain.DenominationId
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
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
                )

            val page =
                org.edranor.omnix.feature.reports.domain.PageModel(
                    id = "p1",
                    pageSetId = "album1",
                    sequence = 1L,
                    name = "Page 1",
                    datasetId = null,
                    templateFilename = null,
                    rowSpacing = 8.0,
                    colSpacing = 7.0,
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
                        width = 20.0,
                        height = 24.0,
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
                        height = null,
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
                ALBUM_PAGES_SPACING ({{ page.col_spacing }} {{ page.row_spacing }})
                PAGE_TEXT_CENTRE ({{ page.font_family }} {{ page.font_size }} "{{ page.name }}")
                PAGE_TEXT_CENTRE ({{ page.font_family }} 12 "{{ page.title }}")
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
                {% endfor %}
                """.trimIndent()

            val pagesWithElements = listOf(Pair(page, elements))

            val output = generator.generateContent(album, pagesWithElements, templateContent)
            println("GENERATED OUTPUT:\n" + output)

            assertTrue(output.contains("ALBUM_TITLE (\"Test Album\")"))
            assertTrue(output.contains("ALBUM_PAGES_SIZE (215.9 279.4)"))
            assertTrue(output.contains("PAGE_START"))
            assertTrue(output.contains("ALBUM_PAGES_SPACING (7.0 8.0)"))
            assertTrue(output.contains("PAGE_TEXT_CENTRE (TR 11.0 \"Page 1\")"))
            assertTrue(output.contains("PAGE_TEXT_CENTRE (TR 12 \"Page 1\")"))
            assertTrue(output.contains("PAGE_TEXT (AR 12.0 \"Introduction with \\\"quotes\\\"\\nand newlines\")"))
            assertTrue(output.contains("ROW_START_FS (CD 7.0 5.0)"))
            assertTrue(output.contains("PAGE_VSPACE (20.0)"))

            // Item check - w=20, h=24. Mount = 2. w = 24, h = 28.
            assertTrue(output.contains("STAMP_ADD_BLANK (24.0 28.0 \"Penny Black\" \"\")"))

            // Spacer check
            assertTrue(output.contains("STAMP_ADD_BLANK (15.0 0.1 \"\")"))
        }

    @Test
    fun testGenerateContentAutoInjectsVSpacerWhenMissingFromTemplate() =
        runTest {
            setupData()

            val album =
                PageSetModel(
                    id = "ps1",
                    name = "Test Album",
                    header = "Test Album",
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
                )

            val page =
                PageModel(
                    id = "p1",
                    pageSetId = "ps1",
                    sequence = 1L,
                    name = "Page 1",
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
                    header = "A4 European Stamps",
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
                )

            val page =
                PageModel(
                    id = "p1",
                    pageSetId = "ps_a4",
                    sequence = 1L,
                    name = "Page 1",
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

            assertTrue(output.contains("ALBUM_TITLE (\"A4 Album\")"))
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
                    header = "US Stamps",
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
                )

            val pageDefault =
                PageModel(
                    id = "p1",
                    pageSetId = "ps_letter",
                    sequence = 1L,
                    name = "Page 1",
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
                    name = "Page 2 A4 Override",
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
                    header = "Album",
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
                )

            val page =
                PageModel(
                    id = "page_face_val",
                    pageSetId = "album_face_val",
                    sequence = 1L,
                    name = "Stamps",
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
                STAMP_ALIAS ({{ element.faceValue }} | {{ element.displayFaceValue }} | {{ element.display_face_value }})
                {% endfor %}
                {% endfor %}
                """.trimIndent()

            val output = generator.generateContent(album, listOf(Pair(page, elements)), template)
            assertTrue(output.contains("""STAMP_ADD (25.0 30.0 "" "" "2/6d" "raw:2/6")"""))
            assertTrue(output.contains("""STAMP_ADD (25.0 30.0 "" "" "10s" "raw:10")"""))
            assertTrue(output.contains("""STAMP_ADD (25.0 30.0 "" "" "$1" "raw:1")"""))
            assertTrue(output.contains("""STAMP_ALIAS (2/6d | 2/6d | 2/6d)"""))
            assertTrue(output.contains("""STAMP_ALIAS (10s | 10s | 10s)"""))
            assertTrue(output.contains("""STAMP_ALIAS ($1 | $1 | $1)"""))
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
                )
            val page1WithOverride =
                PageModel(
                    id = "p1",
                    pageSetId = "album_tpl",
                    sequence = 1L,
                    name = "Page 1",
                    datasetId = null,
                    templateFilename = "custom_page_override.jinja",
                )
            val page2Inheriting =
                PageModel(
                    id = "p2",
                    pageSetId = "album_tpl",
                    sequence = 2L,
                    name = "Page 2",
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

    @Test
    fun testGenerateContent_withCustomFontsPebbleLoop() =
        runTest {
            setupData()
            val album =
                PageSetModel(
                    id = "album_font",
                    name = "Font Album",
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
                )
            val page =
                PageModel(
                    id = "p_font",
                    pageSetId = "album_font",
                    sequence = 1L,
                    name = "Font Page",
                    datasetId = null,
                    templateFilename = null,
                )

            val template =
                """
                {% for font in custom_fonts %}
                ALBUM_DEFINE_FONT ({{ font.alias }} "{{ font.name }}")
                {% endfor %}
                PAGE_START
                """.trimIndent()

            val customFonts =
                listOf(
                    AlbumEasyCustomFont(alias = "TNR", fontName = "Times New Roman"),
                    AlbumEasyCustomFont(alias = "ROB", fontName = "Roboto"),
                )

            val output =
                generator.generateContent(
                    album,
                    listOf(Pair(page, emptyList())),
                    template,
                    customFonts = customFonts,
                )

            assertTrue(output.contains("ALBUM_DEFINE_FONT (TNR \"Times New Roman\")"))
            assertTrue(output.contains("ALBUM_DEFINE_FONT (ROB \"Roboto\")"))
        }

    @Test
    fun testGenerateContent_withCustomFontsFallbackInjection() =
        runTest {
            setupData()
            val album =
                PageSetModel(
                    id = "album_font_fallback",
                    name = "Fallback Album",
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
                )
            val page =
                PageModel(
                    id = "p_font_fallback",
                    pageSetId = "album_font_fallback",
                    sequence = 1L,
                    name = "Fallback Page",
                    datasetId = null,
                    templateFilename = null,
                )

            val legacyTemplate =
                """
                # Album Header
                PAGE_START
                PAGE_TEXT_CENTRE (HN 10.0 "Hello")
                """.trimIndent()

            val customFonts =
                listOf(
                    AlbumEasyCustomFont(alias = "GAR", fontName = "Garamond"),
                )

            val output =
                generator.generateContent(
                    album,
                    listOf(Pair(page, emptyList())),
                    legacyTemplate,
                    customFonts = customFonts,
                )

            assertTrue(output.contains("ALBUM_DEFINE_FONT (GAR \"Garamond\")"))
            val fontIndex = output.indexOf("ALBUM_DEFINE_FONT (GAR \"Garamond\")")
            val pageStartIndex = output.indexOf("PAGE_START")
            assertTrue(fontIndex < pageStartIndex, "ALBUM_DEFINE_FONT must appear before PAGE_START")
        }

    @Test
    fun testPageSetNameAndHeaderInFactoryDefaultTemplate() =
        runTest {
            val pageSetWithHeader =
                PageSetModel(
                    id = "ps_hdr",
                    name = "Great Britain 1840-1952",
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
                    header = "Queen Victoria Line-Engraved",
                    headerFont = "HB",
                    headerFontSize = 26.0,
                )

            val page =
                PageModel(
                    id = "p_hdr_1",
                    pageSetId = "ps_hdr",
                    sequence = 1L,
                    name = "Page 1",
                    datasetId = null,
                    templateFilename = null,
                )

            val output =
                generator.generateContent(
                    pageSetWithHeader,
                    listOf(Pair(page, emptyList())),
                    BuiltInTemplates.FACTORY_DEFAULT_TEMPLATE,
                )

            assertTrue(output.contains("ALBUM_TITLE (\"Great Britain 1840-1952\")"))
            assertTrue(output.contains("ALBUM_PAGES_HEADER (HB 26.0 C \"Queen Victoria Line-Engraved\")"))
            assertTrue(output.contains("ALBUM_PAGES_HEADER_PAD (8)"))
        }

    @Test
    fun testFactoryDefaultTemplate_omitsHeaderWhenHeaderIsEmpty() =
        runTest {
            val pageSetNoHeader =
                PageSetModel(
                    id = "ps_no_hdr",
                    name = "Untitled Page Set",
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
                    header = null,
                )

            val page =
                PageModel(
                    id = "p_no_hdr_1",
                    pageSetId = "ps_no_hdr",
                    sequence = 1L,
                    name = "Page 1",
                    datasetId = null,
                    templateFilename = null,
                )

            val output =
                generator.generateContent(
                    pageSetNoHeader,
                    listOf(Pair(page, emptyList())),
                    BuiltInTemplates.FACTORY_DEFAULT_TEMPLATE,
                )

            assertTrue(output.contains("ALBUM_TITLE (\"Untitled Page Set\")"))
            assertFalse(output.contains("ALBUM_PAGES_HEADER"))
            assertFalse(output.contains("ALBUM_PAGES_HEADER_PAD"))
        }

    @Test
    fun testPageSetHeaderContextInterpolation() =
        runTest {
            val pageSet =
                PageSetModel(
                    id = "ps_ctx",
                    name = "My Album Name",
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
                    header = "My Custom Header",
                    headerFont = "TR",
                    headerFontSize = 22.5,
                )

            val customTemplate =
                """
                TITLE: {{ page_set.name }}
                HEADER: {{ page_set.header }}
                FONT: {{ page_set.header_font }}
                SIZE: {{ page_set.header_fontsize }}
                ALIAS_TITLE: {{ page_set.title }}
                """.trimIndent()

            val page =
                PageModel(
                    id = "p_ctx_1",
                    pageSetId = "ps_ctx",
                    sequence = 1L,
                    name = "P1",
                    datasetId = null,
                    templateFilename = null,
                )

            val output = generator.generateContent(pageSet, listOf(Pair(page, emptyList())), customTemplate)

            assertTrue(output.contains("TITLE: My Album Name"))
            assertTrue(output.contains("HEADER: My Custom Header"))
            assertTrue(output.contains("FONT: TR"))
            assertTrue(output.contains("SIZE: 22.5"))
            assertTrue(output.contains("ALIAS_TITLE: My Album Name"))
        }

    @Test
    fun testPageSetHeaderWithQuotesEscaped() =
        runTest {
            val pageSet =
                PageSetModel(
                    id = "ps_quotes",
                    name = "Special Stamps",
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
                    header = "The \"King George VI\" Era",
                    headerFont = "TB",
                    headerFontSize = 24.0,
                )

            val page =
                PageModel(
                    id = "p_quotes_1",
                    pageSetId = "ps_quotes",
                    sequence = 1L,
                    name = "P1",
                    datasetId = null,
                    templateFilename = null,
                )

            val output =
                generator.generateContent(
                    pageSet,
                    listOf(Pair(page, emptyList())),
                    BuiltInTemplates.FACTORY_DEFAULT_TEMPLATE,
                )

            assertTrue(output.contains("""ALBUM_PAGES_HEADER (TB 24.0 C "The \"King George VI\" Era")"""))
        }

    @Test
    fun testPageSpacingTemplateExposureAndFallback() =
        runTest {
            val pageSet =
                PageSetModel(
                    id = "ps_spacing_test",
                    name = "Spacing Set",
                    templateFilename = null,
                    pageWidth = 215.9,
                    pageHeight = 279.4,
                    topMargin = 20.0,
                    bottomMargin = 20.0,
                    leftMargin = 20.0,
                    rightMargin = 20.0,
                    horizontalSpacing = 6.0,
                    verticalSpacing = 8.0,
                    mountBorderSize = 2.0,
                    defaultHeader = null,
                    defaultSubHeader = null,
                    defaultFooter = null,
                )

            // Page 1 has overrides
            val pageWithOverrides =
                PageModel(
                    id = "p_overrides",
                    pageSetId = "ps_spacing_test",
                    sequence = 1L,
                    name = "Overrides",
                    datasetId = null,
                    templateFilename = null,
                    rowSpacing = 12.0,
                    colSpacing = 14.0,
                )

            // Page 2 uses pageSet defaults
            val pageWithDefaults =
                PageModel(
                    id = "p_defaults",
                    pageSetId = "ps_spacing_test",
                    sequence = 2L,
                    name = "Defaults",
                    datasetId = null,
                    templateFilename = null,
                    rowSpacing = null,
                    colSpacing = null,
                )

            val customTemplate =
                """
                {% for page in pages %}
                PAGE_START ({{ page.name }})
                SPACING ({{ page.col_spacing }} {{ page.row_spacing }})
                SPACING_ALIAS ({{ page.h_spacing }} {{ page.v_spacing }})
                {% endfor %}
                """.trimIndent()

            val output =
                generator.generateContent(
                    pageSet,
                    listOf(
                        Pair(pageWithOverrides, emptyList()),
                        Pair(pageWithDefaults, emptyList()),
                    ),
                    customTemplate,
                )

            assertTrue(output.contains("SPACING (14.0 12.0)"))
            assertTrue(output.contains("SPACING_ALIAS (14.0 12.0)"))
            assertTrue(output.contains("SPACING (6.0 8.0)"))
            assertTrue(output.contains("SPACING_ALIAS (6.0 8.0)"))
        }

    @Test
    fun testFactoryDefaultTemplate_respectsPageColSpacingOverride() =
        runTest {
            val pageSet =
                PageSetModel(
                    id = "ps_factory_col_spacing",
                    name = "Factory Spacing Set",
                    templateFilename = null,
                    pageWidth = 215.9,
                    pageHeight = 279.4,
                    topMargin = 20.0,
                    bottomMargin = 20.0,
                    leftMargin = 20.0,
                    rightMargin = 20.0,
                    horizontalSpacing = 6.0,
                    verticalSpacing = 8.0,
                    mountBorderSize = 2.0,
                    defaultHeader = null,
                    defaultSubHeader = null,
                    defaultFooter = null,
                )

            val pageWithColSpacing =
                PageModel(
                    id = "p_col_14",
                    pageSetId = "ps_factory_col_spacing",
                    sequence = 1L,
                    name = "Page With Col Spacing",
                    colSpacing = 14.0,
                )
            val element1 =
                PageElementModel(
                    id = "elem_1",
                    pageId = "p_col_14",
                    sequence = 1L,
                    elementType = PageElementType.ITEM,
                    width = 25.0,
                    height = 30.0,
                )

            val pageWithDefaultSpacing =
                PageModel(
                    id = "p_default_col",
                    pageSetId = "ps_factory_col_spacing",
                    sequence = 2L,
                    name = "Page With Default Spacing",
                    colSpacing = null,
                )
            val element2 =
                PageElementModel(
                    id = "elem_2",
                    pageId = "p_default_col",
                    sequence = 1L,
                    elementType = PageElementType.ITEM,
                    width = 25.0,
                    height = 30.0,
                )

            val output =
                generator.generateContent(
                    pageSet,
                    listOf(
                        Pair(pageWithColSpacing, listOf(element1)),
                        Pair(pageWithDefaultSpacing, listOf(element2)),
                    ),
                    BuiltInTemplates.FACTORY_DEFAULT_TEMPLATE,
                )

            assertTrue(output.contains("ROW_START_FS (HN 10.0 0.25 14.0)"))
            assertTrue(output.contains("ROW_START_FS (HN 10.0 0.25 6.0)"))
        }

    @Test
    fun testFactoryDefaultTemplate_usesCustomPageFontFamilyAndFontSize() =
        runTest {
            val pageSet =
                PageSetModel(
                    id = "ps_factory_custom_font",
                    name = "Custom Font Page Set",
                    templateFilename = null,
                    pageWidth = 215.9,
                    pageHeight = 279.4,
                    topMargin = 20.0,
                    bottomMargin = 20.0,
                    leftMargin = 20.0,
                    rightMargin = 20.0,
                    horizontalSpacing = 7.0,
                    verticalSpacing = 8.0,
                    mountBorderSize = 2.0,
                    defaultHeader = null,
                    defaultSubHeader = null,
                    defaultFooter = null,
                )

            val pageWithCustomFont =
                PageModel(
                    id = "p_custom_font",
                    pageSetId = "ps_factory_custom_font",
                    sequence = 1L,
                    name = "Custom Font Page",
                    fontFamily = "TR",
                    fontSize = 12.0,
                    colSpacing = 9.0,
                )

            val itemElement =
                PageElementModel(
                    id = "elem_item",
                    pageId = "p_custom_font",
                    sequence = 1L,
                    elementType = PageElementType.ITEM,
                    width = 20.0,
                    height = 25.0,
                )

            val lineBreakEsElement =
                PageElementModel(
                    id = "elem_lb_es",
                    pageId = "p_custom_font",
                    sequence = 2L,
                    elementType = PageElementType.LINE_BREAK,
                    textAlignment = PageElementAlignment.EQUAL_SPACING,
                )

            val itemAfterEs =
                PageElementModel(
                    id = "elem_item_2",
                    pageId = "p_custom_font",
                    sequence = 3L,
                    elementType = PageElementType.ITEM,
                    width = 20.0,
                    height = 25.0,
                )

            val lineBreakLsElement =
                PageElementModel(
                    id = "elem_lb_ls",
                    pageId = "p_custom_font",
                    sequence = 4L,
                    elementType = PageElementType.LINE_BREAK,
                    textAlignment = PageElementAlignment.LEFT_SPACING,
                )

            val itemAfterLs =
                PageElementModel(
                    id = "elem_item_3",
                    pageId = "p_custom_font",
                    sequence = 5L,
                    elementType = PageElementType.ITEM,
                    width = 20.0,
                    height = 25.0,
                )

            val lineBreakFsElement =
                PageElementModel(
                    id = "elem_lb_fs",
                    pageId = "p_custom_font",
                    sequence = 6L,
                    elementType = PageElementType.LINE_BREAK,
                    textAlignment = PageElementAlignment.FIXED_SPACING,
                )

            val spacerElement =
                PageElementModel(
                    id = "elem_spacer",
                    pageId = "p_custom_font",
                    sequence = 7L,
                    elementType = PageElementType.SPACER,
                    width = 15.0,
                )

            val pageWithDefaultFont =
                PageModel(
                    id = "p_default_font",
                    pageSetId = "ps_factory_custom_font",
                    sequence = 2L,
                    name = "Default Font Page",
                    fontFamily = null,
                    fontSize = null,
                    colSpacing = 5.0,
                )

            val defaultPageItem =
                PageElementModel(
                    id = "elem_default_item",
                    pageId = "p_default_font",
                    sequence = 1L,
                    elementType = PageElementType.ITEM,
                    width = 20.0,
                    height = 25.0,
                )

            val output =
                generator.generateContent(
                    pageSet,
                    listOf(
                        Pair(
                            pageWithCustomFont,
                            listOf(
                                itemElement,
                                lineBreakEsElement,
                                itemAfterEs,
                                lineBreakLsElement,
                                itemAfterLs,
                                lineBreakFsElement,
                                spacerElement,
                            ),
                        ),
                        Pair(pageWithDefaultFont, listOf(defaultPageItem)),
                    ),
                    BuiltInTemplates.FACTORY_DEFAULT_TEMPLATE,
                )

            // Custom font assertions for ROW_START_FS, ROW_START_ES, and ROW_START_LS
            assertTrue(output.contains("ROW_START_FS (TR 12.0 0.25 9.0)"))
            assertTrue(output.contains("ROW_START_ES (TR 12.0 0.25)"))
            assertTrue(output.contains("ROW_START_LS (TR 12.0 0.25 9.0)"))

            // Default fallback assertions (HN 10.0)
            assertTrue(output.contains("ROW_START_FS (HN 10.0 0.25 5.0)"))
        }

    @Test
    fun testPageContext_exposesFontAliases() =
        runTest {
            val pageSet =
                PageSetModel(
                    id = "ps_alias",
                    name = "Alias Page Set",
                )
            val page =
                PageModel(
                    id = "p_alias",
                    pageSetId = "ps_alias",
                    sequence = 1L,
                    name = "Alias Page",
                    fontFamily = "HE",
                    fontSize = 11.5,
                )
            val element =
                PageElementModel(
                    id = "elem_alias",
                    pageId = "p_alias",
                    sequence = 1L,
                    elementType = PageElementType.TEXT,
                    fontFamily = "CU",
                    fontSize = 13.5,
                    textContent = "Sample",
                )

            val template =
                """
                {% for page in pages %}
                PAGE_FONT: {{ page.font_family }} | {{ page.font }} | {{ page.fontFamily }}
                PAGE_SIZE: {{ page.font_size }} | {{ page.fontsize }} | {{ page.fontSize }}
                {% for elem in page.elements %}
                ELEM_FONT: {{ elem.font_family }} | {{ elem.font }} | {{ elem.fontFamily }}
                ELEM_SIZE: {{ elem.font_size }} | {{ elem.fontsize }} | {{ elem.fontSize }}
                {% endfor %}
                {% endfor %}
                """.trimIndent()

            val output = generator.generateContent(pageSet, listOf(Pair(page, listOf(element))), template)
            assertTrue(output.contains("PAGE_FONT: HE | HE | HE"))
            assertTrue(output.contains("PAGE_SIZE: 11.5 | 11.5 | 11.5"))
            assertTrue(output.contains("ELEM_FONT: CU | CU | CU"))
            assertTrue(output.contains("ELEM_SIZE: 13.5 | 13.5 | 13.5"))
        }

    @Test
    fun testFactoryDefaultTemplate_emitsPageLevelSizeAndSpacing() =
        runTest {
            val pageSet =
                PageSetModel(
                    id = "ps_size_spacing",
                    name = "Size Spacing Album",
                    pageWidth = 215.9,
                    pageHeight = 279.4,
                    horizontalSpacing = 5.0,
                    verticalSpacing = 6.0,
                )

            val customPage =
                PageModel(
                    id = "p_custom",
                    pageSetId = "ps_size_spacing",
                    sequence = 1L,
                    name = "Custom Page",
                    pageWidth = 210.0,
                    pageHeight = 297.0,
                    colSpacing = 7.5,
                    rowSpacing = 8.5,
                )

            val defaultPage =
                PageModel(
                    id = "p_default",
                    pageSetId = "ps_size_spacing",
                    sequence = 2L,
                    name = "Default Page",
                )

            val output =
                generator.generateContent(
                    pageSet,
                    listOf(
                        Pair(customPage, emptyList()),
                        Pair(defaultPage, emptyList()),
                    ),
                    BuiltInTemplates.FACTORY_DEFAULT_TEMPLATE,
                )

            // Custom page should render its own overridden page dimensions and spacing
            assertTrue(output.contains("ALBUM_PAGES_SIZE (210.0 297.0)"))
            assertTrue(output.contains("ALBUM_PAGES_SPACING (7.5 8.5)"))

            // Default page should fall back to page set dimensions and spacing
            assertTrue(output.contains("ALBUM_PAGES_SIZE (215.9 279.4)"))
            assertTrue(output.contains("ALBUM_PAGES_SPACING (5.0 6.0)"))
        }

    @Test
    fun testGenerateContent_rendersParagraphWithAllParameters() =
        runTest {
            setupData()

            val pageSet =
                PageSetModel(
                    id = "ps_para",
                    name = "Definitives Page Set",
                    header = "King George VI",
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
                )

            val page =
                PageModel(
                    id = "p_para",
                    pageSetId = "ps_para",
                    sequence = 1L,
                    name = "Page 1",
                    fontFamily = "HN",
                    fontSize = 10.0,
                )

            val paragraphElement =
                PageElementModel(
                    id = "elem_p1",
                    pageId = "p_para",
                    sequence = 1L,
                    elementType = "PARAGRAPH",
                    textContent = "Paragraph line 1\nParagraph line 2\n\nSecond block line 1",
                    textAlignment = "JUSTIFY",
                    fontFamily = "TN",
                    fontSize = 10.0,
                    padding = 5.0,
                    vspace = 12.0,
                    rightPadding = 8.0,
                )

            val output =
                generator.generateContent(
                    pageSet,
                    listOf(Pair(page, listOf(paragraphElement))),
                    BuiltInTemplates.FACTORY_DEFAULT_TEMPLATE,
                )

            assertTrue(output.contains("PAGE_TEXT_PARAGRAPH_START (TN 10.0 JUSTIFIED 5.0 12.0 8.0)"))
            assertTrue(output.contains("Paragraph line 1\nParagraph line 2\n\nSecond block line 1"))
            assertTrue(output.contains("\nPAGE_TEXT_PARAGRAPH_END"), "PAGE_TEXT_PARAGRAPH_END must be on its own line")
            assertFalse(
                output.contains(Regex("""[^\r\n]PAGE_TEXT_PARAGRAPH_END""")),
                "PAGE_TEXT_PARAGRAPH_END must not be attached to text",
            )
        }

    @Test
    fun testGenerateContent_rendersParagraphWithDefaultAndPartialParameters() =
        runTest {
            setupData()

            val pageSet =
                PageSetModel(
                    id = "ps_para2",
                    name = "Album",
                    header = null,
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
                )

            val page =
                PageModel(
                    id = "p_para2",
                    pageSetId = "ps_para2",
                    sequence = 1L,
                    name = "Page 1",
                )

            val paraWithPaddingOnly =
                PageElementModel(
                    id = "elem_p_pad",
                    pageId = "p_para2",
                    sequence = 1L,
                    elementType = "PARAGRAPH",
                    textContent = "Simple paragraph with padding only.",
                    textAlignment = "LEFT",
                    fontFamily = "HN",
                    fontSize = 11.0,
                    padding = 4.0,
                )

            val paraNoParams =
                PageElementModel(
                    id = "elem_p_plain",
                    pageId = "p_para2",
                    sequence = 2L,
                    elementType = "PARAGRAPH",
                    textContent = "Simple paragraph with default alignment.",
                    textAlignment = null,
                    fontFamily = null,
                    fontSize = null,
                )

            val output =
                generator.generateContent(
                    pageSet,
                    listOf(Pair(page, listOf(paraWithPaddingOnly, paraNoParams))),
                    BuiltInTemplates.FACTORY_DEFAULT_TEMPLATE,
                )

            assertTrue(output.contains("PAGE_TEXT_PARAGRAPH_START (HN 11.0 LEFT 4.0 0.0 4.0)"))
            assertTrue(output.contains("Simple paragraph with padding only."))
            assertTrue(output.contains("PAGE_TEXT_PARAGRAPH_START (HN 10.0 JUSTIFIED 0.0 0.0 0.0)"))
            assertTrue(output.contains("Simple paragraph with default alignment."))
            assertTrue(output.contains("\nPAGE_TEXT_PARAGRAPH_END"), "PAGE_TEXT_PARAGRAPH_END must be on its own line")
            assertFalse(
                output.contains(Regex("""[^\r\n]PAGE_TEXT_PARAGRAPH_END""")),
                "PAGE_TEXT_PARAGRAPH_END must not be attached to text",
            )
        }

    @Test
    fun testGenerateContent_rendersParagraphWithLegacyTemplateFallback() =
        runTest {
            setupData()

            val pageSet =
                PageSetModel(
                    id = "ps_legacy",
                    name = "Legacy Album",
                    header = null,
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
                )

            val page =
                PageModel(
                    id = "p_legacy",
                    pageSetId = "ps_legacy",
                    sequence = 1L,
                    name = "Page 1",
                )

            val paraElem =
                PageElementModel(
                    id = "elem_legacy_para",
                    pageId = "p_legacy",
                    sequence = 1L,
                    elementType = "PARAGRAPH",
                    textContent = "Fallback paragraph in legacy template.",
                    textAlignment = "JUSTIFY",
                    fontFamily = "TN",
                    fontSize = 12.0,
                    padding = 5.0,
                    vspace = 10.0,
                    rightPadding = 8.0,
                )

            val legacyTemplate =
                """
                ALBUM_TITLE ("{{ page_set.name }}")
                {% for page in pages %}
                PAGE_START
                {% for element in page.elements %}
                {% if element.type == "TEXT" %}
                PAGE_TEXT_CENTRE ({{ element.font_family }} {{ element.font_size }} "{{ element.text_content }}")
                {% set row_started = false %}
                {% endif %}
                {% endfor %}
                {% endfor %}
                """.trimIndent()

            val output =
                generator.generateContent(
                    pageSet,
                    listOf(Pair(page, listOf(paraElem))),
                    legacyTemplate,
                )

            assertTrue(output.contains("PAGE_TEXT_PARAGRAPH_START (TN 12.0 JUSTIFIED 5.0 10.0 8.0)"))
            assertTrue(output.contains("Fallback paragraph in legacy template."))
            assertTrue(output.contains("PAGE_TEXT_PARAGRAPH_END"))
        }

    @Test
    fun testGenerateContent_withImageElement_noFrameWhenBorderOff() =
        runTest {
            val pageSet =
                PageSetModel(
                    id = "ps_img_1",
                    name = "Images Page Set",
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
                )

            val page =
                PageModel(
                    id = "p_img_1",
                    pageSetId = "ps_img_1",
                    sequence = 1L,
                    name = "Page 1",
                )

            val imgElem =
                PageElementModel(
                    id = "elem_img_no_border",
                    pageId = "p_img_1",
                    sequence = 1L,
                    elementType = "IMAGE",
                    width = 25.0,
                    height = 30.0,
                    imagePath = "/path/to/watermark.png",
                    imageCaption = "Crown Wmk",
                    showBorder = false,
                )

            val output =
                generator.generateContent(
                    pageSet,
                    listOf(Pair(page, listOf(imgElem))),
                    BuiltInTemplates.FACTORY_DEFAULT_TEMPLATE,
                )

            assertTrue(output.contains("STAMP_ADD_IMG (25.0 30.0 \"/path/to/watermark.png\" \"\" \"Crown Wmk\" \"\" NO_FRAME)"))
        }

    @Test
    fun testGenerateContent_withImageElement_withFrameWhenBorderOn() =
        runTest {
            val pageSet =
                PageSetModel(
                    id = "ps_img_2",
                    name = "Images Page Set",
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
                )

            val page =
                PageModel(
                    id = "p_img_2",
                    pageSetId = "ps_img_2",
                    sequence = 1L,
                    name = "Page 1",
                )

            val imgElem =
                PageElementModel(
                    id = "elem_img_bordered",
                    pageId = "p_img_2",
                    sequence = 1L,
                    elementType = "IMAGE",
                    width = 40.0,
                    height = 50.0,
                    imagePath = "/path/to/photo.jpg",
                    imageCaption = "Postage Stamp Museum",
                    showBorder = true,
                )

            val output =
                generator.generateContent(
                    pageSet,
                    listOf(Pair(page, listOf(imgElem))),
                    BuiltInTemplates.FACTORY_DEFAULT_TEMPLATE,
                )

            assertTrue(output.contains("STAMP_ADD_IMG (40.0 50.0 \"/path/to/photo.jpg\" \"\" \"Postage Stamp Museum\" \"\")"))
            assertFalse(output.contains("NO_FRAME"))
        }

    @Test
    fun testGenerateContent_withImageElement_fallbackInLegacyCustomTemplate() =
        runTest {
            val pageSet =
                PageSetModel(
                    id = "ps_img_legacy",
                    name = "Legacy Custom Template Page Set",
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
                )

            val page =
                PageModel(
                    id = "p_legacy_img",
                    pageSetId = "ps_img_legacy",
                    sequence = 1L,
                    name = "Page 1",
                )

            val imgElem =
                PageElementModel(
                    id = "elem_legacy_img",
                    pageId = "p_legacy_img",
                    sequence = 1L,
                    elementType = "IMAGE",
                    width = 20.0,
                    height = 20.0,
                    imagePath = "/images/wm.png",
                    imageCaption = "Fallback Wmk",
                    showBorder = false,
                )

            val legacyCustomTemplate =
                """
                ALBUM_TITLE ("{{ page_set.name }}")
                {% for page in pages %}
                PAGE_START
                {% for element in page.elements %}
                {% if element.type == "ITEM" %}
                STAMP_ADD ({{ element.width }} {{ element.height }} "" "" "")
                {% endif %}
                {% endfor %}
                {% endfor %}
                """.trimIndent()

            val output =
                generator.generateContent(
                    pageSet,
                    listOf(Pair(page, listOf(imgElem))),
                    legacyCustomTemplate,
                )

            assertTrue(output.contains("STAMP_ADD_IMG (20.0 20.0 \"/images/wm.png\" \"\" \"Fallback Wmk\" \"\" NO_FRAME)"))
        }

    @Test
    fun testWrapBoxText_wrapsWhenApproachingBorder() {
        // In 21 mm box with 8pt font (max chars ~12)
        assertEquals(
            "Dark yellow\\ngreen",
            wrapBoxText("Dark yellow green", boxWidthMm = 21.0, fontSizePt = 8.0, newline = "\\n"),
        )
        assertEquals(
            "Black grey\\ngreen",
            wrapBoxText("Black grey green", boxWidthMm = 21.0, fontSizePt = 8.0, newline = "\\n"),
        )
        assertEquals(
            "Deep olive\\ngreen",
            wrapBoxText("Deep olive green", boxWidthMm = 21.0, fontSizePt = 8.0, newline = "\\n"),
        )
        assertEquals(
            "Turquoise\\nblue",
            wrapBoxText("Turquoise blue", boxWidthMm = 21.0, fontSizePt = 8.0, newline = "\\n"),
        )
        assertEquals(
            "Bright\\ncarmine",
            wrapBoxText("Bright carmine", boxWidthMm = 21.0, fontSizePt = 8.0, newline = "\\n"),
        )
        assertEquals(
            "Dark yellow\ngreen",
            wrapBoxText("Dark yellow green", boxWidthMm = 21.0, fontSizePt = 8.0, newline = "\n"),
        )

        // Short texts that do not approach border stay on single line
        assertEquals("Red", wrapBoxText("Red", boxWidthMm = 21.0, fontSizePt = 8.0))
        assertEquals("Red Brown", wrapBoxText("Red Brown", boxWidthMm = 21.0, fontSizePt = 8.0))
        assertEquals("Dark orange", wrapBoxText("Dark orange", boxWidthMm = 21.0, fontSizePt = 8.0))
        assertEquals("Ultramarine", wrapBoxText("Ultramarine", boxWidthMm = 21.0, fontSizePt = 8.0))
        assertEquals("Bistre brown", wrapBoxText("Bistre brown", boxWidthMm = 21.0, fontSizePt = 8.0))

        // In 40 mm wide box, "Dark yellow green" has ample margin (> 10mm) and does not wrap
        assertEquals("Dark yellow green", wrapBoxText("Dark yellow green", boxWidthMm = 40.0, fontSizePt = 8.0))
    }

    @Test
    fun testGenerator_wrapsColorsInsideStampBoxWhenCloseToBorder() =
        runTest {
            val item =
                ReferenceItemModel(
                    id = "item_gb462",
                    title = "1/2d Dark yellow green",
                    catalogCode = "GB 462",
                    faceValue = "1/2d",
                    details = mapOf("Colors" to "Dark yellow green", "Size" to "21 x 24 mm"),
                )
            repository.insertReferenceItem(item)

            val element =
                PageElementModel(
                    id = "elem_1",
                    pageId = "p1",
                    sequence = 1,
                    elementType = PageElementType.ITEM,
                    referenceItemId = "item_gb462",
                    width = 21.0,
                    height = 24.0,
                    fontSize = 8.0,
                )

            val pageSet =
                PageSetModel(
                    id = "ps1",
                    name = "GB Definitives",
                    pageWidth = 215.9,
                    pageHeight = 279.4,
                )
            val page =
                PageModel(
                    id = "p1",
                    pageSetId = "ps1",
                    sequence = 1L,
                    name = "Page 1",
                )

            val template =
                """
                {% for page in pages %}
                {% for element in page.elements %}
                STAMP_ADD ({{ element.width }} {{ element.height }} "{{ element.face_value }}\n\n{{ element.item.details['Colors'] }}" "{{ element.catalog_code }}")
                {% endfor %}
                {% endfor %}
                """.trimIndent()

            val output =
                generator.generateContent(
                    pageSet,
                    listOf(Pair(page, listOf(element))),
                    template,
                )

            assertTrue(
                output.contains("""STAMP_ADD (21.0 24.0 "1/2d\n\nDark yellow\ngreen""""),
                "Expected output to contain wrapped 'Dark yellow\\ngreen', but was:\n$output",
            )
        }

    @Test
    fun testAlbumEasyGeneratorBatchPrefetchOver500Items() =
        runTest {
            setupData()
            val totalItems = 550
            val ids = (1..totalItems).map { "bulk_ref_$it" }

            database.collectiblesQueries.transaction {
                ids.forEach { id ->
                    database.collectiblesQueries.insertReferenceItem(
                        id = id,
                        category_id = "cat1",
                        country_id = "co1",
                        title = "Bulk Item $id",
                        issue_year = 2024L,
                        issue_date = null,
                        issue_date_num = null,
                        face_value = "10p",
                        face_value_num = 10.0,
                        denomination_id = null,
                        data_source_id = null,
                        data_source_item_id = null,
                        details = """{"Size": "25 x 30"}""",
                    )
                }
            }

            val pageSet = PageSetModel(id = "ps_bulk", name = "Bulk Album", pageWidth = 210.0, pageHeight = 297.0)
            val elements: List<PageElementModel> =
                ids.mapIndexed { idx, id ->
                    PageElementModel(
                        id = "el_$idx",
                        pageId = "p_bulk",
                        sequence = idx.toLong(),
                        elementType = PageElementType.ITEM,
                        referenceItemId = id,
                    )
                }
            val page = PageModel(id = "p_bulk", pageSetId = "ps_bulk", sequence = 1L, name = "Page 1")

            val template =
                """
                {% for page in pages %}
                {% for element in page.elements %}
                STAMP_ADD ({{ element.width }} {{ element.height }} "{{ element.title }}")
                {% endfor %}
                {% endfor %}
                """.trimIndent()

            val pagesList: List<Pair<PageModel, List<PageElementModel>>> = listOf(Pair(page, elements))
            val output = generator.generateContent(pageSet, pagesList, template)

            assertTrue(output.contains("""STAMP_ADD (25.0 30.0 "Bulk Item bulk_ref_1")"""))
            assertTrue(output.contains("""STAMP_ADD (25.0 30.0 "Bulk Item bulk_ref_550")"""))
        }

    @Test
    fun testDualCaseAliasesInTemplate() =
        runTest {
            setupData()
            val pageSet = PageSetModel(id = "ps1", name = "Test Album", pageWidth = 210.0, pageHeight = 297.0)
            val page = PageModel(id = "p1", pageSetId = "ps1", sequence = 1L, name = "Page 1")
            val element =
                PageElementModel(
                    id = "el1",
                    pageId = "p1",
                    sequence = 1L,
                    elementType = PageElementType.ITEM,
                    referenceItemId = "item1",
                    referenceCountryName = "United Kingdom",
                    referenceFaceValue = "1.00",
                )
            val template =
                """
                {% for page in pages %}
                PAGE_SIZE ({{ page.pageWidth }} {{ page.page_width }} {{ page.pageHeight }} {{ page.page_height }})
                {% for element in page.elements %}
                CAMEL: {{ element.countryName }} - {{ element.rawFaceValue }}
                SNAKE: {{ element.country_name }} - {{ element.raw_face_value }}
                {% endfor %}
                {% endfor %}
                """.trimIndent()
            val output = generator.generateContent(pageSet, listOf(Pair(page, listOf(element))), template)
            assertTrue(output.contains("PAGE_SIZE (210.0 210.0 297.0 297.0)"))
            assertTrue(output.contains("CAMEL: United Kingdom - 1.00"))
            assertTrue(output.contains("SNAKE: United Kingdom - 1.00"))
        }
}

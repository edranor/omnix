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
        generator = AlbumEasyGenerator(repository)
    }

    private suspend fun setupData() {
        database.collectiblesQueries.insertCategory("cat1", "stamps", "Stamps", "[]", "[]", null)
        database.collectiblesQueries.insertCountry("co1", "United Kingdom", "GB", "UK")
        database.collectiblesQueries.insertPublisher("pub1", "SG", "Stanley Gibbons", 1L)
        database.collectiblesQueries.insertCountryDefaultPublisher("co1", "cat1", "pub1")

        repository.insertReferenceItem(
            ReferenceItemModel(
                id = "item1",
                categoryId = CategoryId("cat1"),
                categoryCode = null,
                categoryName = null,
                countryId = CountryId("co1"),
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
                PageSetModel(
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
                PageModel(
                    id = "p1",
                    pageSetId = "album1",
                    sequence = 1L,
                    name = "Page 1",
                    datasetId = null,
                    templateFilename = null,
                    rowSpacing = 8.0,
                    colSpacing = 7.0,
                    fontFamily = "TN",
                    fontSize = 11.0,
                )

            val elements =
                listOf(
                    PageElementModel(
                        id = "e1",
                        pageId = "p1",
                        sequence = 1L,
                        elementType = "TEXT",
                        referenceItemId = null,
                        width = null,
                        textContent = "Introduction with \"quotes\"\nand newlines",
                        textAlignment = "LEFT",
                        fontFamily = "HN",
                        fontSize = 12.0,
                    ),
                    PageElementModel(
                        id = "e2",
                        pageId = "p1",
                        sequence = 2L,
                        elementType = "LINE_BREAK",
                        referenceItemId = null,
                        width = null,
                        textContent = null,
                        textAlignment = null,
                        fontFamily = "CN",
                        fontSize = 7.0,
                    ),
                    PageElementModel(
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
                    PageElementModel(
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
                    PageElementModel(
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
                album title=page_set.name, mount_border=page_set.mount_border
                default_page_size 215.9, 279.4
                for p in page_set.pages
                    page ...p
                    text p.name, font=p.font, align="center"
                    for el in p.elements
                        switch el.type
                            case "row"
                                row ...el
                            case "text"
                                text ...el
                            case "item"
                                item ...el, inside=el.title, footer_center=el.catalog_code
                            case "spacer"
                                spacer ...el
                            case "vspace"
                                vspace ...el
                        end
                    end
                end
                """.trimIndent()

            val pagesWithElements = listOf(Pair(page, elements))

            val output = generator.generateContent(album, pagesWithElements, templateContent)

            assertTrue(output.contains("ALBUM_TITLE (\"Test Album\")"))
            assertTrue(output.contains("ALBUM_PAGES_SIZE (215.9 279.4)"))
            assertTrue(output.contains("PAGE_START"))
            assertTrue(output.contains("ALBUM_PAGES_SPACING (7.0 8.0)"))
            assertTrue(output.contains("PAGE_TEXT_CENTRE (TN 11.0 \"Page 1\")"))
            assertTrue(output.contains("PAGE_TEXT (HN 12.0 \"Introduction with \\\"quotes\\\"\\nand newlines\")"))
            assertTrue(output.contains("ROW_START_FS (CN 7.0 0.25 7.0)"))
            assertTrue(output.contains("PAGE_VSPACE (20.0)"))
            assertTrue(output.contains("STAMP_ADD (24.0 28.0 \"Penny Black\" \"\" \"\" \"\")"))
            assertTrue(output.contains("STAMP_ADD_BLANK (15.0 0.1 \"\")"))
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
                album title=page_set.name
                default_page_size page_set.page_width, page_set.page_height
                default_margins page_set.left_margin, page_set.right_margin, page_set.top_margin, page_set.bottom_margin
                for p in page_set.pages
                    page ...p
                end
                """.trimIndent()

            val output = generator.generateContent(album, listOf(Pair(page, emptyList())), template)

            assertTrue(output.contains("ALBUM_TITLE (\"A4 Album\")"))
            assertTrue(output.contains("ALBUM_PAGES_SIZE (210.0 297.0)"))
            assertTrue(output.contains("ALBUM_PAGES_MARGINS (25.0 25.0 15.0 15.0)"))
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
                )

            val pageDefault =
                PageModel(
                    id = "p1",
                    pageSetId = "ps_letter",
                    sequence = 1L,
                    name = "Page 1",
                )

            val pageOverride =
                PageModel(
                    id = "p2",
                    pageSetId = "ps_letter",
                    sequence = 2L,
                    name = "Page 2 A4 Override",
                    pageWidth = 210.0,
                    pageHeight = 297.0,
                )

            val output =
                generator.generateContent(
                    album,
                    listOf(Pair(pageDefault, emptyList()), Pair(pageOverride, emptyList())),
                    BuiltInTemplates.FACTORY_DEFAULT_TEMPLATE,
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
                    pageWidth = 215.9,
                    pageHeight = 279.4,
                    mountBorderSize = 0.0,
                )

            val page =
                PageModel(
                    id = "page_face_val",
                    pageSetId = "album_face_val",
                    sequence = 1L,
                    name = "Stamps",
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
                for p in page_set.pages
                    page ...p
                    for el in p.elements
                        item ...el, footer_center=el.face_value, footer_right="raw:{el.raw_face_value}"
                    end
                end
                """.trimIndent()

            val output = generator.generateContent(album, listOf(Pair(page, elements)), template)
            assertTrue(output.contains("""STAMP_ADD (25.0 30.0 "" "" "2/6d" "raw:2/6")"""))
            assertTrue(output.contains("""STAMP_ADD (25.0 30.0 "" "" "10/-" "raw:10")"""))
            assertTrue(output.contains("""STAMP_ADD (25.0 30.0 "" "" "$1" "raw:1")"""))
        }

    @Test
    fun testGenerateContent_withCustomFontsLoop() =
        runTest {
            setupData()
            val album =
                PageSetModel(
                    id = "album_font",
                    name = "Font Album",
                    pageWidth = 215.9,
                    pageHeight = 279.4,
                )
            val page =
                PageModel(
                    id = "p_font",
                    pageSetId = "album_font",
                    sequence = 1L,
                    name = "Font Page",
                )

            val customFonts =
                listOf(
                    AlbumEasyCustomFont(alias = "TNR", fontName = "Times New Roman"),
                    AlbumEasyCustomFont(alias = "ROB", fontName = "Roboto"),
                )

            val output =
                generator.generateContent(
                    album,
                    listOf(Pair(page, emptyList())),
                    BuiltInTemplates.FACTORY_DEFAULT_TEMPLATE,
                    customFonts = customFonts,
                )

            assertTrue(output.contains("ALBUM_DEFINE_FONT (TNR \"Times New Roman\")"))
            assertTrue(output.contains("ALBUM_DEFINE_FONT (ROB \"Roboto\")"))
        }

    @Test
    fun testPageSetNameAndHeaderInFactoryDefaultTemplate() =
        runTest {
            val pageSetWithHeader =
                PageSetModel(
                    id = "ps_hdr",
                    name = "Great Britain 1840-1952",
                    pageWidth = 215.9,
                    pageHeight = 279.4,
                    topMargin = 20.0,
                    bottomMargin = 20.0,
                    leftMargin = 20.0,
                    rightMargin = 20.0,
                    horizontalSpacing = 5.0,
                    verticalSpacing = 5.0,
                    mountBorderSize = 2.0,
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
                )

            val output =
                generator.generateContent(
                    pageSetWithHeader,
                    listOf(Pair(page, emptyList())),
                    BuiltInTemplates.FACTORY_DEFAULT_TEMPLATE,
                )

            assertTrue(output.contains("ALBUM_TITLE (\"Great Britain 1840-1952\")"))
            assertTrue(output.contains("ALBUM_PAGES_HEADER (HB 26.0 C \"Queen Victoria Line-Engraved\")"))
            assertTrue(output.contains("ALBUM_PAGES_HEADER_PAD (8.0)"))
        }

    @Test
    fun testFactoryDefaultTemplate_omitsHeaderWhenHeaderIsEmpty() =
        runTest {
            val pageSetNoHeader =
                PageSetModel(
                    id = "ps_no_hdr",
                    name = "Untitled Page Set",
                    pageWidth = 215.9,
                    pageHeight = 279.4,
                    header = null,
                )

            val page =
                PageModel(
                    id = "p_no_hdr_1",
                    pageSetId = "ps_no_hdr",
                    sequence = 1L,
                    name = "Page 1",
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
    fun testPageSetHeaderWithQuotesEscaped() =
        runTest {
            val pageSet =
                PageSetModel(
                    id = "ps_quotes",
                    name = "Special Stamps",
                    pageWidth = 215.9,
                    pageHeight = 279.4,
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
    fun testFactoryDefaultTemplate_respectsPageColSpacingOverride() =
        runTest {
            val pageSet =
                PageSetModel(
                    id = "ps_factory_col_spacing",
                    name = "Factory Spacing Set",
                    pageWidth = 215.9,
                    pageHeight = 279.4,
                    horizontalSpacing = 6.0,
                    verticalSpacing = 8.0,
                    mountBorderSize = 2.0,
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

            assertTrue(output.contains("ROW_START_FS (HN 8.0 0.25 14.0)"))
            assertTrue(output.contains("ROW_START_FS (HN 8.0 0.25 6.0)"))
        }

    @Test
    fun testFactoryDefaultTemplate_usesCustomPageFontAndItemFontHierarchy() =
        runTest {
            val pageSet =
                PageSetModel(
                    id = "ps_factory_custom_font",
                    name = "Custom Font Page Set",
                    pageWidth = 215.9,
                    pageHeight = 279.4,
                    horizontalSpacing = 7.0,
                    verticalSpacing = 8.0,
                    mountBorderSize = 2.0,
                    pageFont = "CN",
                    pageFontSize = 11.0,
                    itemFont = "HN",
                    itemFontSize = 8.5,
                )

            val pageWithCustomFont =
                PageModel(
                    id = "p_custom_font",
                    pageSetId = "ps_factory_custom_font",
                    sequence = 1L,
                    name = "Custom Font Page",
                    fontFamily = "TB",
                    fontSize = 14.0,
                    itemFontFamily = "TN",
                    itemFontSize = 12.0,
                    colSpacing = 9.0,
                )

            val textOnCustomPage =
                PageElementModel(
                    id = "elem_text_custom",
                    pageId = "p_custom_font",
                    sequence = 0L,
                    elementType = PageElementType.TEXT,
                    textContent = "Custom Page Heading",
                    textAlignment = PageElementAlignment.CENTER,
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
                    itemFontFamily = null,
                    itemFontSize = null,
                    colSpacing = 5.0,
                )

            val textOnDefaultPage =
                PageElementModel(
                    id = "elem_text_default",
                    pageId = "p_default_font",
                    sequence = 0L,
                    elementType = PageElementType.TEXT,
                    textContent = "Default Page Heading",
                    textAlignment = PageElementAlignment.CENTER,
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
                                textOnCustomPage,
                                itemElement,
                                lineBreakEsElement,
                                itemAfterEs,
                                lineBreakLsElement,
                                itemAfterLs,
                                lineBreakFsElement,
                                spacerElement,
                            ),
                        ),
                        Pair(pageWithDefaultFont, listOf(textOnDefaultPage, defaultPageItem)),
                    ),
                    BuiltInTemplates.FACTORY_DEFAULT_TEMPLATE,
                )

            assertTrue(output.contains("PAGE_TEXT_CENTRE (TB 14.0 \"Custom Page Heading\")"))
            assertTrue(output.contains("ROW_START_FS (TN 12.0 0.25 9.0)"))
            assertTrue(output.contains("ROW_START_ES (TN 12.0 0.25)"))
            assertTrue(output.contains("ROW_START_LS (TN 12.0 0.25 9.0)"))
            assertTrue(output.contains("PAGE_TEXT_CENTRE (CN 11.0 \"Default Page Heading\")"))
            assertTrue(output.contains("ROW_START_FS (HN 8.5 0.25 5.0)"))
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

            assertTrue(output.contains("ALBUM_PAGES_SIZE (210.0 297.0)"))
            assertTrue(output.contains("ALBUM_PAGES_SPACING (7.5 8.5)"))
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
                    pageWidth = 215.9,
                    pageHeight = 279.4,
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
        }

    @Test
    fun testGenerateContent_rendersParagraphWithDefaultAndPartialParameters() =
        runTest {
            setupData()

            val pageSet =
                PageSetModel(
                    id = "ps_para2",
                    name = "Album",
                    pageWidth = 215.9,
                    pageHeight = 279.4,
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
        }

    @Test
    fun testGenerateContent_withImageElement_noFrameWhenBorderOff() =
        runTest {
            val pageSet =
                PageSetModel(
                    id = "ps_img_1",
                    name = "Images Page Set",
                    pageWidth = 215.9,
                    pageHeight = 279.4,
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
                    pageWidth = 215.9,
                    pageHeight = 279.4,
                    mountBorderSize = 2.0,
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

            assertTrue(output.contains("STAMP_ADD_IMG (44.0 54.0 \"/path/to/photo.jpg\" \"\" \"Postage Stamp Museum\" \"\")"))
            assertFalse(output.contains("NO_FRAME"))
        }

    @Test
    fun testWrapBoxText_wrapsWhenApproachingBorder() {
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

        assertEquals("Red", wrapBoxText("Red", boxWidthMm = 21.0, fontSizePt = 8.0))
        assertEquals("Red Brown", wrapBoxText("Red Brown", boxWidthMm = 21.0, fontSizePt = 8.0))
        assertEquals("Dark orange", wrapBoxText("Dark orange", boxWidthMm = 21.0, fontSizePt = 8.0))
        assertEquals("Ultramarine", wrapBoxText("Ultramarine", boxWidthMm = 21.0, fontSizePt = 8.0))
        assertEquals("Bistre brown", wrapBoxText("Bistre brown", boxWidthMm = 21.0, fontSizePt = 8.0))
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
                    mountBorderSize = 0.0,
                )
            val page =
                PageModel(
                    id = "p1",
                    pageSetId = "ps1",
                    sequence = 1L,
                    name = "Page 1",
                    fontSize = 8.0,
                )

            val output =
                generator.generateContent(
                    pageSet,
                    listOf(Pair(page, listOf(element))),
                    BuiltInTemplates.FACTORY_DEFAULT_TEMPLATE,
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
                for p in page_set.pages
                    page ...p
                    for el in p.elements
                        item ...el, footer_center=el.title
                    end
                end
                """.trimIndent()

            val pagesList: List<Pair<PageModel, List<PageElementModel>>> = listOf(Pair(page, elements))
            val output = generator.generateContent(pageSet, pagesList, template)

            assertTrue(output.contains("""STAMP_ADD (25.0 30.0 "" "" "Bulk Item bulk_ref_1" "")"""))
            assertTrue(output.contains("""STAMP_ADD (25.0 30.0 "" "" "Bulk Item bulk_ref_550" "")"""))
        }

    @Test
    fun testDefaultTemplate_itemFooters_omittedWhenDisabledAtPageSetLevel() =
        runTest {
            setupData()
            repository.insertReferenceItem(
                ReferenceItemModel(
                    id = "item_footers_test",
                    categoryId = CategoryId("cat1"),
                    countryId = CountryId("co1"),
                    title = "Jubilee 1935",
                    issueYear = 1935,
                    faceValue = "2d",
                    catalogCode = "SG-456",
                    details = mapOf("Size" to "25 x 30 mm"),
                ),
            )
            database.collectiblesQueries.insertPublisherCode("item_footers_test", "pub1", "SG-456", null, null, null)

            val pageSet =
                PageSetModel(
                    id = "ps_no_footers",
                    name = "No Footers Album",
                )
            val page =
                PageModel(
                    id = "p_1",
                    pageSetId = "ps_no_footers",
                    sequence = 1L,
                    name = "Page 1",
                    showCatalogCode = false,
                    showIssueYear = false,
                )
            val element =
                PageElementModel(
                    id = "el_1",
                    pageId = "p_1",
                    sequence = 1L,
                    elementType = PageElementType.ITEM,
                    referenceItemId = "item_footers_test",
                )

            val output =
                generator.generateContent(
                    pageSet,
                    listOf(Pair(page, listOf(element))),
                    BuiltInTemplates.FACTORY_DEFAULT_TEMPLATE,
                )

            assertFalse(output.contains("SG-456"), "Catalog code should be omitted when page showCatalogCode is false")
            assertFalse(output.contains("1935"), "Issue year should be omitted when page showIssueYear is false")
        }

    @Test
    fun testDefaultTemplate_itemFooters_independentPageSettings() =
        runTest {
            setupData()
            repository.insertReferenceItem(
                ReferenceItemModel(
                    id = "item_footers_override",
                    categoryId = CategoryId("cat1"),
                    countryId = CountryId("co1"),
                    title = "Coronation 1937",
                    issueYear = 1937,
                    faceValue = "1.5d",
                    catalogCode = "SG-789",
                    details = mapOf("Size" to "25 x 30 mm"),
                ),
            )
            database.collectiblesQueries.insertPublisherCode("item_footers_override", "pub1", "SG-789", null, null, null)

            val pageSet = PageSetModel(id = "ps_test", name = "Test Album")
            val page =
                PageModel(
                    id = "p_override",
                    pageSetId = "ps_test",
                    sequence = 1L,
                    name = "Page 1",
                    showCatalogCode = true,
                    showIssueYear = false,
                )
            val element =
                PageElementModel(
                    id = "el_override",
                    pageId = "p_override",
                    sequence = 1L,
                    elementType = PageElementType.ITEM,
                    referenceItemId = "item_footers_override",
                )

            val output =
                generator.generateContent(
                    pageSet,
                    listOf(Pair(page, listOf(element))),
                    BuiltInTemplates.FACTORY_DEFAULT_TEMPLATE,
                )

            assertTrue(output.contains("SG-789"), "Catalog code should be present when page showCatalogCode is true")
            assertFalse(output.contains("1937"), "Issue year should be omitted when page showIssueYear is false")
        }

    @Test
    fun testDefaultTemplate_itemFooters_enabledByDefault() =
        runTest {
            setupData()
            repository.insertReferenceItem(
                ReferenceItemModel(
                    id = "item_footers_default",
                    categoryId = CategoryId("cat1"),
                    countryId = CountryId("co1"),
                    title = "Victory 1946",
                    issueYear = 1946,
                    faceValue = "3d",
                    catalogCode = "SG-999",
                    details = mapOf("Size" to "25 x 30 mm"),
                ),
            )
            database.collectiblesQueries.insertPublisherCode("item_footers_default", "pub1", "SG-999", null, null, null)

            val pageSet = PageSetModel(id = "ps_default", name = "Default Album")
            val page = PageModel(id = "p_default", pageSetId = "ps_default", sequence = 1L, name = "Page 1")
            val element =
                PageElementModel(
                    id = "el_default",
                    pageId = "p_default",
                    sequence = 1L,
                    elementType = PageElementType.ITEM,
                    referenceItemId = "item_footers_default",
                )

            val output =
                generator.generateContent(
                    pageSet,
                    listOf(Pair(page, listOf(element))),
                    BuiltInTemplates.FACTORY_DEFAULT_TEMPLATE,
                )

            assertTrue(output.contains("SG-999"), "Catalog code should be present by default")
            assertTrue(output.contains("1946"), "Issue year should be present by default")
        }
}

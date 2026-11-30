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
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class PageSetAutoLayoutEngineTest {
    private lateinit var database: OmnixDatabase
    private lateinit var repository: ReferenceItemsRepository
    private lateinit var engine: PageSetAutoLayoutEngine

    @Before
    fun setup() {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        OmnixDatabase.Schema.create(driver)
        database = OmnixDatabase(driver)

        val testDispatcher = UnconfinedTestDispatcher()
        repository = ReferenceItemsRepository(database, driver, testDispatcher)
        engine = PageSetAutoLayoutEngine(repository)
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
                dataSourceId = DataSourceId("src_colnect"),
                dataSourceItemId = "c1",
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
                dataSourceId = DataSourceId("src_colnect"),
                dataSourceItemId = "c2",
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

            val pageSet =
                PageSetModel(
                    id = "album1",
                    name = "Test Page Set",
                    templateFilename = null,
                    pageWidth = 210.0,
                    pageHeight = 297.0,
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

            val elements =
                listOf(
                    // Row 1: item1 (34) + 5 + item1 (34) + 5 + item2 (64) = 137. Fits in 170.
                    PageElementModel("e1", "p1", 1L, "ITEM", "item1"),
                    PageElementModel("e2", "p1", 2L, "ITEM", "item1"),
                    PageElementModel("e3", "p1", 3L, "ITEM", "item2"),
                    // Adding another item2 (64). 137 + 5 + 64 = 206. Greater than 170. Should wrap!
                    PageElementModel("e4", "p1", 4L, "ITEM", "item2"),
                )

            val layouted = engine.applyAutoLayout(pageSet, elements)

            // Output should be: e1, e2, e3, LINE_BREAK, e4
            assertEquals(5, layouted.size)
            assertEquals(PageElementType.ITEM, layouted[0].elementType)
            assertEquals(PageElementType.ITEM, layouted[1].elementType)
            assertEquals(PageElementType.ITEM, layouted[2].elementType)
            assertEquals(PageElementType.LINE_BREAK, layouted[3].elementType)
            assertEquals(PageElementType.ITEM, layouted[4].elementType)

            // Sequences should be fixed
            assertEquals(1L, layouted[0].sequence)
            assertEquals(5L, layouted[4].sequence)
        }

    @Test
    fun testTextElementForcesLineBreak() =
        runTest {
            setupData()

            val pageSet =
                PageSetModel(
                    id = "album1",
                    name = "Test Page Set",
                    templateFilename = null,
                    pageWidth = 210.0,
                    pageHeight = 297.0,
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

            val elements =
                listOf(
                    PageElementModel("e1", "p1", 1L, "ITEM", "item1"),
                    PageElementModel("e2", "p1", 2L, "TEXT", textContent = "Hello"),
                    PageElementModel("e3", "p1", 3L, "ITEM", "item1"),
                )

            val layouted = engine.applyAutoLayout(pageSet, elements)

            // TEXT element should force wrap next element, so it doesn't try to place e3 on same line as e2.
            // e1 (34) + 5 + e2 (170) > 170. So wrap before e2.
            // e2 takes full width, so wrap before e3.

            assertEquals(5, layouted.size)
            assertEquals(PageElementType.ITEM, layouted[0].elementType) // e1
            assertEquals(PageElementType.LINE_BREAK, layouted[1].elementType) // Wrap for TEXT
            assertEquals(PageElementType.TEXT, layouted[2].elementType) // e2
            assertEquals(PageElementType.LINE_BREAK, layouted[3].elementType) // Wrap after TEXT
            assertEquals(PageElementType.ITEM, layouted[4].elementType) // e3
        }

    @Test
    fun testExplicitLayoutHintWrapsAccordingToSpecifiedPattern() =
        runTest {
            setupData()

            val pageSet =
                PageSetModel(
                    id = "album1",
                    name = "Test Page Set",
                    templateFilename = null,
                    pageWidth = 210.0,
                    pageHeight = 297.0,
                    topMargin = 20.0,
                    bottomMargin = 20.0,
                    leftMargin = 20.0,
                    rightMargin = 20.0,
                    horizontalSpacing = 5.0,
                    verticalSpacing = 5.0,
                    mountBorderSize = 2.0,
                )

            // 4 stamps of item1 (34mm each). Usable width is 170mm.
            // 4 * 34 + 3 * 5 = 151mm <= 170mm. All 4 normally fit in 1 row!
            val elements =
                listOf(
                    PageElementModel("e1", "p1", 1L, "ITEM", "item1"),
                    PageElementModel("e2", "p1", 2L, "ITEM", "item1"),
                    PageElementModel("e3", "p1", 3L, "ITEM", "item1"),
                    PageElementModel("e4", "p1", 4L, "ITEM", "item1"),
                )

            // With layoutHint = "2, 2", it should produce: e1, e2, LINE_BREAK, e3, e4
            val layouted = engine.applyAutoLayout(pageSet, elements, layoutHint = "2, 2")

            assertEquals(5, layouted.size)
            assertEquals("e1", layouted[0].id)
            assertEquals("e2", layouted[1].id)
            assertEquals(PageElementType.LINE_BREAK, layouted[2].elementType)
            assertEquals("e3", layouted[3].id)
            assertEquals("e4", layouted[4].id)
        }

    @Test
    fun testDefaultLayoutHintUsedWhenPageHintNull() =
        runTest {
            setupData()

            val pageSet =
                PageSetModel(
                    id = "album1",
                    name = "Test Page Set",
                    templateFilename = null,
                    pageWidth = 210.0,
                    pageHeight = 297.0,
                    topMargin = 20.0,
                    bottomMargin = 20.0,
                    leftMargin = 20.0,
                    rightMargin = 20.0,
                    horizontalSpacing = 5.0,
                    verticalSpacing = 5.0,
                    mountBorderSize = 2.0,
                    defaultLayoutHint = "2, 2",
                )

            val elements =
                listOf(
                    PageElementModel("e1", "p1", 1L, "ITEM", "item1"),
                    PageElementModel("e2", "p1", 2L, "ITEM", "item1"),
                    PageElementModel("e3", "p1", 3L, "ITEM", "item1"),
                    PageElementModel("e4", "p1", 4L, "ITEM", "item1"),
                )

            val layouted = engine.applyAutoLayout(pageSet, elements, layoutHint = null)

            assertEquals(5, layouted.size)
            assertEquals("e1", layouted[0].id)
            assertEquals("e2", layouted[1].id)
            assertEquals(PageElementType.LINE_BREAK, layouted[2].elementType)
            assertEquals("e3", layouted[3].id)
            assertEquals("e4", layouted[4].id)
        }

    @Test
    fun testLayoutHintCannotOverflowPhysicalPageWidth() =
        runTest {
            setupData()

            val pageSet =
                PageSetModel(
                    id = "album1",
                    name = "Test Page Set",
                    templateFilename = null,
                    pageWidth = 210.0,
                    pageHeight = 297.0,
                    topMargin = 20.0,
                    bottomMargin = 20.0,
                    leftMargin = 20.0,
                    rightMargin = 20.0,
                    horizontalSpacing = 5.0,
                    verticalSpacing = 5.0,
                    mountBorderSize = 2.0,
                )

            // item2 is 64mm wide (with mount). Usable width is 170mm.
            // 2 items = 64 + 5 + 64 = 133mm.
            // 3 items = 133 + 5 + 64 = 202mm > 170mm.
            // Max that physically fits is 2.
            val elements =
                listOf(
                    PageElementModel("e1", "p1", 1L, "ITEM", "item2"),
                    PageElementModel("e2", "p1", 2L, "ITEM", "item2"),
                    PageElementModel("e3", "p1", 3L, "ITEM", "item2"),
                )

            // Hint requests 5 in row 1, but physical margins force wrap after 2
            val layouted = engine.applyAutoLayout(pageSet, elements, layoutHint = "5")

            assertEquals(4, layouted.size)
            assertEquals("e1", layouted[0].id)
            assertEquals("e2", layouted[1].id)
            assertEquals(PageElementType.LINE_BREAK, layouted[2].elementType)
            assertEquals("e3", layouted[3].id)
        }

    @Test
    fun testPlanMultiPagePopulation_singlePageWhenItemsFit() =
        runTest {
            setupData()
            val pageSet =
                PageSetModel(
                    id = "album1",
                    name = "Test Album",
                    pageWidth = 210.0,
                    pageHeight = 297.0,
                    topMargin = 20.0,
                    bottomMargin = 20.0,
                    leftMargin = 20.0,
                    rightMargin = 20.0,
                    horizontalSpacing = 5.0,
                    verticalSpacing = 5.0,
                )
            val startPage = PageModel(id = "p1", pageSetId = "album1", sequence = 1, name = "Page 1")
            val elements = (1..4).map { PageElementModel("e$it", "p1", it.toLong(), "ITEM", "item1") }

            val plans = engine.planMultiPagePopulation(pageSet, startPage, listOf(startPage), elements, layoutHint = "4")

            assertEquals(1, plans.size)
            assertEquals("p1", plans[0].page.id)
            assertEquals(false, plans[0].isNewPage)
            assertEquals(4, plans[0].itemCount)
        }

    @Test
    fun testPlanMultiPagePopulation_splitsAcrossPagesWhenItemsExceedHeight() =
        runTest {
            setupData()
            // Make page height short (e.g. 100mm, with 20mm top & bottom margin = 60mm usable content height)
            // Each row of item1 is 40mm + 4mm mount + 6mm caption = 50mm.
            // Row 1 takes 50mm. Row 2 would take 50mm + 5mm gap = 55mm (total 105mm > 60mm usable).
            // So only 1 row can fit per page!
            val pageSet =
                PageSetModel(
                    id = "album_short",
                    name = "Short Album",
                    pageWidth = 210.0,
                    pageHeight = 100.0,
                    topMargin = 20.0,
                    bottomMargin = 20.0,
                    leftMargin = 20.0,
                    rightMargin = 20.0,
                    horizontalSpacing = 5.0,
                    verticalSpacing = 5.0,
                )
            val startPage = PageModel(id = "p1", pageSetId = "album_short", sequence = 1, name = "Page 1")
            // 4 items with layoutHint = "2" -> 2 rows of 2 items each
            val elements = (1..4).map { PageElementModel("e$it", "p1", it.toLong(), "ITEM", "item1") }

            val plans = engine.planMultiPagePopulation(pageSet, startPage, listOf(startPage), elements, layoutHint = "2")

            // Should be split across 2 pages!
            assertEquals(2, plans.size)
            assertEquals("p1", plans[0].page.id)
            assertEquals(false, plans[0].isNewPage)
            assertEquals(2, plans[0].itemCount)

            assertEquals(2, plans[1].page.sequence)
            assertEquals(true, plans[1].isNewPage)
            assertEquals("Page 2", plans[1].page.name)
            assertEquals(2, plans[1].itemCount)
        }

    @Test
    fun testPlanMultiPagePopulation_reusesExistingSubsequentPage() =
        runTest {
            setupData()
            val pageSet =
                PageSetModel(
                    id = "album_short",
                    name = "Short Album",
                    pageWidth = 210.0,
                    pageHeight = 100.0,
                    topMargin = 20.0,
                    bottomMargin = 20.0,
                    leftMargin = 20.0,
                    rightMargin = 20.0,
                    horizontalSpacing = 5.0,
                    verticalSpacing = 5.0,
                )
            val startPage = PageModel(id = "p1", pageSetId = "album_short", sequence = 1, name = "Page 1")
            val existingPage2 = PageModel(id = "p2", pageSetId = "album_short", sequence = 2, name = "My Page 2")
            val elements = (1..4).map { PageElementModel("e$it", "p1", it.toLong(), "ITEM", "item1") }

            val plans = engine.planMultiPagePopulation(pageSet, startPage, listOf(startPage, existingPage2), elements, layoutHint = "2")

            assertEquals(2, plans.size)
            assertEquals("p1", plans[0].page.id)
            assertEquals(false, plans[0].isNewPage)

            assertEquals("p2", plans[1].page.id)
            assertEquals(false, plans[1].isNewPage)
            assertEquals("My Page 2", plans[1].page.name)
            assertEquals(2, plans[1].itemCount)
        }

    @Test
    fun testCreateContinuationPage_inheritsLayoutAndContextProperties_withOptionBContinuationTitle() {
        val original =
            PageModel(
                id = "p1",
                pageSetId = "set1",
                sequence = 1L,
                name = "Page 1",
                setId = "set_definitives",
                filterId = "filter_all",
                datasetId = "dataset_1",
                templateFilename = "custom.omnix",
                rowSpacing = 8.0,
                colSpacing = 6.0,
                fontFamily = "Times",
                fontSize = 12.0,
                itemFontFamily = "HN",
                itemFontSize = 9.0,
                pageWidth = 220.0,
                pageHeight = 290.0,
                title = "1940 Definitives",
                titleFontFamily = "TB",
                titleFontSize = 22.0,
                header = "British Empire",
                subtitle = "KGVI Issue",
                sectionTitle = "High Values",
                sectionIntro = "Detailed introduction for the definitive series...",
                sectionSummary = "End of definitive series summary",
                footnote = "Printed on watermarked paper",
                pageFooter = "Page 1 of Definitive Study",
                searchQuery = "KGVI",
                sortQuery = "year ASC",
                layoutHint = "3",
                showCatalogCode = false,
                showIssueYear = true,
            )

        val continuation = original.createContinuationPage(2L)

        // Verifying inherited layout and context properties
        assertEquals("set1", continuation.pageSetId)
        assertEquals(2L, continuation.sequence)
        assertEquals("Page 2", continuation.name)
        assertEquals("set_definitives", continuation.setId)
        assertEquals("filter_all", continuation.filterId)
        assertEquals("dataset_1", continuation.datasetId)
        assertEquals("custom.omnix", continuation.templateFilename)
        assertEquals(8.0, continuation.rowSpacing)
        assertEquals(6.0, continuation.colSpacing)
        assertEquals("Times", continuation.fontFamily)
        assertEquals(12.0, continuation.fontSize)
        assertEquals("HN", continuation.itemFontFamily)
        assertEquals(9.0, continuation.itemFontSize)
        assertEquals(220.0, continuation.pageWidth)
        assertEquals(290.0, continuation.pageHeight)
        assertEquals("TB", continuation.titleFontFamily)
        assertEquals(22.0, continuation.titleFontSize)
        assertEquals("British Empire", continuation.header)
        assertEquals("KGVI Issue", continuation.subtitle)
        assertEquals("High Values (continued)", continuation.sectionTitle)
        assertEquals("Printed on watermarked paper", continuation.footnote)
        assertEquals("Page 1 of Definitive Study", continuation.pageFooter)
        assertEquals("KGVI", continuation.searchQuery)
        assertEquals("year ASC", continuation.sortQuery)
        assertEquals("3", continuation.layoutHint)
        assertEquals(false, continuation.showCatalogCode)
        assertEquals(true, continuation.showIssueYear)

        // Option B: title and sectionTitle have continuation suffix
        assertEquals("1940 Definitives (continued)", continuation.title)
        assertEquals("High Values (continued)", continuation.sectionTitle)

        // Section intro & summary should be cleared on raw continuation page creation
        assertEquals(null, continuation.sectionIntro)
        assertEquals(null, continuation.sectionSummary)

        // Repeating continuation does not duplicate (continued) suffix
        val page3 = continuation.createContinuationPage(3L)
        assertEquals("1940 Definitives (continued)", page3.title)
        assertEquals("High Values (continued)", page3.sectionTitle)
    }

    @Test
    fun testPlanMultiPagePopulation_continuationPageInheritsPropertiesFromStartPage() =
        runTest {
            setupData()
            val pageSet =
                PageSetModel(
                    id = "album_short",
                    name = "Short Album",
                    pageWidth = 210.0,
                    pageHeight = 100.0,
                    topMargin = 20.0,
                    bottomMargin = 20.0,
                    leftMargin = 20.0,
                    rightMargin = 20.0,
                    horizontalSpacing = 5.0,
                    verticalSpacing = 5.0,
                )
            val startPage =
                PageModel(
                    id = "p1",
                    pageSetId = "album_short",
                    sequence = 1,
                    name = "Page 1",
                    setId = "set_stamps",
                    title = "Commemoratives",
                    sectionTitle = "Flora",
                    header = "Album Header",
                    fontFamily = "Times",
                    showCatalogCode = false,
                )
            val elements = (1..4).map { PageElementModel("e$it", "p1", it.toLong(), "ITEM", "item1") }

            val plans = engine.planMultiPagePopulation(pageSet, startPage, listOf(startPage), elements, layoutHint = "2")

            assertEquals(2, plans.size)
            val newPage = plans[1].page
            assertEquals(true, plans[1].isNewPage)
            assertEquals("Commemoratives (continued)", newPage.title)
            assertEquals("Flora (continued)", newPage.sectionTitle)
            assertEquals("set_stamps", newPage.setId)
            assertEquals("Album Header", newPage.header)
            assertEquals("Times", newPage.fontFamily)
            assertEquals(false, newPage.showCatalogCode)
        }

    @Test
    fun testPlanMultiPagePopulation_transfersSectionSummaryToFinalContinuationPage() =
        runTest {
            setupData()
            val pageSet =
                PageSetModel(
                    id = "album_summary",
                    name = "Album Summary Test",
                    pageWidth = 210.0,
                    pageHeight = 100.0,
                    topMargin = 20.0,
                    bottomMargin = 20.0,
                    leftMargin = 20.0,
                    rightMargin = 20.0,
                    horizontalSpacing = 5.0,
                    verticalSpacing = 5.0,
                )
            val startPage =
                PageModel(
                    id = "p1",
                    pageSetId = "album_summary",
                    sequence = 1,
                    name = "Page 1",
                    title = "Definitives",
                    sectionTitle = "Machins",
                    sectionIntro = "Intro on page 1",
                    sectionSummary = "Detailed technical specs at end of set",
                    sectionSummarySpacing = 4.0,
                )
            val elements = (1..6).map { PageElementModel("e$it", "p1", it.toLong(), "ITEM", "item1") }

            val plans = engine.planMultiPagePopulation(pageSet, startPage, listOf(startPage), elements, layoutHint = "2")

            // Multi-page overflow should create 2 or more plans
            assertEquals(true, plans.size >= 2)

            // Page 1 keeps sectionIntro, but clears sectionSummary
            val page1 = plans.first().page
            assertEquals("Intro on page 1", page1.sectionIntro)
            assertEquals(null, page1.sectionSummary)
            assertEquals(null, page1.sectionSummarySpacing)

            // Final page inherits sectionTitle with (continued), has NO sectionIntro, but HAS sectionSummary!
            val finalPage = plans.last().page
            assertEquals("Machins (continued)", finalPage.sectionTitle)
            assertEquals("Definitives (continued)", finalPage.title)
            assertEquals(null, finalPage.sectionIntro)
            assertEquals("Detailed technical specs at end of set", finalPage.sectionSummary)
            assertEquals(4.0, finalPage.sectionSummarySpacing)
        }

    @Test
    fun testPartitionGroupedBySizeInterleavedStrictSequential() =
        runTest {
            setupData()

            val pageSet =
                PageSetModel(
                    id = "album_size",
                    name = "Album Size",
                    pageWidth = 210.0,
                    pageHeight = 297.0,
                    topMargin = 20.0,
                    bottomMargin = 20.0,
                    leftMargin = 20.0,
                    rightMargin = 20.0,
                    horizontalSpacing = 5.0,
                    verticalSpacing = 5.0,
                    mountBorderSize = 2.0,
                )

            // Interleaved item1 (30x40) and item2 (60x40)
            val elements =
                listOf(
                    PageElementModel("e1", "p1", 1L, "ITEM", "item1"),
                    PageElementModel("e2", "p1", 2L, "ITEM", "item2"),
                    PageElementModel("e3", "p1", 3L, "ITEM", "item1"),
                    PageElementModel("e4", "p1", 4L, "ITEM", "item2"),
                    PageElementModel("e5", "p1", 5L, "ITEM", "item1"),
                )

            // With groupBySize = true (strict sequential): each size alternation starts a new row.
            // Items are NEVER reordered across sizes!
            val rows = engine.partitionIntoRows(pageSet, elements, groupBySize = true)
            assertEquals(5, rows.size)
            assertEquals(listOf("e1"), rows[0].map { it.id })
            assertEquals(listOf("e2"), rows[1].map { it.id })
            assertEquals(listOf("e3"), rows[2].map { it.id })
            assertEquals(listOf("e4"), rows[3].map { it.id })
            assertEquals(listOf("e5"), rows[4].map { it.id })
        }

    @Test
    fun testPartitionGroupedBySizeWithMaxCap() =
        runTest {
            setupData()

            val pageSet =
                PageSetModel(
                    id = "album_size",
                    name = "Album Size",
                    pageWidth = 210.0,
                    pageHeight = 297.0,
                    topMargin = 20.0,
                    bottomMargin = 20.0,
                    leftMargin = 20.0,
                    rightMargin = 20.0,
                    horizontalSpacing = 5.0,
                    verticalSpacing = 5.0,
                    mountBorderSize = 2.0,
                )

            // Contiguous sequence: 3 x item1 (30x40) then 2 x item2 (60x40)
            val elements =
                listOf(
                    PageElementModel("e1", "p1", 1L, "ITEM", "item1"),
                    PageElementModel("e2", "p1", 2L, "ITEM", "item1"),
                    PageElementModel("e3", "p1", 3L, "ITEM", "item1"),
                    PageElementModel("e4", "p1", 4L, "ITEM", "item2"),
                    PageElementModel("e5", "p1", 5L, "ITEM", "item2"),
                )

            // With groupBySize = true, but no max cap -> 2 rows (one for 30x40, one for 60x40)
            val rows = engine.partitionIntoRows(pageSet, elements, groupBySize = true)
            assertEquals(2, rows.size)
            assertEquals(listOf("e1", "e2", "e3"), rows[0].map { it.id })
            assertEquals(listOf("e4", "e5"), rows[1].map { it.id })

            // With groupBySize = true and layoutHint = "max: 2"
            // The first run of 3 items is capped at 2 -> split into [2, 1]
            // The second run of 2 items is capped at 2 -> [2]
            val rowsCapped = engine.partitionIntoRows(pageSet, elements, layoutHint = "max: 2", groupBySize = true)
            assertEquals(3, rowsCapped.size)
            assertEquals(listOf("e1", "e2"), rowsCapped[0].map { it.id })
            assertEquals(listOf("e3"), rowsCapped[1].map { it.id })
            assertEquals(listOf("e4", "e5"), rowsCapped[2].map { it.id })

            // Mixed list fitting on one physical row: 2 x item1 (34mm each) + 1 x item2 (64mm) = 142mm <= 170mm
            val mixedElements = listOf(elements[0], elements[1], elements[3])

            // With groupBySize = false and layoutHint = "max: 4":
            // Both sizes are placed on the same row because total width <= 170mm and count <= 4
            val rowsUnconstrained = engine.partitionIntoRows(pageSet, mixedElements, layoutHint = "max: 4", groupBySize = false)
            assertEquals(1, rowsUnconstrained.size)
            assertEquals(listOf("e1", "e2", "e4"), rowsUnconstrained[0].map { it.id })

            // With groupBySize = true and layoutHint = "max: 4":
            // Starts a new row when size changes even if max count (4) has not been reached!
            val rowsGrouped = engine.partitionIntoRows(pageSet, mixedElements, layoutHint = "max: 4", groupBySize = true)
            assertEquals(2, rowsGrouped.size)
            assertEquals(listOf("e1", "e2"), rowsGrouped[0].map { it.id })
            assertEquals(listOf("e4"), rowsGrouped[1].map { it.id })
        }
}

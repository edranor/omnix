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

package org.edranor.omnix.feature.reports.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.reports.domain.PageElementAlignment
import org.edranor.omnix.feature.reports.domain.PageElementModel
import org.edranor.omnix.feature.reports.domain.PageElementType
import org.edranor.omnix.feature.reports.domain.PageModel
import org.edranor.omnix.feature.reports.domain.PageSetModel
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PageSetRepositoryTest {
    private lateinit var database: OmnixDatabase
    private lateinit var repository: PageSetRepository

    @Before
    fun setup() {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        OmnixDatabase.Schema.create(driver)
        database = OmnixDatabase(driver)

        val testDispatcher = UnconfinedTestDispatcher()
        repository = PageSetRepository(database, testDispatcher)
    }

    @Test
    fun testInsertAndGetPageSet() =
        runTest {
            val pageSet =
                PageSetModel(
                    id = "pageset_1",
                    name = "Test Page Set",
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
                    defaultHeader = "Test Page Set",
                    defaultSubHeader = null,
                    defaultFooter = null,
                    header = "My Custom Album Header",
                    headerFont = "HB",
                    headerFontSize = 28.0,
                    countryId = "cnt_uk",
                    sectionId = "sec_commem",
                )

            repository.insertPageSet(pageSet)

            val pageSets = repository.getAllPageSets()
            assertEquals(1, pageSets.size)

            val retrievedPageSet = repository.getPageSetById("pageset_1")
            assertNotNull(retrievedPageSet)
            assertEquals("Test Page Set", retrievedPageSet.name)
            assertEquals("cnt_uk", retrievedPageSet.countryId)
            assertEquals("sec_commem", retrievedPageSet.sectionId)
            assertEquals(215.9, retrievedPageSet.pageWidth)
            assertEquals("My Custom Album Header", retrievedPageSet.header)
            assertEquals("HB", retrievedPageSet.headerFont)
            assertEquals(28.0, retrievedPageSet.headerFontSize)

            // Test updatePageSet
            val updated =
                retrievedPageSet.copy(
                    header = "Updated Header",
                    headerFont = "TR",
                    headerFontSize = 18.0,
                    countryId = "cnt_ca",
                    sectionId = "sec_airmail",
                )
            repository.updatePageSet(updated)

            val reloaded = repository.getPageSetById("pageset_1")
            assertNotNull(reloaded)
            assertEquals("Updated Header", reloaded.header)
            assertEquals("TR", reloaded.headerFont)
            assertEquals(18.0, reloaded.headerFontSize)
            assertEquals("cnt_ca", reloaded.countryId)
            assertEquals("sec_airmail", reloaded.sectionId)

            // Test clearing header, country, and section via copy
            val cleared = updated.copy(header = null, countryId = null, sectionId = null)
            assertNull(cleared.header)
            assertNull(cleared.countryId)
            assertNull(cleared.sectionId)
            repository.updatePageSet(cleared)

            val reloadedCleared = repository.getPageSetById("pageset_1")
            assertNotNull(reloadedCleared)
            assertNull(reloadedCleared.header)
            assertNull(reloadedCleared.countryId)
            assertNull(reloadedCleared.sectionId)
        }

    @Test
    fun testDeletePageSet() =
        runTest {
            val pageSet =
                PageSetModel(
                    id = "pageset_2",
                    name = "Delete Me",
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
                    defaultHeader = "Delete Me",
                    defaultSubHeader = null,
                    defaultFooter = null,
                )

            repository.insertPageSet(pageSet)
            assertEquals(1, repository.getAllPageSets().size)

            repository.deletePageSet("pageset_2")
            assertTrue(repository.getAllPageSets().isEmpty())
        }

    @Test
    fun testGetElementsForPageEnriched() =
        runTest {
            val pageSet =
                PageSetModel(
                    id = "pageset_repo_1",
                    name = "Repo Page Set",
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
            repository.insertPageSet(pageSet)

            val page =
                PageModel(
                    id = "page_repo_1",
                    pageSetId = "pageset_repo_1",
                    sequence = 1L,
                    name = "Page 1",
                    datasetId = null,
                    templateFilename = null,
                )
            repository.insertPage(page)

            val cQueries = database.collectiblesQueries
            cQueries.insertCategory("cat_repo", "coins", "Coins", "[]", "[]", null)
            cQueries.insertCountry("cnt_us", "United States", "USA", "USA")
            cQueries.insertReferenceItem(
                id = "ref_repo_1",
                category_id = "cat_repo",
                country_id = "cnt_us",
                title = "Morgan Dollar 1881-S",
                issue_year = 1881L,
                issue_date = "1881-01-01",
                issue_date_num = 18810101L,
                face_value = "$1",
                face_value_num = 1.0,
                denomination_id = null,
                data_source_id = null,
                data_source_item_id = null,
                details = "{}",
            )
            cQueries.insertImageBlob("hash_morgan", byteArrayOf(9, 8, 7))
            cQueries.insertReferenceItemImage(
                id = "img_morgan",
                reference_item_id = "ref_repo_1",
                image_hash = "hash_morgan",
                original_filename = "morgan.png",
                caption = null,
                is_primary = 1L,
                is_alt_image = 0L,
                sort_order = 0L,
            )

            val element1 =
                PageElementModel(
                    id = "elem_repo_1",
                    pageId = "page_repo_1",
                    sequence = 1L,
                    elementType = "ITEM",
                    referenceItemId = "ref_repo_1",
                    width = 45.0,
                    textContent = null,
                    textAlignment = null,
                    hPosition = 15.0,
                    vPosition = 25.0,
                )
            val element2 =
                PageElementModel(
                    id = "elem_repo_2",
                    pageId = "page_repo_1",
                    sequence = 2L,
                    elementType = "TEXT",
                    referenceItemId = null,
                    width = 80.0,
                    textContent = "Silver Dollars Section",
                    textAlignment = "LEFT",
                    hPosition = 15.0,
                    vPosition = 10.0,
                )
            val element3 =
                PageElementModel(
                    id = "elem_repo_3",
                    pageId = "page_repo_1",
                    sequence = 3L,
                    elementType = "ITEM",
                    referenceItemId = "ref_repo_1",
                    width = 45.0,
                    textContent = null,
                    textAlignment = null,
                    hPosition = 65.0,
                    vPosition = 25.0,
                )

            repository.savePageElements("page_repo_1", listOf(element1, element2, element3))

            // Save an element to another page to verify isolation
            repository.insertPage(
                PageModel(
                    id = "page_repo_2",
                    pageSetId = "pageset_repo_1",
                    sequence = 2L,
                    name = "Page 2",
                    datasetId = null,
                    templateFilename = null,
                ),
            )
            repository.savePageElements(
                "page_repo_2",
                listOf(
                    PageElementModel(
                        id = "elem_other_page",
                        pageId = "page_repo_2",
                        sequence = 1L,
                        elementType = "TEXT",
                        referenceItemId = null,
                        width = 50.0,
                        textContent = "Other Page",
                        textAlignment = "CENTER",
                        hPosition = 0.0,
                        vPosition = 0.0,
                    ),
                ),
            )

            val loadedElements = repository.getElementsForPage("page_repo_1")
            assertEquals(3, loadedElements.size)

            val loaded1 = loadedElements[0]
            assertEquals("elem_repo_1", loaded1.id)
            assertEquals("Morgan Dollar 1881-S", loaded1.referenceTitle)
            assertEquals(1881L, loaded1.referenceYear)
            assertEquals("1881-01-01", loaded1.referenceDate)
            assertEquals("$1", loaded1.referenceFaceValue)
            assertEquals("United States", loaded1.referenceCountryName)
            assertEquals("db://image/img_morgan", loaded1.referenceImagePath)

            val loaded2 = loadedElements[1]
            assertEquals("elem_repo_2", loaded2.id)
            assertEquals("Silver Dollars Section", loaded2.textContent)
            assertNull(loaded2.referenceTitle)

            val loaded3 = loadedElements[2]
            assertEquals("elem_repo_3", loaded3.id)
            assertEquals("Morgan Dollar 1881-S", loaded3.referenceTitle)
            assertEquals(1881L, loaded3.referenceYear)
            assertEquals("1881-01-01", loaded3.referenceDate)
            assertEquals("$1", loaded3.referenceFaceValue)
            assertEquals("United States", loaded3.referenceCountryName)
            assertEquals("db://image/img_morgan", loaded3.referenceImagePath)

            val loadedPage2 = repository.getElementsForPage("page_repo_2")
            assertEquals(1, loadedPage2.size)
            assertEquals("elem_other_page", loadedPage2[0].id)
        }

    @Test
    fun testInsertAndUpdatePageWithDimensions() =
        runTest {
            val pageSet =
                PageSetModel(
                    id = "ps_dim",
                    name = "Dim Album",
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
            repository.insertPageSet(pageSet)

            val page =
                PageModel(
                    id = "page_dim_1",
                    pageSetId = "ps_dim",
                    sequence = 1L,
                    name = "Page 1 Custom Size",
                    datasetId = null,
                    templateFilename = null,
                    pageWidth = 210.0,
                    pageHeight = 297.0,
                )
            repository.insertPage(page)

            var pages = repository.getPagesForPageSet("ps_dim")
            assertEquals(1, pages.size)
            assertEquals(210.0, pages[0].pageWidth)
            assertEquals(297.0, pages[0].pageHeight)

            val updatedPage =
                page.copy(
                    pageWidth = 254.0,
                    pageHeight = 292.0,
                )
            repository.updatePage(updatedPage)

            pages = repository.getPagesForPageSet("ps_dim")
            assertEquals(1, pages.size)
            assertEquals(254.0, pages[0].pageWidth)
            assertEquals(292.0, pages[0].pageHeight)
        }

    @Test
    fun testPageSpacingPersistence() =
        runTest {
            val pageSet =
                PageSetModel(
                    id = "ps_spacing",
                    name = "Spacing Test Set",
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
            repository.insertPageSet(pageSet)

            val page =
                PageModel(
                    id = "page_space_1",
                    pageSetId = "ps_spacing",
                    sequence = 1L,
                    name = "Page 1 Spacing",
                    datasetId = null,
                    templateFilename = null,
                    rowSpacing = 8.0,
                    colSpacing = 6.0,
                )
            repository.insertPage(page)

            var pages = repository.getPagesForPageSet("ps_spacing")
            assertEquals(1, pages.size)
            assertEquals(8.0, pages[0].rowSpacing)
            assertEquals(6.0, pages[0].colSpacing)

            val updatedPage =
                page.copy(
                    rowSpacing = null,
                    colSpacing = 10.0,
                )
            repository.updatePage(updatedPage)

            pages = repository.getPagesForPageSet("ps_spacing")
            assertEquals(1, pages.size)
            assertNull(pages[0].rowSpacing)
            assertEquals(10.0, pages[0].colSpacing)
        }

    @Test
    fun testPageTemplateFilenamePersistence() =
        runTest {
            val pageSet =
                PageSetModel(
                    id = "ps_tpl_test",
                    name = "Page Set Tpl",
                    templateFilename = "global.jinja",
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
            repository.insertPageSet(pageSet)

            val page =
                PageModel(
                    id = "p_tpl_1",
                    pageSetId = "ps_tpl_test",
                    sequence = 1L,
                    name = "Page 1",
                    datasetId = null,
                    templateFilename = "special_override.jinja",
                )
            repository.insertPage(page)

            var pages = repository.getPagesForPageSet("ps_tpl_test")
            assertEquals("special_override.jinja", pages[0].templateFilename)

            repository.updatePage(page.copy(templateFilename = null))
            pages = repository.getPagesForPageSet("ps_tpl_test")
            assertNull(pages[0].templateFilename)
        }

    @Test
    fun testPageSetAndPageUniquenessConstraints() =
        runTest {
            val pageSet1 =
                PageSetModel(
                    id = "ps_uniq_1",
                    name = "Unique Page Set",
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
            repository.insertPageSet(pageSet1)

            // Duplicate page set name should fail constraint
            val pageSet2 = pageSet1.copy(id = "ps_uniq_2")
            kotlin.test.assertFails {
                repository.insertPageSet(pageSet2)
            }

            // Empty page set name should fail constraint
            val emptyNamePageSet = pageSet1.copy(id = "ps_uniq_3", name = "   ")
            kotlin.test.assertFails {
                repository.insertPageSet(emptyNamePageSet)
            }

            val page1 =
                PageModel(
                    id = "page_seq_1",
                    pageSetId = "ps_uniq_1",
                    sequence = 1L,
                    name = "Page 1",
                    datasetId = null,
                    templateFilename = null,
                    pageWidth = 215.9,
                    pageHeight = 279.4,
                )
            repository.insertPage(page1)

            // Duplicate sequence in the same page set should fail constraint
            val page2SameSeq = page1.copy(id = "page_seq_2", name = "Page 2 Conflict")
            kotlin.test.assertFails {
                repository.insertPage(page2SameSeq)
            }

            val element1 =
                PageElementModel(
                    id = "elem_seq_1",
                    pageId = "page_seq_1",
                    sequence = 1L,
                    elementType = PageElementType.TEXT,
                    textContent = "Header",
                )
            repository.insertElement(element1)

            // Duplicate sequence in the same page should fail constraint
            val element2SameSeq = element1.copy(id = "elem_seq_2", textContent = "Another")
            kotlin.test.assertFails {
                repository.insertElement(element2SameSeq)
            }
        }

    @Test
    fun testInsertAndRetrieveParagraphElement() =
        runTest {
            val pageSet =
                PageSetModel(
                    id = "ps_para_repo",
                    name = "Para Set",
                    header = "Header",
                    templateFilename = null,
                )
            repository.insertPageSet(pageSet)

            val page =
                PageModel(
                    id = "page_para_repo",
                    pageSetId = "ps_para_repo",
                    sequence = 1L,
                    name = "Page 1",
                )
            repository.insertPage(page)

            val paragraphElement =
                PageElementModel(
                    id = "elem_para_repo",
                    pageId = "page_para_repo",
                    sequence = 1L,
                    elementType = PageElementType.PARAGRAPH,
                    textContent = "Historical narrative of definitives issue.",
                    textAlignment = PageElementAlignment.JUSTIFY,
                    fontFamily = "TN",
                    fontSize = 11.0,
                    width = 6.0,
                    height = 15.0,
                    hPosition = 8.0,
                )
            repository.insertElement(paragraphElement)

            val loaded = repository.getElementsForPage("page_para_repo")
            assertEquals(1, loaded.size)
            val elem = loaded.first()
            assertEquals("elem_para_repo", elem.id)
            assertEquals(PageElementType.PARAGRAPH, elem.elementType)
            assertEquals("Historical narrative of definitives issue.", elem.textContent)
            assertEquals(PageElementAlignment.JUSTIFY, elem.textAlignment)
            assertEquals("TN", elem.fontFamily)
            assertEquals(11.0, elem.fontSize)
            assertEquals(6.0, elem.width)
            assertEquals(15.0, elem.height)
            assertEquals(8.0, elem.hPosition)

            // Update element
            val updated =
                elem.copy(
                    width = 10.0,
                    hPosition = 12.0,
                    height = 20.0,
                    textAlignment = PageElementAlignment.CENTER,
                )
            repository.updateElement(updated)

            val reloaded = repository.getElementsForPage("page_para_repo").first()
            assertEquals(10.0, reloaded.width)
            assertEquals(12.0, reloaded.hPosition)
            assertEquals(20.0, reloaded.height)
            assertEquals(PageElementAlignment.CENTER, reloaded.textAlignment)
            assertEquals(PageElementType.PARAGRAPH, reloaded.elementType)
        }

    @Test
    fun testInsertAndRetrieveImageElement() =
        runTest {
            val pageSet =
                PageSetModel(
                    id = "ps_img_repo",
                    name = "Image Set",
                    header = "Header",
                    templateFilename = null,
                )
            repository.insertPageSet(pageSet)

            val page =
                PageModel(
                    id = "page_img_repo",
                    pageSetId = "ps_img_repo",
                    sequence = 1L,
                    name = "Page 1",
                )
            repository.insertPage(page)

            val imageElement =
                PageElementModel(
                    id = "elem_img_repo",
                    pageId = "page_img_repo",
                    sequence = 1L,
                    elementType = PageElementType.IMAGE,
                    width = 25.0,
                    height = 25.0,
                    imagePath = "db://image/watermark_99",
                    imageCaption = "Inverted Watermark",
                    showBorder = false,
                )
            repository.insertElement(imageElement)

            val loaded = repository.getElementsForPage("page_img_repo")
            assertEquals(1, loaded.size)
            val elem = loaded.first()
            assertEquals("elem_img_repo", elem.id)
            assertEquals(PageElementType.IMAGE, elem.elementType)
            assertEquals("db://image/watermark_99", elem.imagePath)
            assertEquals("Inverted Watermark", elem.imageCaption)
            assertEquals(false, elem.showBorder)
            assertEquals(25.0, elem.width)
            assertEquals(25.0, elem.height)

            // Update image element (toggle showBorder to true and change caption)
            val updated =
                elem.copy(
                    imageCaption = "Crown Watermark",
                    showBorder = true,
                    width = 30.0,
                    height = 30.0,
                )
            repository.updateElement(updated)

            val reloaded = repository.getElementsForPage("page_img_repo").first()
            assertEquals("Crown Watermark", reloaded.imageCaption)
            assertEquals(true, reloaded.showBorder)
            assertEquals(30.0, reloaded.width)
            assertEquals(30.0, reloaded.height)
        }

    @Test
    fun testPageSetAndPageContentFlowAndSpacingPersistence() =
        runTest {
            val pageSet =
                PageSetModel(
                    id = "pset_content_flow",
                    name = "Philatelic Album",
                    header = "Great Britain",
                    headerAlign = "L",
                    title = "Definitive Issues",
                    subtitle = "King George VI",
                    footnote = "Album-wide footnote",
                    pageFooter = "Page 1 of 10",
                    pageFooterAlign = "R",
                    titleTopOffset = 8.0,
                    titleSpacing = 4.0,
                    subtitleSpacing = 4.5,
                    sectionTitleSpacing = 3.5,
                    sectionIntroSpacing = 7.0,
                    sectionSummarySpacing = 7.5,
                    footnoteBottomOffset = 5.0,
                )
            repository.insertPageSet(pageSet)

            val fetchedPageSet = repository.getPageSetById("pset_content_flow")
            assertNotNull(fetchedPageSet)
            assertEquals("Great Britain", fetchedPageSet.header)
            assertEquals("L", fetchedPageSet.headerAlign)
            assertEquals("Album-wide footnote", fetchedPageSet.footnote)
            assertEquals("Page 1 of 10", fetchedPageSet.pageFooter)
            assertEquals("R", fetchedPageSet.pageFooterAlign)
            assertEquals(8.0, fetchedPageSet.titleTopOffset)
            assertEquals(4.0, fetchedPageSet.titleSpacing)
            assertEquals(4.5, fetchedPageSet.subtitleSpacing)
            assertEquals(3.5, fetchedPageSet.sectionTitleSpacing)
            assertEquals(7.0, fetchedPageSet.sectionIntroSpacing)
            assertEquals(7.5, fetchedPageSet.sectionSummarySpacing)
            assertEquals(5.0, fetchedPageSet.footnoteBottomOffset)

            val page =
                PageModel(
                    id = "page_content_flow",
                    pageSetId = "pset_content_flow",
                    sequence = 1L,
                    name = "1937 Issue",
                    sectionTitle = "Dark Colours",
                    sectionIntro = "Following the accession...",
                    sectionSummary = "Printed in photogravure...",
                    footnote = "Continued on page 2",
                    pageFooter = "Custom footer",
                    titleTopOffset = 9.0,
                    titleSpacing = 4.2,
                    subtitleSpacing = 4.8,
                    sectionTitleSpacing = 3.8,
                    sectionIntroSpacing = 8.0,
                    sectionSummarySpacing = 8.5,
                    footnoteBottomOffset = 6.0,
                )
            repository.insertPage(page)

            val fetchedPages = repository.getPagesForPageSet("pset_content_flow")
            assertEquals(1, fetchedPages.size)
            val p = fetchedPages.first()
            assertEquals("Dark Colours", p.sectionTitle)
            assertEquals("Following the accession...", p.sectionIntro)
            assertEquals("Printed in photogravure...", p.sectionSummary)
            assertEquals("Continued on page 2", p.footnote)
            assertEquals("Custom footer", p.pageFooter)
            assertEquals(9.0, p.titleTopOffset)
            assertEquals(4.2, p.titleSpacing)
            assertEquals(4.8, p.subtitleSpacing)
            assertEquals(3.8, p.sectionTitleSpacing)
            assertEquals(8.0, p.sectionIntroSpacing)
            assertEquals(8.5, p.sectionSummarySpacing)
            assertEquals(6.0, p.footnoteBottomOffset)

            // Update page overrides
            val updatedPage =
                p.copy(
                    sectionIntro = "Updated intro narrative",
                    sectionSummary = "Updated technical summary",
                    footnote = "Updated footnote",
                    titleTopOffset = 10.0,
                    footnoteBottomOffset = 7.0,
                )
            repository.updatePage(updatedPage)

            val reloadedPage = repository.getPagesForPageSet("pset_content_flow").first()
            assertEquals("Updated intro narrative", reloadedPage.sectionIntro)
            assertEquals("Updated technical summary", reloadedPage.sectionSummary)
            assertEquals("Updated footnote", reloadedPage.footnote)
            assertEquals(10.0, reloadedPage.titleTopOffset)
            assertEquals(7.0, reloadedPage.footnoteBottomOffset)
        }
}

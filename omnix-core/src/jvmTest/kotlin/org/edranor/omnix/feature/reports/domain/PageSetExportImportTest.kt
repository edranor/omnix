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
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.exporter.JsonExporter
import org.edranor.omnix.feature.catalog.data.ImageRepository
import org.edranor.omnix.feature.catalog.data.PublishersRepository
import org.edranor.omnix.feature.catalog.data.ReferenceItemsRepository
import org.edranor.omnix.feature.catalog.data.SavedDatasetsRepository
import org.edranor.omnix.feature.catalog.data.VariantsRepository
import org.edranor.omnix.feature.catalog.domain.CatalogReference
import org.edranor.omnix.feature.catalog.domain.CategoryId
import org.edranor.omnix.feature.catalog.domain.CountryId
import org.edranor.omnix.feature.catalog.domain.DataSourceId
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.inventory.domain.CategoryGradingDefaultsManager
import org.edranor.omnix.feature.referencedata.data.CategoriesRepository
import org.edranor.omnix.feature.referencedata.data.CountriesRepository
import org.edranor.omnix.feature.referencedata.data.DataSourcesRepository
import org.edranor.omnix.feature.reports.data.PageSetRepository
import org.edranor.omnix.importer.ColnectVariantNormalizer
import org.edranor.omnix.importer.OmnixJsonImporter
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class PageSetExportImportTest {
    private lateinit var driver: JdbcSqliteDriver
    private lateinit var database: OmnixDatabase
    private lateinit var pageSetRepository: PageSetRepository
    private lateinit var referenceItemsRepository: ReferenceItemsRepository
    private lateinit var categoriesRepository: CategoriesRepository
    private lateinit var countriesRepository: CountriesRepository
    private lateinit var publishersRepository: PublishersRepository
    private lateinit var dataSourcesRepository: DataSourcesRepository
    private lateinit var imageRepository: ImageRepository
    private lateinit var savedDatasetsRepository: SavedDatasetsRepository
    private lateinit var pageSetExporter: PageSetExporter
    private lateinit var pageSetImporter: PageSetImporter
    private lateinit var appEventBus: org.edranor.omnix.core.eventbus.AppEventBus

    @BeforeTest
    fun setup() {
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        OmnixDatabase.Schema.create(driver)
        database = OmnixDatabase(driver)

        val testDispatcher = UnconfinedTestDispatcher()
        pageSetRepository = PageSetRepository(database, testDispatcher)
        categoriesRepository = CategoriesRepository(database, CategoryGradingDefaultsManager(null))
        countriesRepository = CountriesRepository(database)
        publishersRepository = PublishersRepository(database, testDispatcher)
        dataSourcesRepository = DataSourcesRepository(database)
        val variantsRepository = VariantsRepository(database, testDispatcher, normalizer = ColnectVariantNormalizer())
        referenceItemsRepository =
            ReferenceItemsRepository(
                database = database,
                driver = driver,
                dispatcher = testDispatcher,
                variantsRepository = variantsRepository,
                publishersRepository = publishersRepository,
            )
        imageRepository = ImageRepository(database, testDispatcher)
        savedDatasetsRepository = SavedDatasetsRepository(database)

        val jsonExporter =
            JsonExporter(
                categoriesRepository = categoriesRepository,
                countriesRepository = countriesRepository,
                dataSourcesRepository = dataSourcesRepository,
                publishersRepository = publishersRepository,
                databaseSettingsRepository = org.edranor.omnix.data.repository.DatabaseSettingsRepository(database),
                referenceItemsRepository = referenceItemsRepository,
                imageRepository = imageRepository,
            )

        val omnixJsonImporter =
            OmnixJsonImporter(
                categoriesRepository = categoriesRepository,
                countriesRepository = countriesRepository,
                publishersRepository = publishersRepository,
                referenceItemsRepository = referenceItemsRepository,
                dataSourcesRepository = dataSourcesRepository,
                variantsRepository = variantsRepository,
                imageRepository = imageRepository,
                savedDatasetsRepository = savedDatasetsRepository,
            )

        pageSetExporter =
            PageSetExporter(
                pageSetRepository = pageSetRepository,
                referenceItemsRepository = referenceItemsRepository,
                jsonExporter = jsonExporter,
                savedDatasetsRepository = savedDatasetsRepository,
            )

        appEventBus = org.edranor.omnix.core.eventbus.DefaultAppEventBus()
        pageSetImporter =
            PageSetImporter(
                pageSetRepository = pageSetRepository,
                referenceItemsRepository = referenceItemsRepository,
                omnixJsonImporter = omnixJsonImporter,
                savedDatasetsRepository = savedDatasetsRepository,
                imageRepository = imageRepository,
                appEventBus = appEventBus,
            )
    }

    @AfterTest
    fun tearDown() {
        driver.close()
    }

    @Test
    fun testRoundTripLayoutExportAndImport() =
        runTest {
            val pageSet =
                PageSetModel(
                    id = "pageset_roundtrip",
                    name = "Classic France",
                    templateFilename = null,
                    pageWidth = 210.0,
                    pageHeight = 297.0,
                    topMargin = 15.0,
                    bottomMargin = 15.0,
                    leftMargin = 20.0,
                    rightMargin = 20.0,
                    horizontalSpacing = 6.0,
                    verticalSpacing = 8.0,
                    mountBorderSize = 1.5,
                    defaultHeader = "Classic France 1849-1900",
                    defaultSubHeader = "Republic and Empire",
                    defaultFooter = "Page %d",
                    header = "Republic and Empire",
                    title = "Classic France Title Inside Border",
                    titleFont = "TR",
                    titleFontSize = 22.0,
                    headerFont = "HN",
                    headerFontSize = 24.0,
                    mountColor = "#112233",
                )
            pageSetRepository.insertPageSet(pageSet)

            val page =
                PageModel(
                    id = "page_1",
                    pageSetId = pageSet.id,
                    sequence = 1,
                    name = "Ceres Issue",
                    title = "Ceres Issue Page Title Override",
                    titleFontFamily = "HR",
                    titleFontSize = 18.0,
                    datasetId = null,
                    templateFilename = null,
                )
            pageSetRepository.insertPage(page)

            val textElement =
                PageElementModel(
                    id = "elem_txt",
                    pageId = page.id,
                    sequence = 1,
                    elementType = PageElementType.TEXT,
                    textContent = "First Postage Stamps of France",
                    fontFamily = "HN",
                    fontSize = 14.0,
                    hPosition = 100.0,
                    vPosition = 30.0,
                )
            val boxElement =
                PageElementModel(
                    id = "elem_box",
                    pageId = page.id,
                    sequence = 2,
                    elementType = PageElementType.ITEM,
                    width = 25.0,
                    height = 30.0,
                    hPosition = 50.0,
                    vPosition = 60.0,
                    padding = 2.0,
                    showBorder = true,
                )
            pageSetRepository.insertElement(textElement)
            pageSetRepository.insertElement(boxElement)

            // Export to JSON
            val jsonString = pageSetExporter.exportPageSetJson(pageSet.id, includeCatalogItemsAndImages = false)
            assertTrue(jsonString.contains("\"format\": \"OmnixPageSet\""))
            assertTrue(jsonString.contains("\"version\": \"1.0\""))
            assertTrue(jsonString.contains("\"name\": \"Classic France\""))
            assertTrue(jsonString.contains("\"title\": \"Classic France Title Inside Border\""))

            // Parse bundle
            val parsedResult = pageSetImporter.parseBundle(jsonString)
            assertTrue(parsedResult.isSuccess)
            val bundle = parsedResult.getOrThrow()
            assertEquals("OmnixPageSet", bundle.format)
            assertEquals("Classic France", bundle.pageSet.name)
            assertEquals("Classic France Title Inside Border", bundle.pageSet.title)
            assertEquals("TR", bundle.pageSet.titleFont)
            assertEquals(22.0, bundle.pageSet.titleFontSize)
            assertEquals(1, bundle.pages.size)
            assertEquals("Ceres Issue Page Title Override", bundle.pages[0].title)
            assertEquals("HR", bundle.pages[0].titleFontFamily)
            assertEquals(18.0, bundle.pages[0].titleFontSize)
            assertEquals(2, bundle.pages[0].elements.size)
            assertTrue(bundle.embeddedItems.isNullOrEmpty())

            // Delete original page set to test importing clean
            pageSetRepository.deletePageSet(pageSet.id)
            assertEquals(0, pageSetRepository.getAllPageSets().size)

            // Import
            val importResult = pageSetImporter.importPageSet(bundle, importMissingCatalogItems = false)
            assertEquals(0, importResult.errors.size)
            assertEquals(1, importResult.pageCount)

            // Verify imported structure
            val allPageSets = pageSetRepository.getAllPageSets()
            assertEquals(1, allPageSets.size)
            val importedSet = allPageSets[0]
            assertEquals("Classic France", importedSet.name)
            assertEquals("Classic France Title Inside Border", importedSet.title)
            assertEquals("TR", importedSet.titleFont)
            assertEquals(22.0, importedSet.titleFontSize)
            assertEquals(210.0, importedSet.pageWidth)
            assertEquals(297.0, importedSet.pageHeight)
            assertEquals(15.0, importedSet.topMargin)
            assertEquals(15.0, importedSet.bottomMargin)
            assertEquals(20.0, importedSet.leftMargin)
            assertEquals(20.0, importedSet.rightMargin)
            assertEquals(6.0, importedSet.horizontalSpacing)
            assertEquals(8.0, importedSet.verticalSpacing)
            assertEquals(1.5, importedSet.mountBorderSize)
            assertEquals("Classic France 1849-1900", importedSet.defaultHeader)
            assertEquals("Republic and Empire", importedSet.defaultSubHeader)
            assertEquals("Page %d", importedSet.defaultFooter)
            assertEquals("#112233", importedSet.mountColor)

            val pages = pageSetRepository.getPagesForPageSet(importedSet.id)
            assertEquals(1, pages.size)
            assertEquals("Ceres Issue", pages[0].name)
            assertEquals("Ceres Issue Page Title Override", pages[0].title)
            assertEquals("HR", pages[0].titleFontFamily)
            assertEquals(18.0, pages[0].titleFontSize)

            val elements = pageSetRepository.getElementsForPage(pages[0].id)
            assertEquals(2, elements.size)
            assertEquals(PageElementType.TEXT, elements[0].elementType)
            assertEquals("First Postage Stamps of France", elements[0].textContent)
            assertEquals(PageElementType.ITEM, elements[1].elementType)
            assertEquals(25.0, elements[1].width)
            assertEquals(30.0, elements[1].height)
            assertTrue(elements[1].showBorder)
        }

    @Test
    fun testColnectIdResolution() =
        runTest {
            categoriesRepository.ensureCategoryExists("stamps", "Stamps", null)
            dataSourcesRepository.addDataSource("colnect", "Colnect", "colnect")

            // Insert initial item
            val originalItem =
                ReferenceItemModel(
                    id = "item_initial_colnect",
                    categoryId = CategoryId("stamps"),
                    categoryCode = "stamps",
                    categoryName = "Stamps",
                    countryId = null,
                    countryName = "Germany",
                    countryShortName = "DE",
                    title = "Berlin Air Mail",
                    issueYear = 1948L,
                    issueDate = "1948-09-01",
                    issueDateNum = 19480901L,
                    faceValue = "1 DM",
                    faceValueNum = 1.0,
                    denominationId = null,
                    denominationName = null,
                    denominationSymbol = null,
                    denominationDisplayName = null,
                    denominationIsSymbolPrefix = false,
                    dataSourceId = DataSourceId("colnect"),
                    dataSourceItemId = "colnect_berlin_48",
                    catalogCode = null,
                    defaultCatalogName = null,
                    details = mapOf("Size" to "28 x 33 mm"),
                )
            referenceItemsRepository.insertReferenceItem(originalItem)

            // Create page set pointing to item_initial_colnect
            val pageSet =
                PageSetModel(
                    id = "ps_colnect",
                    name = "Post-War Germany",
                    templateFilename = null,
                    pageWidth = 210.0,
                    pageHeight = 297.0,
                    topMargin = 10.0,
                    bottomMargin = 10.0,
                    leftMargin = 10.0,
                    rightMargin = 10.0,
                    horizontalSpacing = 4.0,
                    verticalSpacing = 4.0,
                    mountBorderSize = 1.0,
                    defaultHeader = null,
                    defaultSubHeader = null,
                    defaultFooter = null,
                )
            pageSetRepository.insertPageSet(pageSet)
            val page =
                PageModel(
                    id = "page_colnect",
                    pageSetId = pageSet.id,
                    sequence = 1,
                    name = "Air Mails",
                    datasetId = null,
                    templateFilename = null,
                )
            pageSetRepository.insertPage(page)

            val element =
                PageElementModel(
                    id = "elem_colnect",
                    pageId = page.id,
                    sequence = 1,
                    elementType = PageElementType.ITEM,
                    referenceItemId = originalItem.id,
                    width = 28.0,
                    height = 33.0,
                )
            pageSetRepository.insertElement(element)

            // Export page set
            val json = pageSetExporter.exportPageSetJson(pageSet.id, includeCatalogItemsAndImages = false)
            val bundle = pageSetImporter.parseBundle(json).getOrThrow()

            // Delete page set and change item's database ID to simulate import into different database
            pageSetRepository.deletePageSet(pageSet.id)
            referenceItemsRepository.deleteReferenceItem(originalItem.id)

            val newItemDifferentUid =
                originalItem.copy(
                    id = "item_new_database_uid",
                )
            referenceItemsRepository.insertReferenceItem(newItemDifferentUid)

            // Import bundle
            val importResult = pageSetImporter.importPageSet(bundle, importMissingCatalogItems = false)
            assertEquals(1, importResult.itemsLinkedCount)
            assertEquals(0, importResult.itemsUnlinkedCount)

            val importedPages = pageSetRepository.getPagesForPageSet(importResult.pageSetId)
            val importedElements = pageSetRepository.getElementsForPage(importedPages[0].id)
            assertEquals(1, importedElements.size)
            // Assert it successfully resolved via Tier 2 (Colnect ID) to the new UID!
            assertEquals("item_new_database_uid", importedElements[0].referenceItemId)
        }

    @Test
    fun testCatalogCodeResolution() =
        runTest {
            categoriesRepository.ensureCategoryExists("stamps", "Stamps", null)
            publishersRepository.getOrCreatePublisher("Mi", "Michel")

            val originalItem =
                ReferenceItemModel(
                    id = "item_michel_old",
                    categoryId = CategoryId("stamps"),
                    categoryCode = "stamps",
                    categoryName = "Stamps",
                    countryId = null,
                    countryName = "Austria",
                    countryShortName = "AT",
                    title = "Tyrol Landscape",
                    issueYear = 1960L,
                    issueDate = null,
                    issueDateNum = null,
                    faceValue = "5 S",
                    faceValueNum = 5.0,
                    denominationId = null,
                    denominationName = null,
                    denominationSymbol = null,
                    denominationDisplayName = null,
                    denominationIsSymbolPrefix = false,
                    dataSourceId = null,
                    dataSourceItemId = null,
                    catalogCode = "Mi:AT 1234",
                    defaultCatalogName = "Michel",
                )
            referenceItemsRepository.insertReferenceItem(originalItem)
            referenceItemsRepository.insertPublisherCode(originalItem.id, "Mi", "AT 1234")

            val pageSet =
                PageSetModel(
                    id = "ps_michel",
                    name = "Austria Definitive",
                    templateFilename = null,
                    pageWidth = 210.0,
                    pageHeight = 297.0,
                    topMargin = 10.0,
                    bottomMargin = 10.0,
                    leftMargin = 10.0,
                    rightMargin = 10.0,
                    horizontalSpacing = 4.0,
                    verticalSpacing = 4.0,
                    mountBorderSize = 1.0,
                    defaultHeader = null,
                    defaultSubHeader = null,
                    defaultFooter = null,
                )
            pageSetRepository.insertPageSet(pageSet)
            val page =
                PageModel(
                    id = "page_michel",
                    pageSetId = pageSet.id,
                    sequence = 1,
                    name = "Page 1",
                    datasetId = null,
                    templateFilename = null,
                )
            pageSetRepository.insertPage(page)
            pageSetRepository.insertElement(
                PageElementModel(
                    id = "elem_michel",
                    pageId = page.id,
                    sequence = 1,
                    elementType = PageElementType.ITEM,
                    referenceItemId = originalItem.id,
                    width = 30.0,
                    height = 25.0,
                ),
            )

            // Export
            val bundle = pageSetExporter.exportPageSet(pageSet.id, includeCatalogItemsAndImages = false)

            // Delete original page set and replace item with different UID
            pageSetRepository.deletePageSet(pageSet.id)
            referenceItemsRepository.deleteReferenceItem(originalItem.id)

            val targetItem = originalItem.copy(id = "item_michel_target_uid")
            referenceItemsRepository.insertReferenceItem(targetItem)
            referenceItemsRepository.insertPublisherCode(targetItem.id, "Mi", "AT 1234")

            // Import
            val result = pageSetImporter.importPageSet(bundle, importMissingCatalogItems = false)
            assertEquals(1, result.itemsLinkedCount)

            val importedPages = pageSetRepository.getPagesForPageSet(result.pageSetId)
            val importedElements = pageSetRepository.getElementsForPage(importedPages[0].id)
            // Assert it resolved via Tier 3 (Publisher Code) to target UID!
            assertEquals("item_michel_target_uid", importedElements[0].referenceItemId)
        }

    @Test
    fun testNaturalKeyResolution() =
        runTest {
            categoriesRepository.ensureCategoryExists("coins", "Coins", null)
            countriesRepository.addCountry("Italy", "IT", "Italy")

            val originalItem =
                ReferenceItemModel(
                    id = "coin_natural_old",
                    categoryId = CategoryId("coins"),
                    categoryCode = "coins",
                    categoryName = "Coins",
                    countryId = null,
                    countryName = "Italy",
                    countryShortName = "IT",
                    title = "500 Lire Silver Caravels",
                    issueYear = 1958L,
                    issueDate = null,
                    issueDateNum = null,
                    faceValue = "500 L",
                    faceValueNum = 500.0,
                    denominationId = null,
                    denominationName = null,
                    denominationSymbol = null,
                    denominationDisplayName = null,
                    denominationIsSymbolPrefix = false,
                    dataSourceId = null,
                    dataSourceItemId = null,
                    catalogCode = null,
                    defaultCatalogName = null,
                )
            referenceItemsRepository.insertReferenceItem(originalItem)

            val pageSet =
                PageSetModel(
                    id = "ps_natural",
                    name = "Italian Silver Coins",
                    templateFilename = null,
                    pageWidth = 210.0,
                    pageHeight = 297.0,
                    topMargin = 10.0,
                    bottomMargin = 10.0,
                    leftMargin = 10.0,
                    rightMargin = 10.0,
                    horizontalSpacing = 4.0,
                    verticalSpacing = 4.0,
                    mountBorderSize = 1.0,
                    defaultHeader = null,
                    defaultSubHeader = null,
                    defaultFooter = null,
                )
            pageSetRepository.insertPageSet(pageSet)
            val page =
                PageModel(
                    id = "page_natural",
                    pageSetId = pageSet.id,
                    sequence = 1,
                    name = "Caravels",
                    datasetId = null,
                    templateFilename = null,
                )
            pageSetRepository.insertPage(page)
            pageSetRepository.insertElement(
                PageElementModel(
                    id = "elem_natural",
                    pageId = page.id,
                    sequence = 1,
                    elementType = PageElementType.ITEM,
                    referenceItemId = originalItem.id,
                    width = 29.0,
                    height = 29.0,
                ),
            )

            val bundle = pageSetExporter.exportPageSet(pageSet.id, includeCatalogItemsAndImages = false)

            pageSetRepository.deletePageSet(pageSet.id)
            referenceItemsRepository.deleteReferenceItem(originalItem.id)

            // Insert matching item with different UID (same country, year, title)
            val targetItem = originalItem.copy(id = "coin_natural_new_uid")
            referenceItemsRepository.insertReferenceItem(targetItem)

            val result = pageSetImporter.importPageSet(bundle, importMissingCatalogItems = false)
            assertEquals(1, result.itemsLinkedCount)

            val importedPages = pageSetRepository.getPagesForPageSet(result.pageSetId)
            val importedElements = pageSetRepository.getElementsForPage(importedPages[0].id)
            // Assert Tier 4 natural key match resolved to target UID
            assertEquals("coin_natural_new_uid", importedElements[0].referenceItemId)
        }

    @Test
    fun testNameCollisionResolution() =
        runTest {
            val originalSet =
                PageSetModel(
                    id = "ps_orig",
                    name = "Penny Black Collection",
                    templateFilename = null,
                    pageWidth = 210.0,
                    pageHeight = 297.0,
                    topMargin = 10.0,
                    bottomMargin = 10.0,
                    leftMargin = 10.0,
                    rightMargin = 10.0,
                    horizontalSpacing = 4.0,
                    verticalSpacing = 4.0,
                    mountBorderSize = 1.0,
                    defaultHeader = null,
                    defaultSubHeader = null,
                    defaultFooter = null,
                )
            pageSetRepository.insertPageSet(originalSet)

            val bundle = pageSetExporter.exportPageSet(originalSet.id, includeCatalogItemsAndImages = false)

            // Preview first collision
            val preview1 = pageSetImporter.previewImport(bundle)
            assertEquals("Penny Black Collection (Imported)", preview1.proposedName)

            // Import first copy
            val result1 = pageSetImporter.importPageSet(bundle, importMissingCatalogItems = false)
            assertEquals("Penny Black Collection (Imported)", result1.pageSetName)

            // Preview second collision
            val preview2 = pageSetImporter.previewImport(bundle)
            assertEquals("Penny Black Collection (Imported 2)", preview2.proposedName)

            // Import second copy
            val result2 = pageSetImporter.importPageSet(bundle, importMissingCatalogItems = false)
            assertEquals("Penny Black Collection (Imported 2)", result2.pageSetName)

            // All three should coexist
            val allSets = pageSetRepository.getAllPageSets()
            assertEquals(3, allSets.size)
            assertTrue(allSets.any { it.name == "Penny Black Collection" })
            assertTrue(allSets.any { it.name == "Penny Black Collection (Imported)" })
            assertTrue(allSets.any { it.name == "Penny Black Collection (Imported 2)" })
        }

    @Test
    fun testUnlinkedFallbackBoxPreservation() =
        runTest {
            // Construct a bundle with a locator for an item that is NOT in the database
            val unlinkedLocator =
                PageItemLocator(
                    originalReferenceItemId = "missing_item_999",
                    title = "Mystery Inverted Jenny",
                    issueYear = 1918L,
                    issueDate = "1918-05-10",
                    faceValue = "24c",
                    countryName = "United States",
                    countryCode = "US",
                    categoryName = "Stamps",
                    categoryCode = "stamps",
                )

            val exportElement =
                PageElementExportData(
                    elementType = "ITEM",
                    sequence = 1,
                    width = 24.5,
                    height = 29.5,
                    hPosition = 50.0,
                    vPosition = 80.0,
                    showBorder = true,
                    itemLocator = unlinkedLocator,
                )

            val exportPage =
                PageExportData(
                    sequence = 1,
                    name = "Rarities",
                    elements = listOf(exportElement),
                )

            val bundle =
                PageSetExportBundle(
                    format = "OmnixPageSet",
                    version = "1.0",
                    exportedAt = "2026-09-28T12:00:00Z",
                    pageSet =
                        PageSetExportData(
                            name = "US Rarities",
                            pageWidth = 215.9,
                            pageHeight = 279.4,
                            topMargin = 15.0,
                            bottomMargin = 15.0,
                            leftMargin = 15.0,
                            rightMargin = 15.0,
                            horizontalSpacing = 5.0,
                            verticalSpacing = 5.0,
                            mountBorderSize = 1.0,
                        ),
                    pages = listOf(exportPage),
                    embeddedItems = null,
                )

            val result = pageSetImporter.importPageSet(bundle, importMissingCatalogItems = false)
            assertEquals(1, result.pageCount)
            assertEquals(0, result.itemsLinkedCount)
            assertEquals(1, result.itemsUnlinkedCount)

            val pages = pageSetRepository.getPagesForPageSet(result.pageSetId)
            val elements = pageSetRepository.getElementsForPage(pages[0].id)
            assertEquals(1, elements.size)
            val elem = elements[0]

            // Element must have null referenceItemId (graceful unlinked fallback)
            assertNull(elem.referenceItemId)
            // Dimensions must be preserved exactly
            assertEquals(24.5, elem.width)
            assertEquals(29.5, elem.height)
            assertTrue(elem.showBorder)

            // Check that printable_page_element_view coalesces the fallback metadata!
            assertEquals("Mystery Inverted Jenny", elem.referenceTitle)
            assertEquals(1918L, elem.referenceYear)
            assertEquals("24c", elem.referenceFaceValue)
        }

    @Test
    fun testBundleImportWithEmbeddedItemsAndImages() =
        runTest {
            categoriesRepository.ensureCategoryExists("stamps", "Stamps", null)
            countriesRepository.addCountry("Belgium", "BE", "Belgium")

            val itemWithImage =
                ReferenceItemModel(
                    id = "item_be_1",
                    categoryId = CategoryId("stamps"),
                    categoryCode = "stamps",
                    categoryName = "Stamps",
                    countryId = null,
                    countryName = "Belgium",
                    countryShortName = "BE",
                    title = "Epaulettes 10c",
                    issueYear = 1849L,
                    issueDate = "1849-07-01",
                    issueDateNum = 18490701L,
                    faceValue = "10 c",
                    faceValueNum = 10.0,
                    denominationId = null,
                    denominationName = null,
                    denominationSymbol = null,
                    denominationDisplayName = null,
                    denominationIsSymbolPrefix = false,
                    dataSourceId = null,
                    dataSourceItemId = null,
                    catalogCode = "COB:BE 1",
                    defaultCatalogName = "COB",
                    details = mapOf("Format" to "21 x 25 mm"),
                )
            referenceItemsRepository.insertReferenceItem(itemWithImage)

            // Insert image blob
            val sampleImageBytes = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A) // PNG signature
            imageRepository.insertImage(
                itemId = itemWithImage.id,
                imageData = sampleImageBytes,
                originalFilename = "epaulettes_10c.png",
                caption = "Epaulettes 10c Brown",
                imageId = "img_be_1",
                isPrimary = true,
                isAltImage = 0L,
                sortOrder = 0L,
            )

            val pageSet =
                PageSetModel(
                    id = "ps_bundle",
                    name = "Belgium First Issues",
                    templateFilename = null,
                    pageWidth = 210.0,
                    pageHeight = 297.0,
                    topMargin = 12.0,
                    bottomMargin = 12.0,
                    leftMargin = 12.0,
                    rightMargin = 12.0,
                    horizontalSpacing = 5.0,
                    verticalSpacing = 5.0,
                    mountBorderSize = 1.0,
                    defaultHeader = null,
                    defaultSubHeader = null,
                    defaultFooter = null,
                )
            pageSetRepository.insertPageSet(pageSet)
            val page =
                PageModel(
                    id = "page_bundle_1",
                    pageSetId = pageSet.id,
                    sequence = 1,
                    name = "Page 1",
                    datasetId = null,
                    templateFilename = null,
                )
            pageSetRepository.insertPage(page)
            pageSetRepository.insertElement(
                PageElementModel(
                    id = "elem_be",
                    pageId = page.id,
                    sequence = 1,
                    elementType = PageElementType.ITEM,
                    referenceItemId = itemWithImage.id,
                    width = 21.0,
                    height = 25.0,
                ),
            )

            // Export bundle WITH items and images
            val bundle = pageSetExporter.exportPageSet(pageSet.id, includeCatalogItemsAndImages = true)
            val embeddedItems = assertNotNull(bundle.embeddedItems)
            assertEquals(1, embeddedItems.size)
            val exportedItem = embeddedItems[0]
            assertEquals("Epaulettes 10c", exportedItem.item.title)
            val images = exportedItem.images
            assertNotNull(images)
            assertEquals(1, images.size)
            assertFalse(images[0].base64Data.isNullOrBlank())

            // Clear database to simulate importing onto a fresh device
            pageSetRepository.deletePageSet(pageSet.id)
            database.collectiblesQueries.deleteReferenceItemImages(itemWithImage.id)
            referenceItemsRepository.deleteReferenceItem(itemWithImage.id)

            // Preview import
            val preview = pageSetImporter.previewImport(bundle)
            assertTrue(preview.hasEmbeddedItems)
            assertEquals(1, preview.embeddedItemsCount)

            // Import bundle with unpack
            val importResult = pageSetImporter.importPageSet(bundle, importMissingCatalogItems = true)
            assertTrue(importResult.errors.isEmpty(), "Import errors: ${importResult.errors}")
            assertEquals(1, importResult.newCatalogItemsImported)
            assertEquals(1, importResult.itemsLinkedCount)

            // Verify item was created
            val importedItem = referenceItemsRepository.getReferenceItemById(itemWithImage.id).first()
            assertNotNull(importedItem)
            assertEquals("Epaulettes 10c", importedItem.title)

            // Verify image was saved and linked
            val itemImages = imageRepository.getImagesForReferenceItem(itemWithImage.id).first()
            assertEquals(1, itemImages.size)

            // Verify page set element is linked to the item
            val importedPages = pageSetRepository.getPagesForPageSet(importResult.pageSetId)
            val importedElements = pageSetRepository.getElementsForPage(importedPages[0].id)
            assertEquals(itemWithImage.id, importedElements[0].referenceItemId)

            // Import again: verify deduplication does not fail or duplicate
            val secondResult = pageSetImporter.importPageSet(bundle, importMissingCatalogItems = true)
            assertEquals(1, secondResult.itemsLinkedCount)
        }

    @Test
    fun testLocalUidCollisionProtection() =
        runTest {
            categoriesRepository.ensureCategoryExists("stamps", "Stamps", null)
            dataSourcesRepository.addDataSource("colnect", "Colnect", "colnect")

            // Existing item in the target database with id "colliding_uid" but DIFFERENT title and colnect id
            val localItem =
                ReferenceItemModel(
                    id = "colliding_uid",
                    categoryId = CategoryId("stamps"),
                    title = "Local Penny Black",
                    dataSourceId = DataSourceId("colnect"),
                    dataSourceItemId = "colnect_local_item",
                )
            referenceItemsRepository.insertReferenceItem(localItem)

            // Imported element has originalReferenceItemId = "colliding_uid", but title = "Inverted Jenny" and dataSourceItemId = "colnect_imported_item"
            val bundle =
                PageSetExportBundle(
                    exportedAt = "2026-09-28T12:00:00Z",
                    pageSet = PageSetExportData(name = "Collision Test"),
                    pages =
                        listOf(
                            PageExportData(
                                sequence = 1,
                                name = "Page 1",
                                elements =
                                    listOf(
                                        PageElementExportData(
                                            sequence = 1,
                                            elementType = "ITEM",
                                            width = 30.0,
                                            height = 35.0,
                                            itemLocator =
                                                PageItemLocator(
                                                    originalReferenceItemId = "colliding_uid",
                                                    dataSourceId = "colnect",
                                                    dataSourceItemId = "colnect_imported_item",
                                                    title = "Inverted Jenny",
                                                    issueYear = 1918,
                                                ),
                                        ),
                                    ),
                            ),
                        ),
                )

            val importResult = pageSetImporter.importPageSet(bundle, importMissingCatalogItems = false)
            // It MUST NOT match "colliding_uid" because the item content contradicts the locator!
            assertEquals(0, importResult.itemsLinkedCount)
            assertEquals(1, importResult.itemsUnlinkedCount)

            val importedPages = pageSetRepository.getPagesForPageSet(importResult.pageSetId)
            val importedElements = pageSetRepository.getElementsForPage(importedPages[0].id)
            assertNull(importedElements[0].referenceItemId)
            assertEquals("Inverted Jenny", importedElements[0].referenceTitle)
        }

    @Test
    fun testPublisherCodeCountryDisambiguation() =
        runTest {
            categoriesRepository.ensureCategoryExists("stamps", "Stamps", null)
            val countryDeId = countriesRepository.addCountry("Germany", "DE", "Germany")
            val countryAtId = countriesRepository.addCountry("Austria", "AT", "Austria")
            publishersRepository.getOrCreatePublisher("Mi", "Michel")

            // Insert Germany Michel #1
            val itemGermany =
                ReferenceItemModel(
                    id = "item_de_1",
                    categoryId = CategoryId("stamps"),
                    countryId = org.edranor.omnix.feature.catalog.domain.CountryId(countryDeId),
                    countryCode = "DE",
                    countryName = "Germany",
                    title = "1/4 Groschen Small Shield",
                )
            referenceItemsRepository.insertReferenceItem(itemGermany)
            referenceItemsRepository.insertPublisherCode(itemGermany.id, "Mi", "1")

            // Insert Austria Michel #1
            val itemAustria =
                ReferenceItemModel(
                    id = "item_at_1",
                    categoryId = CategoryId("stamps"),
                    countryId = org.edranor.omnix.feature.catalog.domain.CountryId(countryAtId),
                    countryCode = "AT",
                    countryName = "Austria",
                    title = "1 Kreuzer Yellow",
                )
            referenceItemsRepository.insertReferenceItem(itemAustria)
            referenceItemsRepository.insertPublisherCode(itemAustria.id, "Mi", "1")

            // Create bundle requesting Michel #1 for Germany
            val bundle =
                PageSetExportBundle(
                    exportedAt = "2026-09-28T12:00:00Z",
                    pageSet = PageSetExportData(name = "Germany Album"),
                    pages =
                        listOf(
                            PageExportData(
                                sequence = 1,
                                name = "Page 1",
                                elements =
                                    listOf(
                                        PageElementExportData(
                                            sequence = 1,
                                            elementType = "ITEM",
                                            width = 25.0,
                                            height = 30.0,
                                            itemLocator =
                                                PageItemLocator(
                                                    countryCode = "DE",
                                                    countryName = "Germany",
                                                    categoryCode = "stamps",
                                                    title = "1/4 Groschen Small Shield",
                                                    catalogCodes =
                                                        listOf(
                                                            CatalogCodeExportData(
                                                                publisherCode = "Mi",
                                                                publisherName = "Michel",
                                                                codeValue = "1",
                                                            ),
                                                        ),
                                                ),
                                        ),
                                    ),
                            ),
                        ),
                )

            val importResult = pageSetImporter.importPageSet(bundle, importMissingCatalogItems = false)
            assertEquals(1, importResult.itemsLinkedCount)

            val importedPages = pageSetRepository.getPagesForPageSet(importResult.pageSetId)
            val importedElements = pageSetRepository.getElementsForPage(importedPages[0].id)
            // It MUST resolve to item_de_1 (Germany), NOT item_at_1 (Austria)!
            assertEquals("item_de_1", importedElements[0].referenceItemId)
        }

    @Test
    fun testUnlinkedItemFontFamilyDoesNotLeakIntoAlbumEasy() =
        runTest {
            val bundle =
                PageSetExportBundle(
                    exportedAt = "2026-09-28T12:00:00Z",
                    pageSet = PageSetExportData(name = "Unlinked Font Test"),
                    pages =
                        listOf(
                            PageExportData(
                                sequence = 1,
                                name = "Page 1",
                                elements =
                                    listOf(
                                        PageElementExportData(
                                            sequence = 1,
                                            elementType = "ITEM",
                                            width = 25.0,
                                            height = 30.0,
                                            itemLocator =
                                                PageItemLocator(
                                                    title = "Unlinked Historic Stamp",
                                                    issueYear = 1950,
                                                    faceValue = "5c",
                                                ),
                                        ),
                                    ),
                            ),
                        ),
                )

            val importResult = pageSetImporter.importPageSet(bundle, importMissingCatalogItems = false)
            val pageSet = pageSetRepository.getPageSetById(importResult.pageSetId)
            assertNotNull(pageSet)
            val pages = pageSetRepository.getPagesForPageSet(pageSet.id)

            val generator =
                AlbumEasyGenerator(
                    referenceItemsRepository = referenceItemsRepository,
                )

            val pagesWithElements = pages.map { it to pageSetRepository.getElementsForPage(it.id) }
            val generated =
                generator.generateContent(
                    pageSet,
                    pagesWithElements,
                    org.edranor.omnix.core.utils.BuiltInTemplates.FACTORY_DEFAULT_TEMPLATE,
                )
            // Verify that "1950" was not output as font_family and default HN is used
            assertFalse(generated.contains("ROW_START_FS (1950"))
            assertTrue(generated.contains("ROW_START_FS (HN"))
        }

    @Test
    fun testMalformedBundleFormatAndJsonHandling() {
        val invalidFormatJson =
            """
            {
              "format": "UnknownAppSet",
              "version": "1.0",
              "exportedAt": "2026-09-28T10:00:00Z",
              "pageSet": { "name": "Bad" },
              "pages": []
            }
            """.trimIndent()

        val formatResult = pageSetImporter.parseBundle(invalidFormatJson)
        assertTrue(formatResult.isFailure)
        assertTrue(formatResult.exceptionOrNull()?.message?.contains("Invalid format signature") == true)

        val malformedJson = "{ this is not json }"
        val jsonResult = pageSetImporter.parseBundle(malformedJson)
        assertTrue(jsonResult.isFailure)
    }

    @Test
    fun testImportBundleWhenItemsExistWithoutImages_linksImagesAndPopulatesCatalogThumbnail() =
        runTest {
            categoriesRepository.ensureCategoryExists("stamps", "Stamps", null)
            countriesRepository.addCountry("Belgium", "BE", "Belgium")

            // 1. Simulate export source environment: an item with an image attached
            val sourceItem =
                ReferenceItemModel(
                    id = "source_item_be_1",
                    categoryId = CategoryId("cat_stamps"),
                    countryId = CountryId("country_be"),
                    title = "Epaulettes 10c",
                    issueYear = 1849L,
                    faceValue = "10 c",
                    faceValueNum = 0.10,
                    dataSourceId = DataSourceId("src_colnect"),
                    dataSourceItemId = "12345",
                    catalogCode = "COB:BE 1",
                    defaultCatalogName = "COB",
                    allCatalogs = listOf(CatalogReference("COB", "COB", "BE 1")),
                )
            referenceItemsRepository.insertReferenceItem(sourceItem)
            val sampleImageBytes = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)
            imageRepository.insertImage(
                itemId = sourceItem.id,
                imageData = sampleImageBytes,
                originalFilename = "epaulettes_10c.png",
                caption = "Epaulettes 10c Brown",
                imageId = "img_be_source_1",
                isPrimary = true,
            )

            val pageSet =
                PageSetModel(
                    id = "ps_export_src",
                    name = "Belgium First Issues",
                    templateFilename = null,
                    pageWidth = 210.0,
                    pageHeight = 297.0,
                    topMargin = 12.0,
                    bottomMargin = 12.0,
                    leftMargin = 12.0,
                    rightMargin = 12.0,
                    horizontalSpacing = 5.0,
                    verticalSpacing = 5.0,
                    mountBorderSize = 1.0,
                    defaultHeader = null,
                    defaultSubHeader = null,
                    defaultFooter = null,
                )
            pageSetRepository.insertPageSet(pageSet)
            val page =
                PageModel(
                    id = "page_src_1",
                    pageSetId = pageSet.id,
                    sequence = 1,
                    name = "Page 1",
                )
            pageSetRepository.insertPage(page)
            pageSetRepository.insertElement(
                PageElementModel(
                    id = "elem_src_1",
                    pageId = page.id,
                    sequence = 1,
                    elementType = PageElementType.ITEM,
                    referenceItemId = sourceItem.id,
                    width = 21.0,
                    height = 25.0,
                ),
            )

            // Export bundle WITH embedded items and images
            val bundle = pageSetExporter.exportPageSet(pageSet.id, includeCatalogItemsAndImages = true)
            val embeddedItems = assertNotNull(bundle.embeddedItems)
            assertEquals(1, embeddedItems.size)

            // 2. Clean up export source records to prepare the target DB state
            pageSetRepository.deletePageSet(pageSet.id)
            database.collectiblesQueries.deleteReferenceItemImages(sourceItem.id)
            referenceItemsRepository.deleteReferenceItem(sourceItem.id)

            // 3. Target database ALREADY HAS the item, but with a different local UUID
            // (e.g. from Colnect import) and WITHOUT any images.
            val targetExistingItem =
                ReferenceItemModel(
                    id = "target_item_local_uuid_999",
                    categoryId = CategoryId("cat_stamps"),
                    countryId = CountryId("country_be"),
                    title = "Epaulettes 10c",
                    issueYear = 1849L,
                    faceValue = "10 c",
                    faceValueNum = 0.10,
                    dataSourceId = DataSourceId("colnect"),
                    dataSourceItemId = "12345",
                    catalogCode = "COB:BE 1",
                    defaultCatalogName = "COB",
                    allCatalogs = listOf(CatalogReference("COB", "COB", "BE 1")),
                )
            referenceItemsRepository.insertReferenceItem(targetExistingItem)

            // Verify before import: target item has NO primaryImage and NO images in repo
            val beforeItem = referenceItemsRepository.getReferenceItemById(targetExistingItem.id).first()
            assertNotNull(beforeItem)
            assertNull(beforeItem.primaryImage)
            assertTrue(imageRepository.getImagesForReferenceItem(targetExistingItem.id).first().isEmpty())

            // 4. Import the bundle and verify UI refresh event is emitted
            var eventReceived = false
            val collectJob =
                launch(UnconfinedTestDispatcher()) {
                    appEventBus.referenceItemEvents.collect {
                        eventReceived = true
                    }
                }
            try {
                val importResult = pageSetImporter.importPageSet(bundle, importMissingCatalogItems = true)
                assertEquals(1, importResult.itemsLinkedCount)
                assertTrue(eventReceived, "Catalog UI should receive referenceItemEvents to refresh without manual search")

                // 5. Verify target item in catalog view NOW HAS its primary thumbnail populated!
                val afterItem = assertNotNull(referenceItemsRepository.getReferenceItemById(targetExistingItem.id).first())
                val primaryImage =
                    assertNotNull(
                        afterItem.primaryImage,
                        "Catalog thumbnail (primaryImage) must be populated for existing item",
                    )
                assertTrue(primaryImage.startsWith("db://image/"))

                // Verify image records exist for the target item
                val targetImages = imageRepository.getImagesForReferenceItem(targetExistingItem.id).first()
                assertEquals(1, targetImages.size)
                assertEquals(1L, targetImages[0].isPrimary)

                // Verify no duplicate reference item was created
                val duplicateItem = referenceItemsRepository.getReferenceItemById(sourceItem.id).first()
                assertNull(duplicateItem, "Should not create a duplicate reference item when item already exists in target DB")
            } finally {
                collectJob.cancel()
            }
        }

    @Test
    fun testNaturalKeyResolution_disambiguatesSameTitleAndYearByDenomination() =
        runTest {
            categoriesRepository.ensureCategoryExists("stamps", "Stamps", null)
            countriesRepository.addCountry("United Kingdom", "GB", "United Kingdom")

            // Three stamps in the same definitive series sharing identical title and issue year, differing only in face value
            val itemHalfD =
                ReferenceItemModel(
                    id = "src_kgvi_half_d",
                    categoryId = CategoryId("cat_stamps"),
                    countryId = CountryId("country_gb"),
                    title = "King George VI",
                    issueYear = 1937L,
                    faceValue = "½",
                    faceValueNum = 0.5,
                )
            val itemOneD =
                ReferenceItemModel(
                    id = "src_kgvi_one_d",
                    categoryId = CategoryId("cat_stamps"),
                    countryId = CountryId("country_gb"),
                    title = "King George VI",
                    issueYear = 1937L,
                    faceValue = "1",
                    faceValueNum = 1.0,
                )
            val itemOneHalfD =
                ReferenceItemModel(
                    id = "src_kgvi_one_half_d",
                    categoryId = CategoryId("cat_stamps"),
                    countryId = CountryId("country_gb"),
                    title = "King George VI",
                    issueYear = 1937L,
                    faceValue = "1½",
                    faceValueNum = 1.5,
                )

            referenceItemsRepository.insertReferenceItem(itemHalfD)
            referenceItemsRepository.insertReferenceItem(itemOneD)
            referenceItemsRepository.insertReferenceItem(itemOneHalfD)

            val sampleBytes = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)
            imageRepository.insertImage(itemHalfD.id, sampleBytes, "half_d.png", "1/2d Green", "img_half_d", true)
            imageRepository.insertImage(itemOneD.id, sampleBytes, "one_d.png", "1d Red", "img_one_d", true)
            imageRepository.insertImage(itemOneHalfD.id, sampleBytes, "one_half_d.png", "1.5d Brown", "img_one_half_d", true)

            val pageSet =
                PageSetModel(
                    id = "ps_kgvi_definitives",
                    name = "King George VI 1937 Definitives",
                    templateFilename = null,
                    pageWidth = 210.0,
                    pageHeight = 297.0,
                    topMargin = 10.0,
                    bottomMargin = 10.0,
                    leftMargin = 10.0,
                    rightMargin = 10.0,
                    horizontalSpacing = 5.0,
                    verticalSpacing = 5.0,
                    mountBorderSize = 1.0,
                    defaultHeader = null,
                    defaultSubHeader = null,
                    defaultFooter = null,
                )
            pageSetRepository.insertPageSet(pageSet)
            val page = PageModel(id = "page_kgvi_1", pageSetId = pageSet.id, sequence = 1, name = "Page 1")
            pageSetRepository.insertPage(page)
            pageSetRepository.insertElement(
                PageElementModel(
                    id = "elem_half_d",
                    pageId = page.id,
                    sequence = 1,
                    elementType = PageElementType.ITEM,
                    referenceItemId = itemHalfD.id,
                    width = 21.0,
                    height = 24.0,
                ),
            )
            pageSetRepository.insertElement(
                PageElementModel(
                    id = "elem_one_d",
                    pageId = page.id,
                    sequence = 2,
                    elementType = PageElementType.ITEM,
                    referenceItemId = itemOneD.id,
                    width = 21.0,
                    height = 24.0,
                ),
            )
            pageSetRepository.insertElement(
                PageElementModel(
                    id = "elem_one_half_d",
                    pageId = page.id,
                    sequence = 3,
                    elementType = PageElementType.ITEM,
                    referenceItemId = itemOneHalfD.id,
                    width = 21.0,
                    height = 24.0,
                ),
            )

            val bundle = pageSetExporter.exportPageSet(pageSet.id, includeCatalogItemsAndImages = true)

            // Reset database to simulate target database where ONLY the 1d stamp exists (with different local UID)
            pageSetRepository.deletePageSet(pageSet.id)
            listOf(itemHalfD.id, itemOneD.id, itemOneHalfD.id).forEach {
                database.collectiblesQueries.deleteReferenceItemImages(it)
                referenceItemsRepository.deleteReferenceItem(it)
            }

            val targetExistingOneD =
                ReferenceItemModel(
                    id = "target_kgvi_one_d_local_uid",
                    categoryId = CategoryId("cat_stamps"),
                    countryId = CountryId("country_gb"),
                    title = "King George VI",
                    issueYear = 1937L,
                    faceValue = "1",
                    faceValueNum = 1.0,
                )
            referenceItemsRepository.insertReferenceItem(targetExistingOneD)

            // Import bundle:
            // - 1d item must resolve to targetExistingOneD and link its image
            // - 1/2d and 1 1/2d MUST NOT resolve to the 1d item! They must be imported as distinct items.
            val importResult = pageSetImporter.importPageSet(bundle, importMissingCatalogItems = true)
            assertEquals(3, importResult.itemsLinkedCount)
            assertEquals(2, importResult.newCatalogItemsImported)

            val importedPages = pageSetRepository.getPagesForPageSet(importResult.pageSetId)
            val elements = pageSetRepository.getElementsForPage(importedPages[0].id)
            assertEquals(3, elements.size)

            val elem1 = elements[0]
            val elem2 = elements[1]
            val elem3 = elements[2]

            // Elem 2 is the 1d stamp -> linked to targetExistingOneD
            assertEquals("target_kgvi_one_d_local_uid", elem2.referenceItemId)

            // Elem 1 (1/2d) and Elem 3 (1 1/2d) must be linked to distinct items, NOT to targetExistingOneD
            val elem1RefId = assertNotNull(elem1.referenceItemId)
            val elem3RefId = assertNotNull(elem3.referenceItemId)
            assertTrue(elem1RefId != "target_kgvi_one_d_local_uid", "1/2d must not resolve to 1d stamp")
            assertTrue(elem3RefId != "target_kgvi_one_d_local_uid", "1 1/2d must not resolve to 1d stamp")
            assertTrue(elem1RefId != elem3RefId, "1/2d and 1 1/2d must be distinct items")

            val item1 = referenceItemsRepository.getReferenceItemById(elem1RefId).first()!!
            val item2 = referenceItemsRepository.getReferenceItemById(elem2.referenceItemId!!).first()!!
            val item3 = referenceItemsRepository.getReferenceItemById(elem3RefId).first()!!

            assertEquals("½", item1.faceValue)
            assertEquals("1", item2.faceValue)
            assertEquals("1½", item3.faceValue)
        }

    @Test
    fun testPageSetExportImport_preservesShowCatalogCodeAndShowIssueYear() =
        runTest {
            val pageSetId = "ps_flags_test"
            val pageId = "p_flags_test"

            val pageSet =
                PageSetModel(
                    id = pageSetId,
                    name = "Flags Test Album",
                )
            pageSetRepository.insertPageSet(pageSet)

            val page =
                PageModel(
                    id = pageId,
                    pageSetId = pageSetId,
                    sequence = 1L,
                    name = "Flags Page",
                    showCatalogCode = true,
                    showIssueYear = false,
                )
            pageSetRepository.insertPage(page)

            val bundle = pageSetExporter.exportPageSet(pageSetId, includeCatalogItemsAndImages = false)
            assertEquals(true, bundle.pages[0].showCatalogCode)
            assertEquals(false, bundle.pages[0].showIssueYear)

            val importResult = pageSetImporter.importPageSet(bundle, importMissingCatalogItems = false)
            val importedPages = pageSetRepository.getPagesForPageSet(importResult.pageSetId)
            assertEquals(1, importedPages.size)
            assertEquals(true, importedPages[0].showCatalogCode)
            assertEquals(false, importedPages[0].showIssueYear)
        }
}

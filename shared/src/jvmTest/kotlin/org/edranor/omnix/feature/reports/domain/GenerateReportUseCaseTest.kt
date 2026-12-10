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
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.double
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.edranor.omnix.core.utils.ExternalToolsLauncher
import org.edranor.omnix.core.utils.testPythonExecutable
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.catalog.data.ImageRepository
import org.edranor.omnix.feature.catalog.data.ReferenceItemsRepository
import org.edranor.omnix.feature.catalog.domain.CatalogCodeParser
import org.edranor.omnix.feature.inventory.data.InventoryRepositoryImpl
import org.edranor.omnix.feature.inventory.domain.FinancialDetails
import org.edranor.omnix.feature.inventory.domain.InventoryItemLocationQuantityModel
import org.edranor.omnix.feature.inventory.domain.InventoryItemModel
import org.edranor.omnix.feature.inventory.domain.InventoryStatus
import org.edranor.omnix.feature.referencedata.data.CurrenciesRepository
import org.edranor.omnix.feature.reports.data.BuiltInReports
import org.junit.After
import org.junit.Before
import org.junit.Test
import java.io.File
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class GenerateReportUseCaseTest {
    private lateinit var driver: JdbcSqliteDriver
    private lateinit var database: OmnixDatabase
    private lateinit var inventoryRepository: InventoryRepositoryImpl
    private lateinit var referenceItemsRepository: ReferenceItemsRepository
    private lateinit var currenciesRepository: CurrenciesRepository
    private lateinit var imageRepository: ImageRepository
    private lateinit var externalToolsLauncher: ExternalToolsLauncher
    private lateinit var savedDatasetsRepository: org.edranor.omnix.feature.catalog.domain.repository.SavedDatasetsRepository
    private lateinit var collectibleSetRepository: org.edranor.omnix.feature.catalog.domain.repository.CollectibleSetRepository
    private lateinit var customToolsManager: org.edranor.omnix.core.domain.tools.CustomToolsManager
    private lateinit var settingsRepository: org.edranor.omnix.domain.repository.SettingsRepository
    private lateinit var useCase: GenerateReportUseCase

    @Before
    fun setup() {
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        OmnixDatabase.Schema.create(driver)
        driver.execute(null, "PRAGMA foreign_keys = ON;", 0)
        database = OmnixDatabase(driver)

        val dispatcher = UnconfinedTestDispatcher()
        inventoryRepository = InventoryRepositoryImpl(database, dispatcher, driver)
        referenceItemsRepository = ReferenceItemsRepository(database, driver, dispatcher)
        savedDatasetsRepository = org.edranor.omnix.feature.catalog.data.SavedDatasetsRepository(database, dispatcher)
        collectibleSetRepository =
            org.edranor.omnix.feature.catalog.data.CollectibleSetRepository(
                database = database,
                dispatcher = dispatcher,
                savedDatasetsRepository = savedDatasetsRepository,
                referenceItemsRepository = referenceItemsRepository,
            )
        currenciesRepository = CurrenciesRepository(database, dispatcher)
        imageRepository = ImageRepository(database, dispatcher)
        externalToolsLauncher = ExternalToolsLauncher()

        val settingsRepo = org.edranor.omnix.data.repository.SettingsRepository(com.russhwolf.settings.MapSettings())
        settingsRepository = settingsRepo
        customToolsManager = org.edranor.omnix.core.domain.tools.CustomToolsManager(settingsRepo)

        val pageSetRepository = org.edranor.omnix.feature.reports.data.PageSetRepository(database)

        useCase =
            GenerateReportUseCase(
                inventoryRepository = inventoryRepository,
                referenceItemsRepository = referenceItemsRepository,
                savedDatasetsRepository = savedDatasetsRepository,
                collectibleSetRepository = collectibleSetRepository,
                currenciesRepository = currenciesRepository,
                imageRepository = imageRepository,
                pageSetRepository = pageSetRepository,
                externalToolsLauncher = externalToolsLauncher,
                customToolsManager = customToolsManager,
                settingsRepository = settingsRepository,
                dispatcher = dispatcher,
            )

        // Seed reference base data
        database.collectiblesQueries.insertCurrencyRate("USD", "US Dollar", "$", 1.0, 1L)
        database.collectiblesQueries.insertCategory("cat_stamps", "stamps", "Stamps", "[]", "[]", null)
        database.collectiblesQueries.insertCountry("cnt_uk", "Great Britain", "GB", "UK")
        database.collectiblesQueries.insertDataSource("src_colnect", "Colnect", "COL")
        database.collectiblesQueries.insertPublisher("pub_sg", "Stanley Gibbons", "SG", 1L)
        database.collectiblesQueries.insertLocation("loc_default", "cat_stamps", null, "Box", "Safe Deposit Box Alpha")
    }

    @After
    fun tearDown() {
        driver.close()
    }

    private suspend fun seedSampleInventoryItem(
        invId: String = "inv_1",
        refId: String = "ref_1",
        title: String = "Penny Black 1d",
        catalogCode: String = "SG 1",
        year: Long = 1840L,
        status: InventoryStatus = InventoryStatus.OWNED,
        purchasePrice: Double? = 250.0,
        currentValue: Double? = 450.0,
        locationName: String? = "Safe Deposit Box Alpha",
        quantity: Int = 1,
        certification: org.edranor.omnix.feature.inventory.domain.CertificationDetails? = null,
        acquiredFrom: String? = null,
        faceValue: String = "1d",
        denominationId: String? = null,
        soldPrice: Double? = null,
        soldDate: String? = null,
        soldTo: String? = null,
        dispositionNotes: String? = null,
        realizedGainLoss: Double? = null,
        conditionName: String? = "Very Fine",
        conditionCode: String? = "VF",
    ) {
        database.collectiblesQueries.insertReferenceItem(
            id = refId,
            data_source_id = "src_colnect",
            data_source_item_id = "src_$refId",
            category_id = "cat_stamps",
            country_id = "cnt_uk",
            title = title,
            issue_year = year,
            issue_date = "$year-05-06",
            issue_date_num = year * 10000 + 506,
            face_value = faceValue,
            face_value_num = faceValue.filter { it.isDigit() || it == '.' }.toDoubleOrNull() ?: 1.0,
            denomination_id = denominationId,
            details = "{\"Watermark\": \"Small Crown\"}",
        )
        val parsed = CatalogCodeParser.parse(catalogCode)
        database.collectiblesQueries.insertPublisherCode(
            refId,
            "pub_sg",
            catalogCode,
            parsed.prefix,
            parsed.number,
            parsed.suffix,
        )

        val locId =
            if (locationName == null || locationName == "Safe Deposit Box Alpha") {
                "loc_default"
            } else {
                val customLocId = "loc_$invId"
                database.collectiblesQueries.insertLocation(
                    customLocId,
                    "cat_stamps",
                    null,
                    "Box",
                    locationName,
                )
                customLocId
            }

        val item =
            InventoryItemModel(
                id = invId,
                referenceItemId = refId,
                conditionId = null,
                status = status,
                customAttributes = "{\"notes\": \"Exceptional margins\", \"condition\": \"${conditionName ?: ""}\", \"condition_code\": \"${conditionCode ?: ""}\"}",
                conditionName = conditionName,
                conditionCode = conditionCode,
                locationQuantities =
                    listOf(
                        InventoryItemLocationQuantityModel(
                            locationId = locId,
                            locationName = locationName,
                            quantity = quantity,
                        ),
                    ),
                acquiredFrom = acquiredFrom,
                soldDate = soldDate,
                soldTo = soldTo,
                dispositionNotes = dispositionNotes,
                certification = certification,
                financialDetails =
                    FinancialDetails(
                        purchasePrice = purchasePrice,
                        currentValue = currentValue,
                        costAdditional = 15.0,
                        soldPrice = soldPrice,
                        realizedGainLoss = realizedGainLoss,
                        unrealizedGainLoss = if (currentValue != null && purchasePrice != null) currentValue - purchasePrice else null,
                    ),
            )
        inventoryRepository.insertInventoryItem(item)
    }

    @Test
    fun testSingleFileHtmlWebShowcaseGeneration() =
        runTest {
            seedSampleInventoryItem()

            val result = useCase(BuiltInReports.WEB_SHOWCASE_HTML)
            assertTrue(result.isSuccess)

            val execResult = result.getOrThrow()
            assertEquals(1, execResult.itemCount)
            assertEquals(ReportOutputFormat.HTML, execResult.outputFormat)
            assertEquals(ReportExecutionMode.SINGLE_FILE, execResult.executionMode)
            val filePath = assertNotNull(execResult.generatedFilePath)
            assertNull(execResult.generatedDirectoryPath)

            val file = File(filePath)
            assertTrue(file.exists())
            val content = file.readText()

            // Verify embedded HTML, CSS, search script, and item data
            assertTrue(content.contains("Self-Contained Web Showcase"))
            assertTrue(content.contains("Penny Black 1d"))
            assertTrue(content.contains("SG 1"))
            assertTrue(content.contains("filterItems()"))
            assertTrue(content.contains("itemModal"))

            // Verify placeholder is collapsed when item has no image
            assertFalse(content.contains("No Image"))
            assertFalse(content.contains("<div class=\"card-img-wrap\">"))
            assertFalse(content.contains("<img src="))

            file.delete()
        }

    @Test
    fun testWebShowcaseWithImageEmbedsBase64DataUrlAndRendersImageTag() =
        runTest {
            seedSampleInventoryItem()
            val sampleJpeg = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte(), 0x00, 0x10, 0x4A, 0x46, 0x49, 0x46)
            imageRepository.insertImage("ref_1", sampleJpeg, "penny_black.jpg", isPrimary = true)

            val result = useCase(BuiltInReports.WEB_SHOWCASE_HTML)
            assertTrue(result.isSuccess)

            val execResult = result.getOrThrow()
            val filePath = assertNotNull(execResult.generatedFilePath)
            val file = File(filePath)
            assertTrue(file.exists())
            val content = file.readText()

            // Verify embedded base64 data URL and image wrapper
            assertTrue(content.contains("card-img-wrap"))
            assertTrue(content.contains("data:image/jpeg;base64,"))
            assertTrue(content.contains("<img src=\"data:image/jpeg;base64,"))
            assertTrue(content.contains("data-image=\"data:image/jpeg;base64,"))

            file.delete()
        }

    @Test
    fun testDirectoryBundleStaticSiteGenerator() =
        runTest {
            seedSampleInventoryItem()

            val result = useCase(BuiltInReports.ASTRO_WEB_BUNDLE_MD)
            assertTrue(result.isSuccess)

            val execResult = result.getOrThrow()
            assertEquals(1, execResult.itemCount)
            assertEquals(ReportExecutionMode.DIRECTORY_BUNDLE, execResult.executionMode)
            assertEquals(ReportOutputFormat.MARKDOWN, execResult.outputFormat)
            val bundleDirPath = assertNotNull(execResult.generatedDirectoryPath)
            assertNull(execResult.generatedFilePath)

            val bundleDir = File(bundleDirPath)
            assertTrue(bundleDir.exists())
            assertTrue(bundleDir.isDirectory)

            // Check markdown file
            val mdFile = File(bundleDir, "content/items/inv_1.md")
            assertTrue(mdFile.exists())
            val mdContent = mdFile.readText()
            assertTrue(mdContent.contains("---"))
            assertTrue(mdContent.contains("title: \"Penny Black 1d\""))
            assertTrue(mdContent.contains("catalog_code: \"SG 1\""))
            assertTrue(mdContent.contains("# Penny Black 1d"))

            // Check manifest and readme
            val manifestFile = File(bundleDir, "content/site_manifest.json")
            val manifestText = manifestFile.readText()
            assertTrue(manifestText.contains("\"totalItems\":1") || manifestText.contains("\"totalItems\": 1"))

            val readmeFile = File(bundleDir, "README.md")
            assertTrue(readmeFile.exists())

            bundleDir.deleteRecursively()
        }

    @Test
    fun testPrivacySanitizationFiltersOutFinancialsAndLocations() =
        runTest {
            seedSampleInventoryItem(
                purchasePrice = 750.0,
                currentValue = 1200.0,
                locationName = "Top Secret Safe 42",
            )

            // Run with privacy parameters set to redact
            val result =
                useCase(
                    report = BuiltInReports.WEB_SHOWCASE_HTML,
                    customParameters =
                        mapOf(
                            "redact_financials" to true,
                            "redact_locations" to true,
                        ),
                )
            assertTrue(result.isSuccess)

            val execResult = result.getOrThrow()
            val rendered = execResult.renderedContent

            // Sensitive locations and financial costs must be redacted
            assertFalse(rendered.contains("Top Secret Safe 42"))
            assertFalse(rendered.contains("750.0"))
            assertFalse(rendered.contains("1200.0"))

            execResult.generatedFilePath?.let { File(it).delete() }
        }

    @Test
    fun testFullInventoryCsvGeneration() =
        runTest {
            seedSampleInventoryItem()

            val result = useCase(BuiltInReports.FULL_INVENTORY_CSV)
            assertTrue(result.isSuccess)

            val execResult = result.getOrThrow()
            assertEquals(ReportOutputFormat.CSV, execResult.outputFormat)

            val lines = execResult.renderedContent.trim().lines().filter { it.isNotBlank() }
            assertTrue(lines.size >= 2)
            assertTrue(lines[0].contains("ID"))
            assertTrue(lines[0].contains("Title"))
            assertTrue(lines[0].contains("CatalogCode"))

            assertTrue(lines[1].contains("inv_1"))
            assertTrue(lines[1].contains("Penny Black 1d"))
            assertTrue(lines[1].contains("SG 1"))

            execResult.generatedFilePath?.let { File(it).delete() }
        }

    @Test
    fun testSummaryValuationCalculations() =
        runTest {
            seedSampleInventoryItem(
                invId = "inv_val_1",
                refId = "ref_val_1",
                title = "Penny Black",
                purchasePrice = 100.0,
                currentValue = 150.0,
            )
            seedSampleInventoryItem(
                invId = "inv_val_2",
                refId = "ref_val_2",
                title = "Two Pence Blue",
                purchasePrice = 200.0,
                currentValue = 350.0,
            )

            val result = useCase(BuiltInReports.VALUATION_INSURANCE_HTML)
            assertTrue(result.isSuccess)

            val execResult = result.getOrThrow()
            val content = execResult.renderedContent

            // Total Cost = 300.0, Total Value = 500.0
            assertTrue(content.contains("300.0"))
            assertTrue(content.contains("500.0"))
            assertTrue(content.contains("2 items") || content.contains("<div class=\"kpi-val\">2</div>"))

            execResult.generatedFilePath?.let { File(it).delete() }
        }

    @Test
    fun testCatalogFallbackWhenNoInventoryItems() =
        runTest {
            // Seed reference item only (no physical inventory item)
            database.collectiblesQueries.insertReferenceItem(
                id = "ref_catalog_only",
                data_source_id = "src_colnect",
                data_source_item_id = "src_cat_1",
                category_id = "cat_stamps",
                country_id = "cnt_uk",
                title = "Mauritius Two Pence",
                issue_year = 1847L,
                issue_date = "1847-09-21",
                issue_date_num = 18470921L,
                face_value = "2d",
                face_value_num = 2.0,
                denomination_id = null,
                details = "{}",
            )

            val result = useCase(BuiltInReports.WEB_SHOWCASE_HTML)
            assertTrue(result.isSuccess)

            val execResult = result.getOrThrow()
            assertEquals(1, execResult.itemCount)
            assertTrue(execResult.renderedContent.contains("Mauritius Two Pence"))

            execResult.generatedFilePath?.let { File(it).delete() }
        }

    @Test
    fun testTemplateSyntaxErrorFailsUseCase() =
        runTest {
            seedSampleInventoryItem()

            val brokenReport =
                ReportDefinitionModel(
                    id = "rep_broken",
                    name = "Broken Report",
                    description = "Invalid syntax",
                    reportType = ReportType.CUSTOM,
                    executionMode = ReportExecutionMode.SINGLE_FILE,
                    outputFormat = ReportOutputFormat.HTML,
                    templateContent = "<div>{% if item.somethingUnclosed }</div>",
                )

            val result = useCase(brokenReport)
            assertTrue(result.isFailure)
            val exception = result.exceptionOrNull()
            assertNotNull(exception)
            assertTrue(exception.message?.contains("Error rendering template") == true)
        }

    @Test
    fun testWantListReportFiltersOnlyWantedItems() =
        runTest {
            // Seed 1 OWNED item, 1 WANTED item, 1 SOLD item
            seedSampleInventoryItem(
                invId = "inv_owned",
                refId = "ref_owned",
                title = "Penny Black Owned",
                status = InventoryStatus.OWNED,
            )
            seedSampleInventoryItem(
                invId = "inv_wanted",
                refId = "ref_wanted",
                title = "Inverted Jenny Wanted",
                status = InventoryStatus.WANTED,
            )
            seedSampleInventoryItem(
                invId = "inv_sold",
                refId = "ref_sold",
                title = "Hawaiian Missionaries Sold",
                status = InventoryStatus.SOLD,
            )

            val result = useCase(BuiltInReports.WANTLIST_HTML)
            assertTrue(result.isSuccess)

            val execResult = result.getOrThrow()
            val rendered = execResult.renderedContent

            assertTrue(rendered.contains("Inverted Jenny Wanted"))
            assertFalse(rendered.contains("Penny Black Owned"))
            assertFalse(rendered.contains("Hawaiian Missionaries Sold"))

            execResult.generatedFilePath?.let { File(it).delete() }
        }

    @Test
    fun testFinancialPerformanceWithNegativeRoi() =
        runTest {
            seedSampleInventoryItem(
                invId = "inv_loss",
                refId = "ref_loss",
                title = "Depreciated Coin",
                purchasePrice = 1000.0,
                currentValue = 400.0,
            )

            val result = useCase(BuiltInReports.FINANCIAL_PERFORMANCE_HTML)
            assertTrue(result.isSuccess)

            val execResult = result.getOrThrow()
            val rendered = execResult.renderedContent

            assertTrue(rendered.contains("Depreciated Coin"))
            assertTrue(rendered.contains("-600.0"))
            assertTrue(rendered.contains("negative"))

            execResult.generatedFilePath?.let { File(it).delete() }
        }

    @Test
    fun testFullInventoryCsvEscapesQuotesCorrectly() =
        runTest {
            seedSampleInventoryItem(
                invId = "inv_quotes",
                refId = "ref_quotes",
                title = "King's \"Special\" Edition",
                catalogCode = "SG \"123\"",
            )

            val result = useCase(BuiltInReports.FULL_INVENTORY_CSV)
            assertTrue(result.isSuccess)

            val execResult = result.getOrThrow()
            val rendered = execResult.renderedContent

            // RFC 4180 double-escaped quotes: ""Special"" and ""123""
            assertTrue(rendered.contains("\"King's \"\"Special\"\" Edition\""))
            assertTrue(rendered.contains("\"SG \"\"123\"\"\""))

            execResult.generatedFilePath?.let { File(it).delete() }
        }

    @Test
    fun testPageSetInteractiveDigitalExhibitGeneration() =
        runTest {
            // Setup page set data
            val pageSetRepo = org.edranor.omnix.feature.reports.data.PageSetRepository(database)
            val pageSetId = "ps_1"
            pageSetRepo.insertPageSet(
                org.edranor.omnix.feature.reports.domain.PageSetModel(
                    id = pageSetId,
                    name = "My Test Digital Exhibit",
                ),
            )

            val pageId = "pg_1"
            pageSetRepo.insertPage(
                org.edranor.omnix.feature.reports.domain.PageModel(
                    id = pageId,
                    pageSetId = pageSetId,
                    sequence = 1,
                    name = "Page 1",
                ),
            )

            // Add text element
            pageSetRepo.insertElement(
                org.edranor.omnix.feature.reports.domain.PageElementModel(
                    id = "elem_txt",
                    pageId = pageId,
                    sequence = 1,
                    elementType = org.edranor.omnix.feature.reports.domain.PageElementType.TEXT,
                    textContent = "Welcome to my exhibit",
                ),
            )

            // Add item element
            seedSampleInventoryItem(
                invId = "inv_exhibit",
                refId = "ref_exhibit",
                title = "Exhibit Stamp",
            )
            pageSetRepo.insertElement(
                org.edranor.omnix.feature.reports.domain.PageElementModel(
                    id = "elem_item",
                    pageId = pageId,
                    sequence = 2,
                    elementType = org.edranor.omnix.feature.reports.domain.PageElementType.ITEM,
                    referenceItemId = "ref_exhibit",
                    referenceTitle = "Exhibit Stamp",
                    referenceCountryName = "Great Britain",
                    referenceYear = 1840,
                ),
            )

            val result =
                useCase(
                    report = BuiltInReports.INTERACTIVE_DIGITAL_EXHIBIT_HTML,
                    targetPageSetId = pageSetId,
                )
            assertTrue(result.isSuccess)

            val execResult = result.getOrThrow()
            assertEquals(ReportOutputFormat.HTML, execResult.outputFormat)

            val content = execResult.renderedContent
            assertTrue(content.contains("My Test Digital Exhibit"))
            assertTrue(content.contains("Welcome to my exhibit"))
            assertTrue(content.contains("Exhibit Stamp"))
            assertTrue(content.contains("Great Britain"))

            // Verify when item has no image, no broken img tag is rendered
            assertFalse(content.contains("<img src="))

            execResult.generatedFilePath?.let { File(it).delete() }
        }

    @Test
    fun testDigitalExhibitWithImagesEmbedsBase64DataUrl() =
        runTest {
            val pageSetRepo = org.edranor.omnix.feature.reports.data.PageSetRepository(database)
            val pageSetId = "ps_exhibit_img"
            pageSetRepo.insertPageSet(
                org.edranor.omnix.feature.reports.domain.PageSetModel(
                    id = pageSetId,
                    name = "Photo Exhibit",
                ),
            )

            val pageId = "pg_exhibit_img"
            pageSetRepo.insertPage(
                org.edranor.omnix.feature.reports.domain.PageModel(
                    id = pageId,
                    pageSetId = pageSetId,
                    sequence = 1,
                    name = "Page 1",
                ),
            )

            val sampleJpeg = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte(), 0x00, 0x10, 0x4A, 0x46, 0x49, 0x46)
            seedSampleInventoryItem(
                invId = "inv_photo",
                refId = "ref_photo",
                title = "Photo Stamp",
            )
            val imgId = imageRepository.insertImage("ref_photo", sampleJpeg, "stamp.jpg", isPrimary = true)

            // Item element with reference image
            pageSetRepo.insertElement(
                org.edranor.omnix.feature.reports.domain.PageElementModel(
                    id = "elem_item_photo",
                    pageId = pageId,
                    sequence = 1,
                    elementType = org.edranor.omnix.feature.reports.domain.PageElementType.ITEM,
                    referenceItemId = "ref_photo",
                    referenceTitle = "Photo Stamp",
                    referenceCountryName = "Great Britain",
                    referenceYear = 1840,
                    referenceImagePath = "db://image/$imgId",
                ),
            )

            // Standalone IMAGE element
            pageSetRepo.insertElement(
                org.edranor.omnix.feature.reports.domain.PageElementModel(
                    id = "elem_img",
                    pageId = pageId,
                    sequence = 2,
                    elementType = org.edranor.omnix.feature.reports.domain.PageElementType.IMAGE,
                    imagePath = "db://image/$imgId",
                    textContent = "Exhibit Photo Caption",
                ),
            )

            val result =
                useCase(
                    report = BuiltInReports.INTERACTIVE_DIGITAL_EXHIBIT_HTML,
                    targetPageSetId = pageSetId,
                )
            assertTrue(result.isSuccess)

            val execResult = result.getOrThrow()
            val content = execResult.renderedContent
            assertTrue(content.contains("Photo Exhibit"))
            assertTrue(content.contains("Photo Stamp"))
            assertTrue(content.contains("<img src=\"data:image/jpeg;base64,"))
            assertTrue(content.contains("Exhibit Photo Caption"))

            execResult.generatedFilePath?.let { File(it).delete() }
        }

    private fun seedSampleReferenceItem(
        refId: String,
        title: String,
        catalogCode: String,
        year: Long = 1840L,
        faceValue: String = "1d",
        denominationId: String? = null,
    ) {
        database.collectiblesQueries.insertReferenceItem(
            id = refId,
            data_source_id = "src_colnect",
            data_source_item_id = "src_$refId",
            category_id = "cat_stamps",
            country_id = "cnt_uk",
            title = title,
            issue_year = year,
            issue_date = "$year-05-06",
            issue_date_num = year * 10000 + 506,
            face_value = faceValue,
            face_value_num = faceValue.filter { it.isDigit() || it == '.' }.toDoubleOrNull() ?: 1.0,
            denomination_id = denominationId,
            details = "{\"Watermark\": \"Small Crown\"}",
        )
        val parsed = CatalogCodeParser.parse(catalogCode)
        database.collectiblesQueries.insertPublisherCode(
            refId,
            "pub_sg",
            catalogCode,
            parsed.prefix,
            parsed.number,
            parsed.suffix,
        )
    }

    @Test
    fun testCertifiedRegistryReportGeneration() =
        runTest {
            seedSampleInventoryItem(
                invId = "inv_cert_1",
                refId = "ref_cert_1",
                title = "1840 Penny Black Superb",
                catalogCode = "SG 1a",
                purchasePrice = 500.0,
                currentValue = 1200.0,
                certification =
                    org.edranor.omnix.feature.inventory.domain.CertificationDetails(
                        service = "PCGS",
                        certNumber = "12345678",
                        grade = "Superb 95",
                        url = "https://www.pcgs.com/cert/12345678",
                    ),
                acquiredFrom = "Spink & Son Auction",
            )
            seedSampleInventoryItem(
                invId = "inv_uncert_2",
                refId = "ref_uncert_2",
                title = "Common Twopenny Blue",
                catalogCode = "SG 5",
                purchasePrice = 50.0,
                currentValue = 75.0,
            )

            val result = useCase(BuiltInReports.CERTIFIED_REGISTRY_HTML)
            assertTrue(result.isSuccess)

            val execResult = result.getOrThrow()
            assertEquals(ReportOutputFormat.HTML, execResult.outputFormat)
            val content = execResult.renderedContent

            assertTrue(content.contains("Graded & Certified Census Schedule"))
            assertTrue(content.contains("PCGS"))
            assertTrue(content.contains("12345678"))
            assertTrue(content.contains("Superb 95"))
            assertTrue(content.contains("1840 Penny Black Superb"))
            assertTrue(content.contains("Spink & Son Auction"))
            // Certified valuation must reflect ONLY the certified item ($1200.0), not uncertified items ($1275.0)
            assertTrue(content.contains("1200.0"))
            assertTrue(!content.contains("1275.0"))
            // Online verification link must be rendered
            assertTrue(content.contains("https://www.pcgs.com/cert/12345678"))
            execResult.generatedFilePath?.let { File(it).delete() }

            // Verify with redact_cert_numbers = true: certified item should remain in schedule with cert redacted
            val redactedResult =
                useCase(
                    report = BuiltInReports.CERTIFIED_REGISTRY_HTML,
                    customParameters = mapOf("redact_cert_numbers" to true),
                )
            assertTrue(redactedResult.isSuccess)
            val redactedContent = redactedResult.getOrThrow().renderedContent
            assertTrue(redactedContent.contains("1840 Penny Black Superb"))
            assertTrue(redactedContent.contains("[REDACTED]"))
            redactedResult.getOrThrow().generatedFilePath?.let { File(it).delete() }
        }

    @Test
    fun testDuplicatesTradersReportGeneration() =
        runTest {
            seedSampleInventoryItem(
                invId = "inv_dup_1",
                refId = "ref_dup_1",
                title = "Mauritius Duplicate Post Paid",
                catalogCode = "SG 4",
                quantity = 3,
                currentValue = 180.0,
                locationName = "Trade Binder Alpha",
            )
            seedSampleInventoryItem(
                invId = "inv_traded_2",
                refId = "ref_traded_2",
                title = "Traded Victoria Shilling",
                catalogCode = "SG 50",
                status = InventoryStatus.TRADED,
                currentValue = 60.0,
                locationName = "Disposal Box",
            )
            seedSampleInventoryItem(
                invId = "inv_single_3",
                refId = "ref_single_3",
                title = "Unique Masterpiece Not For Trade",
                catalogCode = "SG 100",
                quantity = 1,
                status = InventoryStatus.OWNED,
                currentValue = 999.0,
                locationName = "Private Vault",
            )

            val result = useCase(BuiltInReports.DUPLICATES_TRADERS_HTML)
            assertTrue(result.isSuccess)

            val execResult = result.getOrThrow()
            val content = execResult.renderedContent

            assertTrue(content.contains("Duplicates, Traders & Disposal Sheet"))
            assertTrue(content.contains("Trade Binder Alpha"))
            assertTrue(content.contains("Mauritius Duplicate Post Paid"))
            assertTrue(content.contains("3"))
            assertTrue(content.contains("Traded Victoria Shilling"))
            assertTrue(content.contains("Disposal Box"))
            // Trade/sale value must reflect ONLY duplicates (180.0 + 60.0 = 240.0), NOT all items (1239.0)
            assertTrue(content.contains("240.0"))
            assertTrue(!content.contains("1239.0"))
            assertTrue(!content.contains("Unique Masterpiece Not For Trade"))

            execResult.generatedFilePath?.let { File(it).delete() }
        }

    @Test
    fun testExecutiveCollectionDashboardReportGeneration() =
        runTest {
            seedSampleInventoryItem(
                invId = "inv_dash_1",
                refId = "ref_dash_1",
                title = "Inverted Swan 4d",
                catalogCode = "SG 1",
                purchasePrice = 1000.0,
                currentValue = 3500.0,
            )
            seedSampleInventoryItem(
                invId = "inv_dash_2",
                refId = "ref_dash_2",
                title = "Penny Red Plate 77",
                catalogCode = "SG 43",
                purchasePrice = 2000.0,
                currentValue = 8500.0,
            )

            val result = useCase(BuiltInReports.COLLECTION_DASHBOARD_HTML)
            assertTrue(result.isSuccess)

            val execResult = result.getOrThrow()
            val content = execResult.renderedContent

            assertTrue(content.contains("Executive Collection KPI Dashboard"))
            assertTrue(content.contains("Crown Jewels: Top 10 Most Valuable Items"))
            assertTrue(content.contains("Penny Red Plate 77"))
            assertTrue(content.contains("Inverted Swan 4d"))
            assertTrue(content.contains("Country Distribution"))
            assertTrue(content.contains("Condition Grade Distribution"))
            assertTrue(content.contains("Portfolio Valuation"))
            assertTrue(content.contains("Total Cost Basis"))

            execResult.generatedFilePath?.let { File(it).delete() }
        }

    @Test
    fun testLocationIndexSheetReportGeneration() =
        runTest {
            seedSampleInventoryItem(
                invId = "inv_loc_1",
                refId = "ref_loc_1",
                title = "Penny Black",
                catalogCode = "SG 1",
                year = 1840L,
                locationName = "Lighthouse Red Binder 1",
            )
            seedSampleInventoryItem(
                invId = "inv_loc_2",
                refId = "ref_loc_2",
                title = "Two Pence Blue",
                catalogCode = "SG 5",
                year = 1840L,
                locationName = "Vault Safe Box",
            )

            val result = useCase(BuiltInReports.LOCATION_INDEX_SHEET_HTML)
            assertTrue(result.isSuccess)

            val execResult = result.getOrThrow()
            val content = execResult.renderedContent

            assertTrue(content.contains("Album & Stockbook Index Sheet"))
            assertTrue(content.contains("Lighthouse Red Binder 1"))
            assertTrue(content.contains("Vault Safe Box"))
            assertTrue(content.contains("SG 1"))
            assertTrue(content.contains("SG 5"))
            assertTrue(content.contains("Penny Black"))
            assertTrue(content.contains("Two Pence Blue"))

            execResult.generatedFilePath?.let { File(it).delete() }
        }

    @Test
    fun testCatalogCompletionChecklistReportGeneration() =
        runTest {
            seedSampleInventoryItem(
                invId = "inv_chk_1",
                refId = "ref_chk_1",
                title = "Penny Black Owned",
                catalogCode = "SG 1",
                status = InventoryStatus.OWNED,
            )
            seedSampleInventoryItem(
                invId = "inv_chk_2",
                refId = "ref_chk_2",
                title = "Two Pence Blue Wanted",
                catalogCode = "SG 5",
                status = InventoryStatus.WANTED,
            )
            // Seed a reference item that the user does not own or want (a catalog gap!)
            seedSampleReferenceItem(
                refId = "ref_chk_3",
                title = "Penny Red Plate 77 Missing",
                catalogCode = "SG 43",
                year = 1841L,
            )

            val result = useCase(BuiltInReports.COMPLETION_CHECKLIST_HTML)
            assertTrue(result.isSuccess)

            val execResult = result.getOrThrow()
            val content = execResult.renderedContent

            assertTrue(content.contains("Catalog Completion & Gap Checklist"))
            assertTrue(content.contains("Collection Completion"))
            assertTrue(content.contains("Penny Black Owned"))
            assertTrue(content.contains("Two Pence Blue Wanted"))
            assertTrue(content.contains("Penny Red Plate 77 Missing"))
            assertTrue(content.contains("badge-owned"))
            assertTrue(content.contains("badge-wanted"))
            assertTrue(content.contains("badge-missing"))
            // 1 owned out of 3 references = 33.3% completion
            assertTrue(content.contains("33.3% Complete"))
            assertTrue(content.contains("Owned: <strong>1</strong>"))
            assertTrue(content.contains("Wanted: <strong>1</strong>"))
            assertTrue(content.contains("Missing: <strong>1</strong>"))
            assertTrue(content.contains("Total References: <strong>3</strong>"))

            execResult.generatedFilePath?.let { File(it).delete() }
        }

    @Test
    fun testReportGenerationWithDatasetOverrideFiltersItems() =
        runTest {
            seedSampleInventoryItem(
                invId = "inv_ds_1",
                refId = "ref_ds_1",
                title = "1840 Penny Black",
                catalogCode = "SG 1",
                year = 1840L,
            )
            seedSampleInventoryItem(
                invId = "inv_ds_2",
                refId = "ref_ds_2",
                title = "1910 King George V",
                catalogCode = "SG 300",
                year = 1910L,
            )

            // Save dataset filtering specifically for 1840
            savedDatasetsRepository.saveDataset(
                categoryId = "cat_stamps",
                name = "1840 Victorian Stamps",
                queryString = "issue_year = 1840",
                sortQuery = "issue_year ASC",
            )
            val dataset = savedDatasetsRepository.getAllSavedDatasetViews().first().first { it.name == "1840 Victorian Stamps" }

            // Execute with dataset override
            val result =
                useCase(
                    report = BuiltInReports.FULL_INVENTORY_CSV,
                    datasetIdOverride = dataset.id,
                )
            assertTrue(result.isSuccess)
            val execResult = result.getOrThrow()
            val content = execResult.renderedContent

            // Should contain 1840 item but NOT 1910 item
            assertTrue(content.contains("1840 Penny Black"))
            assertFalse(content.contains("1910 King George V"))
            assertEquals(1, execResult.itemCount)

            execResult.generatedFilePath?.let { File(it).delete() }
        }

    @Test
    fun testReportGenerationWithDatasetOverrideClearingTemplate() =
        runTest {
            seedSampleInventoryItem(
                invId = "inv_clr_1",
                refId = "ref_clr_1",
                title = "1840 Penny Black",
                catalogCode = "SG 1",
                year = 1840L,
            )
            seedSampleInventoryItem(
                invId = "inv_clr_2",
                refId = "ref_clr_2",
                title = "1910 King George V",
                catalogCode = "SG 300",
                year = 1910L,
            )

            // Save dataset filtering specifically for 1840
            savedDatasetsRepository.saveDataset(
                categoryId = "cat_stamps",
                name = "1840 Only",
                queryString = "issue_year = 1840",
                sortQuery = "issue_year ASC",
            )
            val dataset = savedDatasetsRepository.getAllSavedDatasetViews().first().first { it.name == "1840 Only" }

            // Create a report configured with that dataset
            val restrictedReport =
                BuiltInReports.FULL_INVENTORY_CSV.copy(
                    id = "rep_restricted",
                    datasetId = dataset.id,
                )

            // Run with datasetIdOverride = "" (clearing dataset override to None / all items)
            val result =
                useCase(
                    report = restrictedReport,
                    datasetIdOverride = "",
                )
            assertTrue(result.isSuccess)
            val execResult = result.getOrThrow()
            val content = execResult.renderedContent

            // Both items should be included because override cleared the template dataset filter
            assertTrue(content.contains("1840 Penny Black"))
            assertTrue(content.contains("1910 King George V"))
            assertEquals(2, execResult.itemCount)

            execResult.generatedFilePath?.let { File(it).delete() }
        }

    @Test
    fun testReportGenerationFormatsFaceValueWithDenominationSymbols() =
        runTest {
            database.collectiblesQueries.insertCountryDenomination(
                id = "den_pence",
                country_id = "cnt_uk",
                name = "Pence",
                symbol = "d",
                display_name = "Pence (d)",
                is_symbol_prefix = 0L,
                base_multiplier = 1.0,
            )
            database.collectiblesQueries.insertCountryDenomination(
                id = "den_pound",
                country_id = "cnt_uk",
                name = "Pound",
                symbol = "£",
                display_name = "Pound (£)",
                is_symbol_prefix = 1L,
                base_multiplier = 240.0,
            )

            // Suffix symbol: face_value "5" + symbol "d" (suffix) -> "5d"
            seedSampleInventoryItem(
                invId = "inv_fv_1",
                refId = "ref_fv_1",
                title = "Five Pence Stamp",
                catalogCode = "SG 50",
                year = 1880L,
                faceValue = "5",
                denominationId = "den_pence",
            )
            // Prefix symbol: face_value "10" + symbol "£" (prefix) -> "£10"
            seedSampleInventoryItem(
                invId = "inv_fv_2",
                refId = "ref_fv_2",
                title = "Ten Pound Stamp",
                catalogCode = "SG 100",
                year = 1890L,
                faceValue = "10",
                denominationId = "den_pound",
            )
            // Already contains symbol: face_value "2d" + symbol "d" -> "2d" (no duplicate suffix)
            seedSampleInventoryItem(
                invId = "inv_fv_3",
                refId = "ref_fv_3",
                title = "Two Pence Stamp",
                catalogCode = "SG 20",
                year = 1870L,
                faceValue = "2d",
                denominationId = "den_pence",
            )

            // 1. Verify in Location Index Sheet HTML (which renders {{ item.faceValue }})
            val locationResult = useCase(BuiltInReports.LOCATION_INDEX_SHEET_HTML)
            assertTrue(locationResult.isSuccess)
            val locExec = locationResult.getOrThrow()
            val locContent = locExec.renderedContent
            assertTrue(locContent.contains("<td class=\"val-col\">5d</td>"))
            assertTrue(locContent.contains("<td class=\"val-col\">£10</td>"))
            assertTrue(locContent.contains("<td class=\"val-col\">2d</td>"))
            locExec.generatedFilePath?.let { File(it).delete() }

            // 2. Verify in Catalog Completion Checklist HTML (which renders {{ item.faceValue }})
            val completionResult = useCase(BuiltInReports.COMPLETION_CHECKLIST_HTML)
            assertTrue(completionResult.isSuccess)
            val compExec = completionResult.getOrThrow()
            val compContent = compExec.renderedContent
            assertTrue(compContent.contains("<td>5d</td>"))
            assertTrue(compContent.contains("<td>£10</td>"))
            assertTrue(compContent.contains("<td>2d</td>"))
            compExec.generatedFilePath?.let { File(it).delete() }

            // 3. Verify in Astro Web Bundle Markdown (which renders face_value in frontmatter and body)
            val astroResult = useCase(BuiltInReports.ASTRO_WEB_BUNDLE_MD)
            assertTrue(astroResult.isSuccess)
            val astroExec = astroResult.getOrThrow()
            val bundleDirPath = assertNotNull(astroExec.generatedDirectoryPath)
            val bundleDir = File(bundleDirPath)

            val md1 = File(bundleDir, "content/items/inv_fv_1.md").readText()
            assertTrue(md1.contains("face_value: \"5d\""))
            assertTrue(md1.contains("- **Face Value**: 5d"))

            val md2 = File(bundleDir, "content/items/inv_fv_2.md").readText()
            assertTrue(md2.contains("face_value: \"£10\""))
            assertTrue(md2.contains("- **Face Value**: £10"))

            val md3 = File(bundleDir, "content/items/inv_fv_3.md").readText()
            assertTrue(md3.contains("face_value: \"2d\""))
            assertTrue(md3.contains("- **Face Value**: 2d"))

            bundleDir.deleteRecursively()

            // 4. Verify in Web Showcase HTML
            val showcaseResult = useCase(BuiltInReports.WEB_SHOWCASE_HTML)
            assertTrue(showcaseResult.isSuccess)
            val showcaseExec = showcaseResult.getOrThrow()
            val showcaseFile = File(assertNotNull(showcaseExec.generatedFilePath))
            val showcaseContent = showcaseFile.readText()
            assertTrue(showcaseContent.contains("data-face-value=\"5d\""))
            assertTrue(showcaseContent.contains("data-face-value=\"£10\""))
            assertTrue(showcaseContent.contains("data-face-value=\"2d\""))
            showcaseFile.delete()
        }

    @Test
    fun testWantlistReportWhenNoWantedItemsExistReturnsEmptyReportWithoutError() =
        runTest {
            // When there are no wanted items in inventory, running Want List report should succeed with 0 items
            // and NOT crash with sqldelight error (no such column: i.status).
            val result = useCase(BuiltInReports.WANTLIST_HTML)
            assertTrue(result.isSuccess)
            val execResult = result.getOrThrow()
            assertEquals(0, execResult.itemCount)
            assertTrue(execResult.renderedContent.contains("Target Items: 0"))
            execResult.generatedFilePath?.let { File(it).delete() }
        }

    @Test
    fun testWantlistReportWithWantedItems() =
        runTest {
            seedSampleInventoryItem(
                invId = "inv_wanted_1",
                refId = "ref_wanted_1",
                title = "Wanted Rare Stamp",
                status = InventoryStatus.WANTED,
            )
            seedSampleInventoryItem(
                invId = "inv_owned_1",
                refId = "ref_owned_1",
                title = "Owned Normal Stamp",
                status = InventoryStatus.OWNED,
            )

            val result = useCase(BuiltInReports.WANTLIST_HTML)
            assertTrue(result.isSuccess)
            val execResult = result.getOrThrow()
            assertEquals(1, execResult.itemCount)
            assertTrue(execResult.renderedContent.contains("Wanted Rare Stamp"))
            assertFalse(execResult.renderedContent.contains("Owned Normal Stamp"))
            execResult.generatedFilePath?.let { File(it).delete() }
        }

    @Test
    fun testGenerateReport_inventoryJsonOutputsValidJsonWithFinancialsAndLocations() =
        runTest {
            seedSampleInventoryItem(
                invId = "inv_json_1",
                refId = "ref_json_1",
                title = "Penny Black 1d",
                catalogCode = "SG 1",
                year = 1840L,
                status = InventoryStatus.OWNED,
                purchasePrice = 250.0,
                currentValue = 450.0,
                locationName = "Safe Deposit Box Alpha",
                quantity = 1,
                certification =
                    org.edranor.omnix.feature.inventory.domain.CertificationDetails(
                        service = "PSE",
                        certNumber = "123456",
                        grade = "VF 80",
                        url = "https://example.com/cert/123456",
                    ),
            )

            val result = useCase(BuiltInReports.FULL_INVENTORY_JSON)
            assertTrue(result.isSuccess, "Full Inventory JSON report generation should succeed")
            val execResult = result.getOrThrow()
            assertEquals(1, execResult.itemCount)

            // Verify parseable RFC 8259 JSON
            val root = Json.parseToJsonElement(execResult.renderedContent).jsonObject
            val metadata = root["metadata"]!!.jsonObject
            assertEquals("Complete Inventory Manifest", metadata["reportName"]!!.jsonPrimitive.content)
            assertEquals("USD", metadata["currency"]!!.jsonObject["code"]!!.jsonPrimitive.content)
            assertEquals(1, metadata["itemCount"]!!.jsonPrimitive.int)

            val summary = root["summary"]!!.jsonObject
            assertEquals(1, summary["totalItems"]!!.jsonPrimitive.int)
            assertEquals(1, summary["totalQuantity"]!!.jsonPrimitive.int)
            assertEquals(450.0, summary["totalCurrentValue"]!!.jsonPrimitive.double)
            assertEquals(250.0, summary["totalPurchaseCost"]!!.jsonPrimitive.double)
            assertEquals(200.0, summary["totalUnrealizedGain"]!!.jsonPrimitive.double)

            val items = root["items"]!!.jsonArray
            assertEquals(1, items.size)
            val item0 = items[0].jsonObject
            assertEquals("inv_json_1", item0["id"]!!.jsonPrimitive.content)
            assertEquals("Penny Black 1d", item0["title"]!!.jsonPrimitive.content)
            assertEquals("SG 1", item0["catalogCode"]!!.jsonPrimitive.content)
            assertEquals("OWNED", item0["status"]!!.jsonPrimitive.content)
            assertEquals("Safe Deposit Box Alpha", item0["location"]!!.jsonPrimitive.content)

            val financials = item0["financials"]!!.jsonObject
            assertEquals(250.0, financials["purchasePrice"]!!.jsonPrimitive.double)
            assertEquals(450.0, financials["currentValue"]!!.jsonPrimitive.double)

            val cert = item0["certification"]!!.jsonObject
            assertEquals(true, cert["isCertified"]!!.jsonPrimitive.boolean)
            assertEquals("PSE", cert["service"]!!.jsonPrimitive.content)
            assertEquals("123456", cert["certNumber"]!!.jsonPrimitive.content)
            assertEquals("VF 80", cert["grade"]!!.jsonPrimitive.content)

            val attributes = item0["attributes"]!!.jsonObject
            assertEquals("Small Crown", attributes["Watermark"]!!.jsonPrimitive.content)

            execResult.generatedFilePath?.let { File(it).delete() }
        }

    @Test
    fun testGenerateReport_inventoryJsonRespectsPrivacyRedaction() =
        runTest {
            seedSampleInventoryItem(
                invId = "inv_json_2",
                refId = "ref_json_2",
                title = "Penny Black 1d Redacted",
                catalogCode = "SG 1",
                year = 1840L,
                status = InventoryStatus.OWNED,
                purchasePrice = 250.0,
                currentValue = 450.0,
                locationName = "Safe Deposit Box Alpha",
                quantity = 1,
                certification =
                    org.edranor.omnix.feature.inventory.domain.CertificationDetails(
                        service = "PSE",
                        certNumber = "123456",
                        grade = "VF 80",
                    ),
            )

            val result =
                useCase(
                    report = BuiltInReports.FULL_INVENTORY_JSON,
                    customParameters =
                        mapOf(
                            "redact_financials" to true,
                            "redact_locations" to true,
                            "redact_cert_numbers" to true,
                            "redact_private_notes" to true,
                        ),
                )
            assertTrue(result.isSuccess)
            val execResult = result.getOrThrow()

            val root = Json.parseToJsonElement(execResult.renderedContent).jsonObject
            val metadata = root["metadata"]!!.jsonObject
            val redacted = metadata["redacted"]!!.jsonObject
            assertEquals(true, redacted["financials"]!!.jsonPrimitive.boolean)
            assertEquals(true, redacted["locations"]!!.jsonPrimitive.boolean)
            assertEquals(true, redacted["certNumbers"]!!.jsonPrimitive.boolean)

            val summary = root["summary"]!!.jsonObject
            assertEquals(0.0, summary["totalPurchaseCost"]!!.jsonPrimitive.double)
            assertEquals(0.0, summary["totalCurrentValue"]!!.jsonPrimitive.double)

            val item0 = root["items"]!!.jsonArray[0].jsonObject
            assertEquals("", item0["location"]!!.jsonPrimitive.content)

            val financials = item0["financials"]!!.jsonObject
            assertEquals(JsonNull, financials["purchasePrice"])

            val cert = item0["certification"]!!.jsonObject
            assertEquals(JsonNull, cert["certNumber"])

            execResult.generatedFilePath?.let { File(it).delete() }
        }

    @Test
    fun testTaxDispositionReportWhenNoSoldItemsExistReturnsEmptyScheduleWithoutError() =
        runTest {
            val result = useCase(BuiltInReports.TAX_DISPOSITION_HTML)
            assertTrue(result.isSuccess)
            val execResult = result.getOrThrow()
            assertEquals(0, execResult.itemCount)
            assertTrue(execResult.renderedContent.contains("No sold items recorded in inventory"))
            execResult.generatedFilePath?.let { File(it).delete() }
        }

    @Test
    fun testTaxDispositionReportWithSoldItems() =
        runTest {
            seedSampleInventoryItem(
                invId = "inv_sold_1",
                refId = "ref_sold_1",
                title = "Penny Black Sold",
                catalogCode = "SG 1 Sold",
                status = InventoryStatus.SOLD,
                purchasePrice = 300.0,
                soldPrice = 550.0,
                soldDate = "2024-03-15",
                soldTo = "John Doe",
                dispositionNotes = "Private collector sale",
                // 550 - (300 + 15 additional)
                realizedGainLoss = 235.0,
            )
            seedSampleInventoryItem(
                invId = "inv_active_1",
                refId = "ref_active_1",
                title = "Active Penny Black",
                catalogCode = "SG 1 Active",
                status = InventoryStatus.OWNED,
            )

            val result = useCase(BuiltInReports.TAX_DISPOSITION_HTML)
            assertTrue(result.isSuccess)
            val execResult = result.getOrThrow()
            assertEquals(1, execResult.itemCount)
            assertTrue(execResult.renderedContent.contains("Penny Black Sold"))
            assertFalse(execResult.renderedContent.contains("Active Penny Black"))
            assertTrue(execResult.renderedContent.contains("John Doe"))
            assertTrue(execResult.renderedContent.contains("Private collector sale"))
            assertTrue(execResult.renderedContent.contains("$550.0"))
            assertTrue(execResult.renderedContent.contains("$235.0"))
            execResult.generatedFilePath?.let { File(it).delete() }
        }

    @Test
    fun testReportTemplateDualCaseResolution() =
        runTest {
            seedSampleInventoryItem(
                invId = "inv_dual_1",
                refId = "ref_dual_1",
                title = "Penny Black Dual",
                catalogCode = "SG 1",
                status = InventoryStatus.OWNED,
                purchasePrice = 100.0,
            )

            val dualTemplate =
                """
                report title="Dual Case Test"
                table
                    column "Format"
                    column "Value"
                    for item in items
                        row ["CAMEL", "CAMEL: {summary.totalItems} | {item.catalogCode}:{item.countryName}:{item.purchasePrice}"]
                        row ["SNAKE", "SNAKE: {summary.total_items} | {item.catalog_code}:{item.country_name}:{item.purchase_price}"]
                    end
                end
                """.trimIndent()

            val customReport =
                ReportDefinitionModel(
                    id = "rep_dual_case",
                    name = "Dual Case Test",
                    reportType = ReportType.CUSTOM,
                    executionMode = ReportExecutionMode.SINGLE_FILE,
                    outputFormat = ReportOutputFormat.CSV,
                    templateContent = dualTemplate,
                )

            val result = useCase(customReport)
            assertTrue(result.isSuccess)
            val execResult = result.getOrThrow()
            val rendered = execResult.renderedContent
            assertTrue(rendered.contains("CAMEL: 1 | SG 1:UK:100.0"))
            assertTrue(rendered.contains("SNAKE: 1 | SG 1:UK:100.0"))
            execResult.generatedFilePath?.let { File(it).delete() }
        }

    @Test
    fun testReportCompletedEventEmitted() =
        runTest {
            val eventBus = org.edranor.omnix.core.events.DefaultOmnixEventBus(this)
            val useCaseWithEvents =
                GenerateReportUseCase(
                    inventoryRepository = inventoryRepository,
                    referenceItemsRepository = referenceItemsRepository,
                    savedDatasetsRepository = savedDatasetsRepository,
                    collectibleSetRepository = collectibleSetRepository,
                    currenciesRepository = currenciesRepository,
                    imageRepository = imageRepository,
                    eventBus = eventBus,
                )

            val emitted = mutableListOf<org.edranor.omnix.core.events.OmnixEvent>()
            val job =
                backgroundScope.launch {
                    eventBus.events.collect { emitted.add(it) }
                }

            val report =
                ReportDefinitionModel(
                    id = "rep_event_test",
                    name = "Event Test Report",
                    reportType = ReportType.CUSTOM,
                    executionMode = ReportExecutionMode.SINGLE_FILE,
                    outputFormat = ReportOutputFormat.CSV,
                    templateContent =
                        """
                        report title="Event Test Report"
                        table
                            column "Header"
                            row ["Data"]
                        end
                        """.trimIndent(),
                    triggerCompletionHooks = true,
                )

            val result = useCaseWithEvents(report)
            assertTrue(result.isSuccess)
            val execResult = result.getOrThrow()
            execResult.generatedFilePath?.let { File(it).delete() }

            assertTrue(
                emitted.any { it is org.edranor.omnix.core.events.OmnixEvent.ReportCompleted && it.reportId == "rep_event_test" && it.success },
            )

            job.cancel()
        }

    @Test
    fun testReportCompletedEventNotEmittedWhenDisabledByDefault() =
        runTest {
            val eventBus = org.edranor.omnix.core.events.DefaultOmnixEventBus(this)
            val useCaseWithEvents =
                GenerateReportUseCase(
                    inventoryRepository = inventoryRepository,
                    referenceItemsRepository = referenceItemsRepository,
                    savedDatasetsRepository = savedDatasetsRepository,
                    collectibleSetRepository = collectibleSetRepository,
                    currenciesRepository = currenciesRepository,
                    imageRepository = imageRepository,
                    eventBus = eventBus,
                )

            val emitted = mutableListOf<org.edranor.omnix.core.events.OmnixEvent>()
            val job =
                backgroundScope.launch {
                    eventBus.events.collect { emitted.add(it) }
                }

            // Defaults to triggerCompletionHooks = false
            val report =
                ReportDefinitionModel(
                    id = "rep_event_test_disabled",
                    name = "Event Disabled Report",
                    reportType = ReportType.CUSTOM,
                    executionMode = ReportExecutionMode.SINGLE_FILE,
                    outputFormat = ReportOutputFormat.CSV,
                    templateContent =
                        """
                        report title="Event Disabled Report"
                        table
                            column "Header"
                            row ["Data"]
                        end
                        """.trimIndent(),
                )

            val result = useCaseWithEvents(report)
            assertTrue(result.isSuccess)
            val execResult = result.getOrThrow()
            execResult.generatedFilePath?.let { File(it).delete() }

            assertTrue(emitted.none { it is org.edranor.omnix.core.events.OmnixEvent.ReportCompleted })

            job.cancel()
        }

    @Test
    fun testReportCompletedEventRuntimeOverride() =
        runTest {
            val eventBus = org.edranor.omnix.core.events.DefaultOmnixEventBus(this)
            val useCaseWithEvents =
                GenerateReportUseCase(
                    inventoryRepository = inventoryRepository,
                    referenceItemsRepository = referenceItemsRepository,
                    savedDatasetsRepository = savedDatasetsRepository,
                    collectibleSetRepository = collectibleSetRepository,
                    currenciesRepository = currenciesRepository,
                    imageRepository = imageRepository,
                    eventBus = eventBus,
                )

            val emitted = mutableListOf<org.edranor.omnix.core.events.OmnixEvent>()
            val job =
                backgroundScope.launch {
                    eventBus.events.collect { emitted.add(it) }
                }

            // Report default is false, but overridden to true at runtime
            val reportDisabled =
                ReportDefinitionModel(
                    id = "rep_override_enabled",
                    name = "Override Enabled",
                    reportType = ReportType.CUSTOM,
                    executionMode = ReportExecutionMode.SINGLE_FILE,
                    outputFormat = ReportOutputFormat.CSV,
                    templateContent =
                        """
                        report title="Override Enabled"
                        table
                            column "Header"
                            row ["Data"]
                        end
                        """.trimIndent(),
                    triggerCompletionHooks = false,
                )

            val result1 = useCaseWithEvents(reportDisabled, triggerCompletionHooksOverride = true)
            assertTrue(result1.isSuccess)
            result1.getOrThrow().generatedFilePath?.let { File(it).delete() }
            assertTrue(
                emitted.any { it is org.edranor.omnix.core.events.OmnixEvent.ReportCompleted && it.reportId == "rep_override_enabled" },
            )

            emitted.clear()

            // Report default is true, but overridden to false at runtime
            val reportEnabled =
                ReportDefinitionModel(
                    id = "rep_override_disabled",
                    name = "Override Disabled",
                    reportType = ReportType.CUSTOM,
                    executionMode = ReportExecutionMode.SINGLE_FILE,
                    outputFormat = ReportOutputFormat.CSV,
                    templateContent =
                        """
                        report title="Override Disabled"
                        table
                            column "Header"
                            row ["Data"]
                        end
                        """.trimIndent(),
                    triggerCompletionHooks = true,
                )

            val result2 = useCaseWithEvents(reportEnabled, triggerCompletionHooksOverride = false)
            assertTrue(result2.isSuccess)
            result2.getOrThrow().generatedFilePath?.let { File(it).delete() }
            assertTrue(emitted.none { it is org.edranor.omnix.core.events.OmnixEvent.ReportCompleted })

            job.cancel()
        }

    @Test
    fun testSortResolutionHierarchy() =
        runTest {
            seedSampleInventoryItem(
                invId = "inv_sort_a",
                refId = "ref_sort_a",
                title = "Alpha Stamp",
                catalogCode = "SG 10",
                currentValue = 100.0,
            )
            seedSampleInventoryItem(
                invId = "inv_sort_b",
                refId = "ref_sort_b",
                title = "Beta Stamp",
                catalogCode = "SG 05",
                currentValue = 300.0,
            )
            seedSampleInventoryItem(
                invId = "inv_sort_c",
                refId = "ref_sort_c",
                title = "Gamma Stamp",
                catalogCode = "SG 01",
                currentValue = 200.0,
            )

            savedDatasetsRepository.saveDataset(
                categoryId = "cat_stamps",
                name = "Catalog Sorted Filter",
                queryString = "title != ''",
                sortQuery = "catalog_code ASC",
            )
            val filterId = savedDatasetsRepository.getSavedDatasets("cat_stamps").first().first().id

            val template =
                """
                report title="Sort Test"
                table
                    column "Title"
                    for item in items
                        row [item.title]
                    end
                end
                """.trimIndent()

            // 1. Template default sortQuery ("title DESC") beats Filter sortQuery ("catalog_code ASC")
            val reportWithSort =
                ReportDefinitionModel(
                    id = "rep_sort_hierarchy_1",
                    name = "Sort Hierarchy Template",
                    reportType = ReportType.CUSTOM,
                    executionMode = ReportExecutionMode.SINGLE_FILE,
                    outputFormat = ReportOutputFormat.CSV,
                    templateContent = template,
                    datasetId = filterId,
                    sortQuery = "title DESC",
                )

            val res1 = useCase(reportWithSort)
            assertTrue(res1.isSuccess)
            val exec1 = res1.getOrThrow()
            assertEquals(listOf("Title", "Gamma Stamp", "Beta Stamp", "Alpha Stamp"), exec1.renderedContent.trim().lines())
            exec1.generatedFilePath?.let { File(it).delete() }

            // 2. Runtime override ("current_value DESC") beats Template default ("title DESC")
            val res2 = useCase(reportWithSort, sortQueryOverride = "current_value DESC")
            assertTrue(res2.isSuccess)
            val exec2 = res2.getOrThrow()
            assertEquals(listOf("Title", "Beta Stamp", "Gamma Stamp", "Alpha Stamp"), exec2.renderedContent.trim().lines())
            exec2.generatedFilePath?.let { File(it).delete() }

            // 3. Filter sortQuery is used when Report sortQuery is null
            val reportWithoutSort =
                ReportDefinitionModel(
                    id = "rep_sort_hierarchy_2",
                    name = "Sort Hierarchy Filter",
                    reportType = ReportType.CUSTOM,
                    executionMode = ReportExecutionMode.SINGLE_FILE,
                    outputFormat = ReportOutputFormat.CSV,
                    templateContent = template,
                    datasetId = filterId,
                    sortQuery = null,
                )

            val res3 = useCase(reportWithoutSort)
            assertTrue(res3.isSuccess)
            val exec3 = res3.getOrThrow()
            assertEquals(listOf("Title", "Gamma Stamp", "Beta Stamp", "Alpha Stamp"), exec3.renderedContent.trim().lines())
            exec3.generatedFilePath?.let { File(it).delete() }

            // 4. Runtime sortQueryOverride = "catalog_code DESC" overrides both
            val res4 = useCase(reportWithoutSort, sortQueryOverride = "catalog_code DESC")
            assertTrue(res4.isSuccess)
            val exec4 = res4.getOrThrow()
            assertEquals(listOf("Title", "Alpha Stamp", "Beta Stamp", "Gamma Stamp"), exec4.renderedContent.trim().lines())
            exec4.generatedFilePath?.let { File(it).delete() }
        }

    @Test
    fun testSetReportTargetScopeAndCompletionContext() =
        runTest {
            seedSampleReferenceItem(
                refId = "ref_wilding_1",
                title = "Wilding 1d",
                catalogCode = "SG W1",
            )
            seedSampleReferenceItem(
                refId = "ref_wilding_2",
                title = "Wilding 2d",
                catalogCode = "SG W2",
            )

            // ref_wilding_1 is OWNED in inventory
            seedSampleInventoryItem(
                invId = "inv_wilding_1",
                refId = "ref_wilding_1",
                title = "Wilding 1d",
                catalogCode = "SG W1",
                currentValue = 50.0,
            )
            // ref_wilding_2 has NO inventory item -> will be MISSING

            val setModel =
                org.edranor.omnix.feature.catalog.domain.CollectibleSetModel(
                    id = "set_wilding_test",
                    categoryId = "cat_stamps",
                    name = "Wilding Series",
                    setType = "SERIES",
                    expectedItemsCount = 2,
                )
            collectibleSetRepository.saveSet(setModel)
            collectibleSetRepository.setItems("set_wilding_test", listOf("ref_wilding_1", "ref_wilding_2"))

            val template =
                """
                report title="{set.name}"
                kpi_grid columns=3
                    kpi "Completeness", value="{set.completenessPercentage}%"
                    kpi "Owned", value=set.ownedCount
                    kpi "Missing", value=set.missingCount
                end
                table
                    column "Title"
                    column "Status"
                    for item in items
                        row [item.title, item.status]
                    end
                end
                """.trimIndent()

            val setReport =
                ReportDefinitionModel(
                    id = "rep_set_scope",
                    name = "Set Checklist",
                    reportType = ReportType.CUSTOM,
                    executionMode = ReportExecutionMode.SINGLE_FILE,
                    outputFormat = ReportOutputFormat.CSV,
                    templateContent = template,
                    targetType = ReportTargetType.SET,
                    targetSetId = "set_wilding_test",
                )

            val result = useCase(setReport)
            assertTrue(result.isSuccess)
            val execResult = result.getOrThrow()
            val rendered = execResult.renderedContent.trim()
            assertTrue(rendered.contains("Wilding Series"))
            assertTrue(rendered.contains("50"))
            assertTrue(rendered.contains("Owned") && rendered.contains("Missing"))
            assertTrue(rendered.contains("Wilding 1d,OWNED"))
            assertTrue(rendered.contains("Wilding 2d,MISSING"))
            execResult.generatedFilePath?.let { File(it).delete() }

            // Runtime sort override should re-order items in the set
            val sortedResult = useCase(setReport, sortQueryOverride = "title DESC")
            assertTrue(sortedResult.isSuccess)
            val sortedExec = sortedResult.getOrThrow()
            val sortedRendered = sortedExec.renderedContent.trim()
            assertTrue(sortedRendered.indexOf("Wilding 2d") < sortedRendered.indexOf("Wilding 1d"))
            sortedExec.generatedFilePath?.let { File(it).delete() }
        }

    @Test
    fun testAllSetsReportTargetScope() =
        runTest {
            seedSampleReferenceItem(
                refId = "ref_all_1",
                title = "Set 1 Item",
                catalogCode = "A1",
            )
            seedSampleReferenceItem(
                refId = "ref_all_2",
                title = "Set 2 Item",
                catalogCode = "B1",
            )

            val set1 =
                org.edranor.omnix.feature.catalog.domain.CollectibleSetModel(
                    id = "set_all_1",
                    categoryId = "cat_stamps",
                    name = "First Set",
                )
            val set2 =
                org.edranor.omnix.feature.catalog.domain.CollectibleSetModel(
                    id = "set_all_2",
                    categoryId = "cat_stamps",
                    name = "Second Set",
                )
            collectibleSetRepository.saveSet(set1)
            collectibleSetRepository.saveSet(set2)
            collectibleSetRepository.setItems("set_all_1", listOf("ref_all_1"))
            collectibleSetRepository.setItems("set_all_2", listOf("ref_all_2"))

            val template =
                """
                report title="All Sets Overview"
                table
                    column "Set"
                    column "Item"
                    for s in sets
                        for item in s.items
                            row [s.name, item.title]
                        end
                    end
                end
                """.trimIndent()

            val allSetsReport =
                ReportDefinitionModel(
                    id = "rep_all_sets_scope",
                    name = "All Sets Overview",
                    reportType = ReportType.CUSTOM,
                    executionMode = ReportExecutionMode.SINGLE_FILE,
                    outputFormat = ReportOutputFormat.CSV,
                    templateContent = template,
                    targetType = ReportTargetType.ALL_SETS,
                )

            val result = useCase(allSetsReport)
            assertTrue(result.isSuccess)
            val execResult = result.getOrThrow()
            val rendered = execResult.renderedContent.trim()
            assertTrue(rendered.contains("First Set") && rendered.contains("Second Set"))
            assertTrue(rendered.contains("Set 1 Item") && rendered.contains("Set 2 Item"))
            execResult.generatedFilePath?.let { File(it).delete() }
        }

    @Test
    fun testStockBookLabelsReport_defaultGeneration() =
        runTest {
            seedSampleInventoryItem(
                title = "Penny Red Plate 77",
                catalogCode = "SG 43",
                locationName = "Stock Book Alpha - Row 1",
            )

            val result = useCase(BuiltInReports.STOCK_BOOK_LABELS_HTML)
            assertTrue(result.isSuccess)

            val execResult = result.getOrThrow()
            assertEquals(ReportOutputFormat.HTML, execResult.outputFormat)
            val rendered = execResult.renderedContent

            assertTrue(rendered.contains("Stock Book Row & Pocket Labels"))
            assertTrue(rendered.contains("195"))
            assertTrue(rendered.contains("18"))
            assertTrue(rendered.contains("SG 43"))
            assertTrue(rendered.contains("Penny Red Plate 77"))
            assertTrue(rendered.contains("Stock Book Alpha - Row 1"))
            assertTrue(rendered.contains("stockbook-strip"))

            execResult.generatedFilePath?.let { File(it).delete() }
        }

    @Test
    fun testStockBookLabelsReport_customRowWidthAndQr() =
        runTest {
            seedSampleInventoryItem(
                title = "Seahorses 10s",
                catalogCode = "SG 412",
                locationName = "Dealer Card 102",
                currentValue = 250.0,
            )

            val result =
                useCase(
                    report = BuiltInReports.STOCK_BOOK_LABELS_HTML,
                    customParameters =
                        mapOf(
                            "row_width" to 130.0,
                            "strip_height_mm" to 22.0,
                            "items_per_row" to 3,
                            "show_pricing" to true,
                            "show_qr" to true,
                        ),
                )
            assertTrue(result.isSuccess)

            val execResult = result.getOrThrow()
            val rendered = execResult.renderedContent

            assertTrue(rendered.contains("130"))
            assertTrue(rendered.contains("22"))
            assertTrue(rendered.contains("SG 412"))
            assertTrue(rendered.contains("250"))
            assertTrue(rendered.contains("<svg"))

            execResult.generatedFilePath?.let { File(it).delete() }
        }

    @Test
    fun testStockBookLabelsReport_cardsMode() =
        runTest {
            seedSampleInventoryItem(
                title = "Jubilee 1s Green",
                catalogCode = "SG 211",
            )

            val result =
                useCase(
                    report = BuiltInReports.STOCK_BOOK_LABELS_HTML,
                    customParameters =
                        mapOf(
                            "layout_style" to "cards",
                        ),
                )
            assertTrue(result.isSuccess)

            val execResult = result.getOrThrow()
            val rendered = execResult.renderedContent

            assertTrue(rendered.contains("stockbook-card"))
            assertTrue(rendered.contains("SG 211"))

            execResult.generatedFilePath?.let { File(it).delete() }
        }

    @Test
    fun testStockBookLabelsReport_pdfFormat() =
        runTest {
            seedSampleInventoryItem(
                title = "King George VI",
                catalogCode = "GB 476",
                faceValue = "2/6",
                year = 1939L,
                locationName = "Stock Book 1 - Page 2",
            )

            val pdfReport =
                BuiltInReports.STOCK_BOOK_LABELS_HTML.copy(
                    outputFormat = ReportOutputFormat.PDF,
                )

            val result = useCase(pdfReport)
            assertTrue(result.isSuccess)

            val execResult = result.getOrThrow()
            assertEquals(ReportOutputFormat.PDF, execResult.outputFormat)
            val generatedFile = execResult.generatedFilePath?.let { File(it) }
            assertNotNull(generatedFile)
            assertTrue(generatedFile.exists())
            assertTrue(generatedFile.length() > 500)

            generatedFile.delete()
        }

    @Test
    fun testReportGenerationWithPluginExporterOutputFormat() =
        runTest {
            seedSampleInventoryItem()

            val scriptFile = File.createTempFile("test_react_exporter", ".py")
            scriptFile.writeText(
                """
                import sys, json
                input_data = sys.stdin.read()
                report_json = json.loads(input_data)
                
                out_path = None
                if '--out' in sys.argv:
                    out_idx = sys.argv.index('--out')
                    if out_idx + 1 < len(sys.argv):
                        out_path = sys.argv[out_idx + 1]
                
                output_content = "import React from 'react';\n\nexport const GeneratedShowcase: React.FC = () => {\n  return <div>Item Count: " + str(len(report_json.get('items', []))) + "</div>;\n};\n"
                
                if out_path:
                    with open(out_path, 'w') as f:
                        f.write(output_content)
                else:
                    print(output_content)
                """.trimIndent(),
            )
            scriptFile.deleteOnExit()

            val pluginTool =
                org.edranor.omnix.core.domain.tools.CustomTool(
                    id = "test_react_exporter",
                    name = "React TSX Component Exporter",
                    type = org.edranor.omnix.core.domain.tools.CustomToolType.LOCAL_PLUGIN,
                    hook = org.edranor.omnix.core.domain.tools.ToolHook.REPORT_EXPORTER,
                    outputExtension = ".tsx",
                    path = testPythonExecutable,
                    arguments = "\"${scriptFile.absolutePath}\"",
                )
            customToolsManager.saveTools(listOf(pluginTool))

            val pluginReport =
                ReportDefinitionModel(
                    id = "rep_plugin_test",
                    name = "Plugin Component Showcase",
                    reportType = ReportType.CUSTOM,
                    executionMode = ReportExecutionMode.SINGLE_FILE,
                    outputFormat = ReportOutputFormat.PLUGIN,
                    templateContent = "report title=\"Plugin Test\"\ntable\ncolumn \"Title\"\nfor item in items\nrow [item.title]\nend\nend\n",
                    parametersSchema = injectSupportedFormatKeys("{}", listOf("PLUGIN:test_react_exporter")),
                )

            val result = useCase(pluginReport)
            assertTrue(result.isSuccess, "Report execution with PLUGIN output format should succeed")

            val execResult = result.getOrThrow()
            assertEquals(ReportOutputFormat.PLUGIN, execResult.outputFormat)
            val filePath = assertNotNull(execResult.generatedFilePath)
            assertTrue(filePath.endsWith(".tsx"), "Generated file should have .tsx extension, got $filePath")

            val file = File(filePath)
            assertTrue(file.exists())
            val content = file.readText()
            assertTrue(content.contains("import React from 'react'"))
            assertTrue(content.contains("Item Count: 1"))

            file.delete()
            scriptFile.delete()
        }

    @Test
    fun testReportGenerationWithPluginIdOverride() =
        runTest {
            seedSampleInventoryItem()

            val scriptFile = File.createTempFile("test_plugin_override", ".py")
            scriptFile.writeText(
                """
                import sys, json
                print("// Generated via plugin override")
                """.trimIndent(),
            )
            scriptFile.deleteOnExit()

            val pluginTool =
                org.edranor.omnix.core.domain.tools.CustomTool(
                    id = "override_exporter",
                    name = "Override Exporter",
                    type = org.edranor.omnix.core.domain.tools.CustomToolType.LOCAL_PLUGIN,
                    outputExtension = ".tsx",
                    path = testPythonExecutable,
                    arguments = "\"${scriptFile.absolutePath}\"",
                )
            customToolsManager.saveTools(listOf(pluginTool))

            val coreReport =
                ReportDefinitionModel(
                    id = "rep_core_override",
                    name = "Core Report With Override",
                    reportType = ReportType.CUSTOM,
                    executionMode = ReportExecutionMode.SINGLE_FILE,
                    outputFormat = ReportOutputFormat.PLUGIN,
                    templateContent = "report title=\"Core\"\ntable\ncolumn \"Title\"\nfor item in items\nrow [item.title]\nend\nend\n",
                )

            val result = useCase(coreReport, pluginIdOverride = "override_exporter")
            assertTrue(result.isSuccess, "Report execution with plugin override should succeed")

            val execResult = result.getOrThrow()
            val filePath = assertNotNull(execResult.generatedFilePath)
            assertTrue(filePath.endsWith(".tsx"))

            val file = File(filePath)
            assertTrue(file.exists())
            assertTrue(file.readText().contains("// Generated via plugin override"))

            file.delete()
            scriptFile.delete()
        }

    @Test
    fun testPluginReportInheritsBundledExtensionWhenToolExtensionIsNull() =
        runTest {
            seedSampleInventoryItem()

            val scriptFile = File.createTempFile("test_plugin_bundled_ext", ".py")
            scriptFile.writeText(
                """
                print("// Generated via bundled extension fallback")
                """.trimIndent(),
            )
            scriptFile.deleteOnExit()

            // CustomTool saved in settings without outputExtension (legacy/migrated state)
            val legacyTool =
                org.edranor.omnix.core.domain.tools.CustomTool(
                    id = "builtin_react_exporter",
                    name = "React TSX Component",
                    type = org.edranor.omnix.core.domain.tools.CustomToolType.LOCAL_PLUGIN,
                    hook = org.edranor.omnix.core.domain.tools.ToolHook.REPORT_EXPORTER,
                    outputExtension = null,
                    path = testPythonExecutable,
                    arguments = "\"${scriptFile.absolutePath}\"",
                )
            customToolsManager.saveTools(listOf(legacyTool))

            val pluginReport =
                ReportDefinitionModel(
                    id = "rep_react_test",
                    name = "React Showcase",
                    reportType = ReportType.CUSTOM,
                    executionMode = ReportExecutionMode.SINGLE_FILE,
                    outputFormat = ReportOutputFormat.PLUGIN,
                    templateContent = "report title=\"React\"\ntable\ncolumn \"Title\"\nfor item in items\nrow [item.title]\nend\nend\n",
                    parametersSchema = injectSupportedFormatKeys("{}", listOf("PLUGIN:builtin_react_exporter")),
                )

            val result = useCase(pluginReport)
            assertTrue(result.isSuccess, "Report execution should succeed")

            val execResult = result.getOrThrow()
            val filePath = assertNotNull(execResult.generatedFilePath)
            assertTrue(
                filePath.endsWith(".tsx"),
                "Generated file should inherit .tsx from bundled plugin definition instead of defaulting to .txt, got $filePath",
            )

            val file = File(filePath)
            if (file.exists()) {
                file.delete()
            }
            scriptFile.delete()
        }

    @Test
    fun testSysRepCompletionChecklistGeneratesCleanHtmlWithoutQuestionMarksOrUnexpandedPlaceholders() =
        runTest {
            seedSampleReferenceItem(
                refId = "ref_penny_black",
                title = "Penny Black",
                catalogCode = "SG:1",
                year = 1840L,
                faceValue = "£5",
            )
            seedSampleReferenceItem(
                refId = "ref_twopence_blue",
                title = "Two Pence Blue",
                catalogCode = "SG:2",
                year = 1840L,
                faceValue = "2d",
            )
            // Seed one owned inventory item linked to ref_penny_black
            seedSampleInventoryItem(
                invId = "inv_penny_1",
                refId = "ref_penny_black",
                title = "Penny Black",
                catalogCode = "SG:1",
                status = InventoryStatus.OWNED,
                faceValue = "£5",
            )

            val baseReport = BuiltInReports.COMPLETION_CHECKLIST_HTML
            val report =
                baseReport.copy(
                    outputFormat = ReportOutputFormat.HTML,
                    templateContent =
                        """
                        report title="Catalog Completion & Gap Checklist", mode="document"
                        footer "Generated: {report.generatedAt} | Page {page_number} of {total_pages}", font="Helvetica", size=8.0, align="right"
                        table density="compact", zebra=true
                            column "Catalog Code", align="left", width=14%
                            column "Year", align="center", width=8%
                            column "Face Value", align="left", width=10%
                            column "Title", align="left", width=30%
                            column "Country", align="left", width=14%
                            column "Status", align="center", width=12%
                            column "Condition", align="left", width=12%
                            for item in items
                                row [item.catalogCode, item.issueYear, if_empty(item.faceValue, "—"), item.title, if_empty(item.countryName, "—"), item.status, if_empty(item.conditionName, "—")]
                            end
                        end
                        """.trimIndent(),
                )

            val result = useCase(report)
            assertTrue(result.isSuccess, "Completion checklist generation should succeed: ${result.exceptionOrNull()?.message}")

            val execResult = result.getOrThrow()
            val filePath = assertNotNull(execResult.generatedFilePath)
            val file = File(filePath)
            assertTrue(file.exists())
            val html = file.readText()

            // Verify footer placeholders are expanded
            assertTrue(html.contains("Page 1 of 1"), "Footer should expand to 'Page 1 of 1', got:\n$html")
            assertFalse(html.contains("{page_number}"), "Footer should not have literal {page_number}")
            assertFalse(html.contains("{total_pages}"), "Footer should not have literal {total_pages}")
            assertFalse(html.contains("{PAGE_NUMBER}"), "Footer should not have literal {PAGE_NUMBER}")
            assertFalse(html.contains("{TOTAL_PAGES}"), "Footer should not have literal {TOTAL_PAGES}")

            // Verify face values, country, condition are cleanly rendered
            assertTrue(html.contains("£5"), "Face value £5 should be preserved without encoding corruption")
            assertTrue(html.contains("SG:1"))
            assertTrue(html.contains("SG:2"))
            assertTrue(html.contains("Very Fine"), "Owned item condition should be rendered")
            assertTrue(html.contains("—"), "Missing item condition or empty country should render em-dash '—'")

            file.delete()
        }

    @Test
    fun testIsLargeReportThresholds() {
        // GLOBAL target type threshold is 100
        assertTrue(useCase.isLargeReport(ReportTargetType.GLOBAL, 100))
        assertTrue(useCase.isLargeReport(ReportTargetType.GLOBAL, 150))
        assertFalse(useCase.isLargeReport(ReportTargetType.GLOBAL, 99))
        assertFalse(useCase.isLargeReport(ReportTargetType.GLOBAL, 0))

        // ALL_SETS target type threshold is 100
        assertTrue(useCase.isLargeReport(ReportTargetType.ALL_SETS, 100))
        assertFalse(useCase.isLargeReport(ReportTargetType.ALL_SETS, 99))

        // SET and other target types threshold is 500
        assertTrue(useCase.isLargeReport(ReportTargetType.SET, 500))
        assertTrue(useCase.isLargeReport(ReportTargetType.SET, 1200))
        assertFalse(useCase.isLargeReport(ReportTargetType.SET, 499))
        assertFalse(useCase.isLargeReport(ReportTargetType.SET, 100))

        // PAGE_SET threshold is 500
        assertTrue(useCase.isLargeReport(ReportTargetType.PAGE_SET, 500))
        assertFalse(useCase.isLargeReport(ReportTargetType.PAGE_SET, 499))

        // SET with targetSetId = null or blank triggers wide-scope threshold (100)
        assertTrue(useCase.isLargeReport(ReportTargetType.SET, 100, targetSetId = null))
        assertTrue(useCase.isLargeReport(ReportTargetType.SET, 100, targetSetId = ""))
        assertFalse(useCase.isLargeReport(ReportTargetType.SET, 99, targetSetId = null))
        assertTrue(useCase.isLargeReport(ReportTargetType.SET, 4615, targetSetId = null))

        // SET with explicit targetSetId requires regular large report threshold (500)
        assertFalse(useCase.isLargeReport(ReportTargetType.SET, 100, targetSetId = "set_1"))
        assertTrue(useCase.isLargeReport(ReportTargetType.SET, 500, targetSetId = "set_1"))

        // When warningEnabled = false, never warns
        assertFalse(useCase.isLargeReport(ReportTargetType.GLOBAL, 5000, null, warningEnabled = false))
        assertFalse(useCase.isLargeReport(ReportTargetType.SET, 5000, "set_1", warningEnabled = false))

        // Custom threshold override
        assertTrue(useCase.isLargeReport(ReportTargetType.SET, 250, "set_1", customThreshold = 250))
        assertFalse(useCase.isLargeReport(ReportTargetType.SET, 249, "set_1", customThreshold = 250))
        assertFalse(useCase.isLargeReport(ReportTargetType.SET, 500, "set_1", customThreshold = 1000))
        assertTrue(useCase.isLargeReport(ReportTargetType.SET, 1000, "set_1", customThreshold = 1000))
    }

    @Test
    fun testCountReportItemsGlobal() =
        runTest {
            val report =
                ReportDefinitionModel(
                    id = "test_count_report",
                    code = "TEST_COUNT",
                    name = "Test Count Report",
                    description = "",
                    reportType = ReportType.INVENTORY,
                    executionMode = ReportExecutionMode.SINGLE_FILE,
                    outputFormat = ReportOutputFormat.TEXT,
                    templateContent = "report \"Count\"\ntext \"Test\"\nend",
                    isSystem = false,
                    targetType = ReportTargetType.GLOBAL,
                )

            val initialCount = useCase.countReportItems(report)
            assertEquals(0, initialCount)
            seedSampleInventoryItem()
            val seededCount = useCase.countReportItems(report)
            assertEquals(1, seededCount)
        }

    @Test
    fun testCountReportItemsCompletionChecklistEvaluatesReferenceCatalogItems() =
        runTest {
            // Seed reference items without any inventory items
            seedSampleReferenceItem(
                refId = "ref_chk_1",
                title = "Checklist Stamp 1",
                catalogCode = "CHK:001",
                year = 1920L,
            )
            seedSampleReferenceItem(
                refId = "ref_chk_2",
                title = "Checklist Stamp 2",
                catalogCode = "CHK:002",
                year = 1921L,
            )
            seedSampleReferenceItem(
                refId = "ref_chk_3",
                title = "Checklist Stamp 3",
                catalogCode = "CHK:003",
                year = 1922L,
            )

            // When no inventory items exist, completion checklist should count catalog reference items (3), not 0
            val countWithoutSet = useCase.countReportItems(BuiltInReports.COMPLETION_CHECKLIST_HTML)
            assertEquals(3, countWithoutSet, "Completion checklist should count reference catalog items when no set is specified")

            // Global override should also count reference items
            val countGlobal =
                useCase.countReportItems(
                    BuiltInReports.COMPLETION_CHECKLIST_HTML,
                    targetTypeOverride = ReportTargetType.GLOBAL,
                )
            assertEquals(3, countGlobal, "Completion checklist with GLOBAL targetType should count reference catalog items")

            // Even when 1 inventory item is seeded, checklist total remains at least the 3 reference items
            seedSampleInventoryItem(
                invId = "inv_chk_1",
                refId = "ref_chk_1",
                title = "Checklist Stamp 1",
                catalogCode = "CHK:001",
                status = InventoryStatus.OWNED,
            )
            val countWithInventory = useCase.countReportItems(BuiltInReports.COMPLETION_CHECKLIST_HTML)
            assertEquals(3, countWithInventory, "Completion checklist item count should reflect all catalog items in scope")
        }

    @Test
    fun testReportThemeSettingsRespectedDuringGeneration() =
        runTest {
            seedSampleInventoryItem(
                invId = "inv_theme_1",
                refId = "ref_theme_1",
                title = "Penny Black",
                catalogCode = "SG 1",
            )

            val reportWithoutTheme =
                ReportDefinitionModel(
                    id = "custom_test_no_theme",
                    name = "Theme Test",
                    outputFormat = ReportOutputFormat.HTML,
                    templateContent =
                        """
                        report title="Theme Test", mode="document"
                        paragraph "Testing theme defaults"
                        """.trimIndent(),
                )

            // Default theme set to classic_parchment (#8b0000)
            settingsRepository.updateDefaultReportTheme("classic_parchment")
            val res1 = useCase(reportWithoutTheme).getOrThrow()
            assertTrue(res1.renderedContent.contains("--accent-color: #8b0000"))
            res1.generatedFilePath?.let { File(it).delete() }

            val reportWithTheme =
                ReportDefinitionModel(
                    id = "custom_test_explicit",
                    name = "Theme Explicit",
                    outputFormat = ReportOutputFormat.HTML,
                    templateContent =
                        """
                        report title="Theme Explicit", mode="document", theme="compact_ledger"
                        paragraph "Testing explicit theme"
                        """.trimIndent(),
                )

            // When override = false, template's theme compact_ledger (#1b4965) is preserved
            settingsRepository.updateOverrideReportTemplateTheme(false)
            val res2 = useCase(reportWithTheme).getOrThrow()
            assertTrue(res2.renderedContent.contains("--accent-color: #1b4965"))
            res2.generatedFilePath?.let { File(it).delete() }

            // When override = true, default theme classic_parchment (#8b0000) overrides template theme
            settingsRepository.updateOverrideReportTemplateTheme(true)
            val res3 = useCase(reportWithTheme).getOrThrow()
            assertTrue(res3.renderedContent.contains("--accent-color: #8b0000"))
            res3.generatedFilePath?.let { File(it).delete() }
        }

    @Test
    fun mapInventoryItemToContextDerivesReplacementFromPreferredCatalogBaselineAndResale() {
        val ref =
            org.edranor.omnix.feature.catalog.domain.ReferenceItemModel(
                id = "ref_gb461",
                title = "King George VI",
                categoryId = org.edranor.omnix.feature.catalog.domain.CategoryId("cat_stamps"),
                countryId = org.edranor.omnix.feature.catalog.domain.CountryId("country_gb"),
            )
        val inv =
            InventoryItemModel(
                id = "inv_gb461",
                referenceItemId = "ref_gb461",
                conditionId = null,
                status = InventoryStatus.OWNED,
                customAttributes = "{}",
                conditionCode = "Used",
                financialDetails =
                    org.edranor.omnix.feature.inventory.domain.FinancialDetails(
                        currentValue = 5.0,
                        currency = "GBP",
                    ),
            )
        val details =
            org.edranor.omnix.feature.inventory.domain.InventoryItemDetailsModel(
                inventoryItem = inv,
                referenceItem = ref,
            )
        val valuationContext =
            GenerateReportUseCase.ReportValuationContext(
                replacementSettings =
                    org.edranor.omnix.feature.valuation.domain.ResolvedReplacementSettings(
                        databaseDefault =
                            org.edranor.omnix.feature.valuation.domain.ReplacementDefaults(
                                multiplier = 1.5,
                                floor = 0.10,
                                useCatalogBaseline = true,
                                catalogPercent = 30.0,
                            ),
                        appDefault =
                            org.edranor.omnix.feature.valuation.domain.ReplacementDefaults(
                                multiplier = 1.5,
                                floor = 0.10,
                            ),
                        hasDatabaseOverride = true,
                    ),
                baselinesByRefId =
                    mapOf(
                        "ref_gb461" to
                            listOf(
                                org.edranor.omnix.feature.valuation.domain.CatalogBaselineModel(
                                    id = "b_afa",
                                    referenceItemId = "ref_gb461",
                                    marketState = "used",
                                    catalogValue = 40.0,
                                    currencyCode = "GBP",
                                    catalogSource = "AFA 2026",
                                ),
                                org.edranor.omnix.feature.valuation.domain.CatalogBaselineModel(
                                    id = "b_sg15",
                                    referenceItemId = "ref_gb461",
                                    marketState = "used",
                                    catalogValue = 60.0,
                                    currencyCode = "GBP",
                                    catalogSource = "Stanley Gibbons 2015",
                                ),
                                org.edranor.omnix.feature.valuation.domain.CatalogBaselineModel(
                                    id = "b_sg16",
                                    referenceItemId = "ref_gb461",
                                    marketState = "used",
                                    catalogValue = 70.0,
                                    currencyCode = "GBP",
                                    catalogSource = "Stanley Gibbons 2016",
                                ),
                            ),
                    ),
                ratesToBase = mapOf("GBP" to 1.0),
                publishers =
                    listOf(
                        org.edranor.omnix.feature.catalog.domain.PublisherModel(
                            id = "pub_sg",
                            name = "Stanley Gibbons",
                            code = "SG",
                            isPricingCatalog = true,
                        ),
                    ),
                categories =
                    listOf(
                        org.edranor.omnix.feature.referencedata.domain.CategoryModel(
                            id = "cat_stamps",
                            code = "ST",
                            name = "Stamps",
                        ),
                    ),
                countryDefaultCatalogs =
                    listOf(
                        org.edranor.omnix.feature.referencedata.domain.CountryDefaultCatalog(
                            countryId = "country_gb",
                            categoryId = "cat_stamps",
                            publisherId = "pub_sg",
                        ),
                    ),
            )

        val mapped =
            useCase.mapInventoryItemToContext(
                details = details,
                defaultCategoryName = "Stamps",
                redactFinancials = false,
                redactLocations = false,
                redactCertNumbers = false,
                redactPrivateNotes = false,
                valuationContext = valuationContext,
            )

        // 30% of Stanley Gibbons 2016 (£70.00) = £21.00 beats 1.5x resale (£5.00 * 1.5 = £7.50)
        assertEquals(21.0, mapped["replacementValue"] as Double, 0.01)

        // With conditionId = 42 mapped to 0.5x multiplier: 30% * £70.00 * 0.5 = £10.50
        val faultyInv = inv.copy(conditionId = 42L)
        val faultyMapped =
            useCase.mapInventoryItemToContext(
                details = details.copy(inventoryItem = faultyInv),
                defaultCategoryName = "Stamps",
                redactFinancials = false,
                redactLocations = false,
                redactCertNumbers = false,
                redactPrivateNotes = false,
                valuationContext = valuationContext.copy(conditionMultipliersById = mapOf(42L to 0.5)),
            )
        assertEquals(10.5, faultyMapped["replacementValue"] as Double, 0.01)
    }
}

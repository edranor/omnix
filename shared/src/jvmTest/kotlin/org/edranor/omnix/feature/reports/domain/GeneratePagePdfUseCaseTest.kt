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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.edranor.omnix.core.utils.PlatformProcessLauncher
import org.edranor.omnix.data.repository.SettingsRepository
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.catalog.data.ReferenceItemsRepository
import org.edranor.omnix.feature.reports.data.PageSetRepository
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class GeneratePagePdfUseCaseTest {
    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var driver: JdbcSqliteDriver
    private lateinit var database: OmnixDatabase
    private lateinit var pageSetRepository: PageSetRepository
    private lateinit var settingsRepository: SettingsRepository
    private lateinit var useCase: GeneratePagePdfUseCase

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        OmnixDatabase.Schema.create(driver)
        database = OmnixDatabase(driver)

        database.collectiblesQueries.insertCategory("cat1", "stamps", "Stamps", "[]", "[]", null)
        database.collectiblesQueries.insertReferenceItem(
            id = "item1",
            category_id = "cat1",
            country_id = null,
            title = "Test Item",
            issue_year = 2020,
            issue_date = "2020-01-01",
            issue_date_num = 20200101L,
            face_value = "1.0",
            face_value_num = 1.0,
            denomination_id = null,
            data_source_id = null,
            data_source_item_id = "t1",
            details = "{}",
        )

        pageSetRepository = PageSetRepository(database, testDispatcher)
        val referenceItemsRepository = ReferenceItemsRepository(database, driver, testDispatcher)
        settingsRepository = SettingsRepository(com.russhwolf.settings.MapSettings())
        val albumEasyGenerator = AlbumEasyGenerator(referenceItemsRepository, settingsRepository)
        val directPdfGenerator = DirectPdfGenerator()

        useCase = GeneratePagePdfUseCase(pageSetRepository, settingsRepository, albumEasyGenerator, directPdfGenerator)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun testGeneratePagePdf_generatesNativePdfWithoutExternalExecutable() =
        runTest(testDispatcher) {
            val tempDir =
                java.io.File(
                    System.getProperty("java.io.tmpdir"),
                    "omnix_pdf_uc_test_${System.currentTimeMillis()}",
                ).apply { mkdirs() }
            settingsRepository.updateAlbumEasyOutputLocation(tempDir.absolutePath)

            val pageSet =
                PageSetModel(
                    id = "album1",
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
                )
            pageSetRepository.insertPageSet(pageSet)
            val page =
                PageModel(
                    id = "page1",
                    pageSetId = "album1",
                    sequence = 1L,
                    name = "Page 1",
                    datasetId = null,
                    templateFilename = null,
                )
            pageSetRepository.insertPage(page)

            val result = useCase.generatePagePdf(pageSet, "page1")
            assertTrue(result.success, "Expected native PDF generation to succeed: ${result.message}")
            assertNotNull(result.pdfFilePath)
            assertTrue(java.io.File(result.pdfFilePath).exists())

            tempDir.deleteRecursively()
        }

    @Test
    fun testGeneratePagePdf_launchesUrlDirectlyInsteadOfTextEditor() =
        runTest(testDispatcher) {
            val tempDir =
                java.io.File(
                    System.getProperty("java.io.tmpdir"),
                    "omnix_pdf_url_test_${System.currentTimeMillis()}",
                ).apply { mkdirs() }
            settingsRepository.updateAlbumEasyOutputLocation(tempDir.absolutePath)

            val pageSet =
                PageSetModel(
                    id = "album_url_test",
                    name = "URL Test Set",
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
                )
            pageSetRepository.insertPageSet(pageSet)
            val page =
                PageModel(
                    id = "page_url",
                    pageSetId = "album_url_test",
                    sequence = 1L,
                    name = "Page URL",
                    datasetId = null,
                    templateFilename = null,
                )
            pageSetRepository.insertPage(page)

            val fakeLauncher = FakeProcessLauncher()
            val referenceItemsRepository = ReferenceItemsRepository(database, driver, testDispatcher)
            val customUseCase =
                GeneratePagePdfUseCase(
                    pageSetRepository = pageSetRepository,
                    settingsRepository = settingsRepository,
                    albumEasyGenerator = AlbumEasyGenerator(referenceItemsRepository, settingsRepository),
                    directPdfGenerator = DirectPdfGenerator(),
                    processLauncher = fakeLauncher,
                )

            val result = customUseCase.generatePagePdf(pageSet, "page_url")
            assertTrue(result.success)
            assertTrue(
                fakeLauncher.launchedUrls.any { it.startsWith("file://") && it.endsWith(".pdf") && it.contains("URL_Test_Set_Page_1") },
                "Should invoke launchUrl with file URL so that in-app viewer opens instead of app picker",
            )
            assertTrue(
                fakeLauncher.launchedEditors.isEmpty(),
                "Should not invoke launchTextEditor when launchUrl succeeds",
            )

            tempDir.deleteRecursively()
        }

    @Test
    fun testGeneratePagePdf_fallsBackToTextEditorWhenUrlLaunchFails() =
        runTest(testDispatcher) {
            val tempDir =
                java.io.File(
                    System.getProperty("java.io.tmpdir"),
                    "omnix_pdf_fallback_test_${System.currentTimeMillis()}",
                ).apply { mkdirs() }
            settingsRepository.updateAlbumEasyOutputLocation(tempDir.absolutePath)

            val pageSet =
                PageSetModel(
                    id = "album_fallback_test",
                    name = "Fallback Test Set",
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
                )
            pageSetRepository.insertPageSet(pageSet)
            val page =
                PageModel(
                    id = "page_fallback",
                    pageSetId = "album_fallback_test",
                    sequence = 1L,
                    name = "Page Fallback",
                    datasetId = null,
                    templateFilename = null,
                )
            pageSetRepository.insertPage(page)

            val fakeLauncher = FakeProcessLauncher().apply { urlResult = false }
            val referenceItemsRepository = ReferenceItemsRepository(database, driver, testDispatcher)
            val customUseCase =
                GeneratePagePdfUseCase(
                    pageSetRepository = pageSetRepository,
                    settingsRepository = settingsRepository,
                    albumEasyGenerator = AlbumEasyGenerator(referenceItemsRepository, settingsRepository),
                    directPdfGenerator = DirectPdfGenerator(),
                    processLauncher = fakeLauncher,
                )

            val result = customUseCase.generatePagePdf(pageSet, "page_fallback")
            assertTrue(result.success)
            assertTrue(
                fakeLauncher.launchedUrls.any { it.startsWith("file://") && it.endsWith(".pdf") && it.contains("Fallback_Test_Set_Page_1") },
                "Should attempt launchUrl first",
            )
            assertTrue(
                fakeLauncher.launchedEditors.any { it.second.endsWith(".pdf") && it.second.contains("Fallback_Test_Set_Page_1") },
                "Should fallback to launchTextEditor when launchUrl fails",
            )

            tempDir.deleteRecursively()
        }

    @Test
    fun testExportAlbumEasyTxt_resolvesImageElementAsRelativePathInGeneratedTxt() =
        runTest(testDispatcher) {
            val tempDir =
                java.io.File(
                    System.getProperty("java.io.tmpdir"),
                    "omnix_gen_test_${System.currentTimeMillis()}",
                ).apply { mkdirs() }
            settingsRepository.updateAlbumEasyOutputLocation(tempDir.absolutePath)

            val blobId = "77b1d8be-0bb5-4c47-9c80-224494e9f13e"
            val fakeBytes = byteArrayOf(10, 20, 30)
            val realImageRepo = org.edranor.omnix.feature.catalog.data.ImageRepository(database, testDispatcher)
            realImageRepo.insertImage(
                itemId = "item1",
                imageData = fakeBytes,
                imageId = blobId,
            )

            val referenceItemsRepository = ReferenceItemsRepository(database, driver, testDispatcher)
            val albumEasyGenerator = AlbumEasyGenerator(referenceItemsRepository, settingsRepository)
            val directPdfGenerator = DirectPdfGenerator()
            val useCaseWithImages =
                GeneratePagePdfUseCase(
                    pageSetRepository = pageSetRepository,
                    settingsRepository = settingsRepository,
                    albumEasyGenerator = albumEasyGenerator,
                    directPdfGenerator = directPdfGenerator,
                    imageRepository = realImageRepo,
                )

            val pageSet =
                PageSetModel(
                    id = "album2",
                    name = "Image Test Set",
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
                )
            pageSetRepository.insertPageSet(pageSet)

            val page =
                PageModel(
                    id = "page_with_img",
                    pageSetId = "album2",
                    sequence = 1L,
                    name = "Page With Image",
                    datasetId = null,
                    templateFilename = null,
                )
            pageSetRepository.insertPage(page)

            val imgElem =
                PageElementModel(
                    id = "elem_img_1",
                    pageId = "page_with_img",
                    elementType = PageElementType.IMAGE,
                    imagePath = "db://image/$blobId",
                    imageCaption = "Watermark",
                    width = 30.0,
                    height = 30.0,
                    sequence = 1,
                )
            pageSetRepository.insertElement(imgElem)

            val result = useCaseWithImages.exportAlbumEasyTxt(pageSet, "page_with_img")
            assertTrue(result.success, "Expected AlbumEasy txt export to succeed: ${result.message}")

            val expectedImageFileName = "img_77b1d8be_0bb5_4c47_9c80_224494e9f13e.png"
            val writtenImgFile = java.io.File(tempDir, expectedImageFileName)
            assertTrue(writtenImgFile.exists(), "Extracted blob image must exist in output directory")

            val txtFiles = tempDir.listFiles { _, name -> name.endsWith(".txt") }
            assertNotNull(txtFiles)
            assertTrue(txtFiles.isNotEmpty(), "Generated .txt album file must exist")
            val generatedTxt = txtFiles.first().readText()

            assertTrue(
                generatedTxt.contains("""STAMP_ADD_IMG (30.0 30.0 "$expectedImageFileName""""),
                "Generated AlbumEasy txt must contain relative image path. Found content:\n$generatedTxt",
            )
            assertFalse(
                generatedTxt.contains(tempDir.absolutePath),
                "Generated AlbumEasy txt must NEVER contain absolute directory path for images",
            )

            tempDir.deleteRecursively()
        }

    @Test
    fun testGeneratePagePdf_rethrowsCancellationException() =
        runTest(testDispatcher) {
            val pageSet =
                PageSetModel(
                    id = "album_cancel",
                    name = "Cancel Set",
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
                )
            val cancelledJob = kotlinx.coroutines.Job().apply { cancel() }
            var caughtCancellation = false
            try {
                kotlinx.coroutines.withContext(cancelledJob) {
                    useCase.generatePagePdf(pageSet, "any_page_id")
                }
            } catch (_: kotlinx.coroutines.CancellationException) {
                caughtCancellation = true
            }
            assertTrue(caughtCancellation, "CancellationException should propagate instead of being swallowed")
        }
}

private class FakeProcessLauncher : PlatformProcessLauncher {
    val launchedUrls = mutableListOf<String>()
    val launchedEditors = mutableListOf<Pair<String, String>>()
    var urlResult = true

    override fun launchUrl(url: String): Boolean {
        launchedUrls.add(url)
        return urlResult
    }

    override fun launchTextEditor(
        editorPath: String,
        filePath: String,
    ): Boolean {
        launchedEditors.add(editorPath to filePath)
        return true
    }

    override fun launchCommand(
        executable: String,
        args: List<String>,
        environment: Map<String, String>,
    ): Boolean = true

    override fun executePlugin(
        executable: String,
        args: List<String>,
        stdin: String,
        workingDir: String?,
    ): String? = null
}

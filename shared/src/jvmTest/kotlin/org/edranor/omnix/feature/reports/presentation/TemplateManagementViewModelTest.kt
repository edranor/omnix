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

package org.edranor.omnix.feature.reports.presentation

import com.russhwolf.settings.MapSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.edranor.omnix.core.utils.BuiltInTemplates
import org.edranor.omnix.data.repository.SettingsRepository
import org.edranor.omnix.feature.catalog.data.ReferenceItemsRepository
import org.edranor.omnix.feature.reports.domain.AlbumEasyGenerator
import org.edranor.omnix.feature.reports.domain.DirectPdfGenerator
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class TemplateManagementViewModelTest {
    @get:Rule
    val tempFolder = TemporaryFolder()

    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var settingsRepository: SettingsRepository
    private lateinit var viewModel: TemplateManagementViewModel
    private lateinit var templatesDir: File

    @Before
    fun setup() {
        System.setProperty("omnix.test", "true")
        Dispatchers.setMain(testDispatcher)
        templatesDir = tempFolder.newFolder("Templates")
        val mapSettings = MapSettings()
        settingsRepository = SettingsRepository(mapSettings)
        settingsRepository.updateTemplatesLocation(templatesDir.absolutePath)

        val driver =
            app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver(
                app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver.IN_MEMORY,
            )
        org.edranor.omnix.database.OmnixDatabase.Schema.create(driver)
        val database = org.edranor.omnix.database.OmnixDatabase(driver)
        val refRepo = ReferenceItemsRepository(database, driver, testDispatcher)
        val generator = AlbumEasyGenerator(refRepo, settingsRepository)
        val directPdfGenerator = DirectPdfGenerator()

        viewModel = TemplateManagementViewModel(settingsRepository, generator, directPdfGenerator)
    }

    @After
    fun teardown() {
        System.clearProperty("omnix.test")
        Dispatchers.resetMain()
    }

    @Test
    fun testLoadTemplates_internalByDefault() =
        runTest {
            viewModel.processIntent(TemplateManagementViewModel.Action.LoadTemplates)
            advanceUntilIdle()

            val defaultFile = File(templatesDir, BuiltInTemplates.DEFAULT_TEMPLATE_NAME)
            assertFalse(defaultFile.exists(), "default.omnix should remain internal and not be written to disk on load")
            assertTrue(viewModel.state.value.templates.contains(BuiltInTemplates.DEFAULT_TEMPLATE_NAME))
        }

    @Test
    fun testCopyDefaultTemplate_createsSequentialCopiesAndOpensInEditor() =
        runTest {
            val defaultFile = File(templatesDir, BuiltInTemplates.DEFAULT_TEMPLATE_NAME)
            assertFalse(defaultFile.exists())

            // First copy
            viewModel.processIntent(TemplateManagementViewModel.Action.CopyTemplate(BuiltInTemplates.DEFAULT_TEMPLATE_NAME))
            advanceUntilIdle()

            val copy1 = File(templatesDir, "default-copy-1.omnix")
            assertTrue(copy1.exists(), "default-copy-1.omnix should be created on disk")
            assertEquals(BuiltInTemplates.FACTORY_DEFAULT_TEMPLATE, copy1.readText())
            assertFalse(defaultFile.exists(), "default.omnix should still not exist on disk")
            assertTrue(viewModel.state.value.templates.contains("default-copy-1.omnix"))

            // Second copy
            viewModel.processIntent(TemplateManagementViewModel.Action.CopyTemplate(BuiltInTemplates.DEFAULT_TEMPLATE_NAME))
            advanceUntilIdle()

            val copy2 = File(templatesDir, "default-copy-2.omnix")
            assertTrue(copy2.exists(), "default-copy-2.omnix should be created on disk")
            assertTrue(viewModel.state.value.templates.contains("default-copy-2.omnix"))
        }

    @Test
    fun testOpenTemplate_onDefaultTemplate_redirectsToCopyTemplate() =
        runTest {
            val defaultFile = File(templatesDir, BuiltInTemplates.DEFAULT_TEMPLATE_NAME)
            assertFalse(defaultFile.exists())

            viewModel.processIntent(TemplateManagementViewModel.Action.OpenTemplate(BuiltInTemplates.DEFAULT_TEMPLATE_NAME))
            advanceUntilIdle()

            val copy1 = File(templatesDir, "default-copy-1.omnix")
            assertTrue(copy1.exists(), "Opening default.omnix should create a copy instead of modifying default directly")
            assertFalse(defaultFile.exists(), "default.omnix must not be written to disk")
            assertTrue(viewModel.state.value.templates.contains("default-copy-1.omnix"))
        }

    @Test
    fun testCopyCustomTemplate_createsSequentialCopy() =
        runTest {
            val customFile = File(templatesDir, "custom.omnix")
            customFile.writeText("CUSTOM_TEMPLATE_CONTENT")

            viewModel.processIntent(TemplateManagementViewModel.Action.CopyTemplate("custom.omnix"))
            advanceUntilIdle()

            val copy1 = File(templatesDir, "custom-copy-1.omnix")
            assertTrue(copy1.exists())
            assertEquals("CUSTOM_TEMPLATE_CONTENT", copy1.readText())
            assertTrue(viewModel.state.value.templates.contains("custom-copy-1.omnix"))
        }

    @Test
    fun testCopyTemplate_copyingExistingCopy_incrementsSequenceNumber() =
        runTest {
            // First copy
            viewModel.processIntent(TemplateManagementViewModel.Action.CopyTemplate(BuiltInTemplates.DEFAULT_TEMPLATE_NAME))
            advanceUntilIdle()
            val copy1 = File(templatesDir, "default-copy-1.omnix")
            assertTrue(copy1.exists())

            // Copying default-copy-1.omnix should create default-copy-2.omnix, not default-copy-1-copy-1.omnix
            viewModel.processIntent(TemplateManagementViewModel.Action.CopyTemplate("default-copy-1.omnix"))
            advanceUntilIdle()

            val copy2 = File(templatesDir, "default-copy-2.omnix")
            assertTrue(copy2.exists(), "Copying default-copy-1.omnix should produce default-copy-2.omnix")
            val badCopy = File(templatesDir, "default-copy-1-copy-1.omnix")
            assertFalse(badCopy.exists(), "Should not create chained copy-of-copy filename")
            assertTrue(viewModel.state.value.templates.contains("default-copy-2.omnix"))
        }

    @Test
    fun testDeleteTemplate_customTemplate_deletesFromDiskAndState() =
        runTest {
            val customFile = File(templatesDir, "custom.omnix")
            customFile.writeText("CUSTOM_CONTENT")

            viewModel.processIntent(TemplateManagementViewModel.Action.LoadTemplates)
            advanceUntilIdle()
            assertTrue(viewModel.state.value.templates.contains("custom.omnix"))

            viewModel.processIntent(TemplateManagementViewModel.Action.DeleteTemplate("custom.omnix"))
            advanceUntilIdle()

            assertFalse(customFile.exists(), "custom.omnix should be deleted from disk")
            assertFalse(viewModel.state.value.templates.contains("custom.omnix"))
        }

    @Test
    fun testDeleteTemplate_defaultTemplate_isIgnored() =
        runTest {
            viewModel.processIntent(TemplateManagementViewModel.Action.DeleteTemplate(BuiltInTemplates.DEFAULT_TEMPLATE_NAME))
            advanceUntilIdle()

            assertTrue(viewModel.state.value.templates.contains(BuiltInTemplates.DEFAULT_TEMPLATE_NAME))
        }

    @Test
    fun testCreateTemplate_withDefaultStartingPoint() =
        runTest {
            viewModel.processIntent(
                TemplateManagementViewModel.Action.CreateTemplate(
                    filename = "custom_album",
                    useDefaultStartingPoint = true,
                ),
            )
            advanceUntilIdle()

            val createdFile = File(templatesDir, "custom_album.omnix")
            assertTrue(createdFile.exists())
            assertEquals(BuiltInTemplates.FACTORY_DEFAULT_TEMPLATE, createdFile.readText())
            assertTrue(viewModel.state.value.templates.contains("custom_album.omnix"))
        }

    @Test
    fun testCreateTemplate_blankStartingPoint() =
        runTest {
            viewModel.processIntent(
                TemplateManagementViewModel.Action.CreateTemplate(
                    filename = "blank_album",
                    useDefaultStartingPoint = false,
                ),
            )
            advanceUntilIdle()

            val createdFile = File(templatesDir, "blank_album.omnix")
            assertTrue(createdFile.exists())
            assertEquals("", createdFile.readText())
            assertTrue(viewModel.state.value.templates.contains("blank_album.omnix"))
        }

    @Test
    fun testGenerateSamplePdf_internalDefaultTemplate_generatesPdfSuccessfully() =
        runTest {
            val tmp = System.getProperty("java.io.tmpdir")
            println("TMPDIR_IS: $tmp")
            val targetPdf = File(tmp, "sample_template_preview.pdf")
            if (targetPdf.exists()) targetPdf.delete()

            viewModel.processIntent(TemplateManagementViewModel.Action.GenerateSamplePdf(BuiltInTemplates.DEFAULT_TEMPLATE_NAME))
            advanceUntilIdle()

            for (i in 1..50) {
                if (targetPdf.exists()) break
                Thread.sleep(50)
            }

            println("PDF_EXISTS: ${targetPdf.exists()}, size: ${if (targetPdf.exists()) targetPdf.length() else 0}")
            assertEquals(null, viewModel.state.value.errorMessage)
            assertTrue(targetPdf.exists())
        }

    @Test
    fun testGenerateSamplePdf_customDiskTemplate_generatesPdfSuccessfully() =
        runTest {
            val customTemplate = File(templatesDir, "custom.omnix")
            customTemplate.writeText(BuiltInTemplates.FACTORY_DEFAULT_TEMPLATE)

            viewModel.processIntent(TemplateManagementViewModel.Action.GenerateSamplePdf("custom.omnix"))
            advanceUntilIdle()

            assertEquals(null, viewModel.state.value.errorMessage)
        }

    @Test
    fun testGenerateSamplePdf_missingTemplate_setsErrorMessage() =
        runTest {
            viewModel.processIntent(TemplateManagementViewModel.Action.GenerateSamplePdf("nonexistent.omnix"))
            advanceUntilIdle()

            assertTrue(viewModel.state.value.errorMessage?.contains("Failed to read template") == true)
        }
}

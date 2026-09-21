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
import org.edranor.omnix.feature.reports.domain.AlbumEasyRunner
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import kotlin.test.assertEquals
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
        val templateEngine = org.edranor.omnix.core.utils.PebbleTemplateEngine()
        val generator = AlbumEasyGenerator(refRepo, templateEngine)
        val runner = AlbumEasyRunner()

        viewModel = TemplateManagementViewModel(settingsRepository, generator, runner)
    }

    @After
    fun teardown() {
        System.clearProperty("omnix.test")
        Dispatchers.resetMain()
    }

    @Test
    fun testLoadTemplates_ensuresDefaultTemplateExists() =
        runTest {
            viewModel.processIntent(TemplateManagementViewModel.Action.LoadTemplates)
            advanceUntilIdle()

            val defaultFile = File(templatesDir, BuiltInTemplates.DEFAULT_TEMPLATE_NAME)
            assertTrue(defaultFile.exists(), "default.jinja should be created automatically")
            assertEquals(BuiltInTemplates.FACTORY_DEFAULT_TEMPLATE, defaultFile.readText())
            assertTrue(viewModel.state.value.templates.contains(BuiltInTemplates.DEFAULT_TEMPLATE_NAME))
        }

    @Test
    fun testCreateTemplate_withDefaultStartingPoint() =
        runTest {
            // First modify default.jinja to test copying user customization
            val defaultFile = File(templatesDir, BuiltInTemplates.DEFAULT_TEMPLATE_NAME)
            defaultFile.writeText("CUSTOM_DEFAULT_CONTENT")

            viewModel.processIntent(
                TemplateManagementViewModel.Action.CreateTemplate(
                    filename = "custom_album",
                    useDefaultStartingPoint = true,
                ),
            )
            advanceUntilIdle()

            val createdFile = File(templatesDir, "custom_album.jinja")
            assertTrue(createdFile.exists())
            assertEquals("CUSTOM_DEFAULT_CONTENT", createdFile.readText())
            assertTrue(viewModel.state.value.templates.contains("custom_album.jinja"))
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

            val createdFile = File(templatesDir, "blank_album.jinja")
            assertTrue(createdFile.exists())
            assertEquals("", createdFile.readText())
            assertTrue(viewModel.state.value.templates.contains("blank_album.jinja"))
        }

    @Test
    fun testResetDefaultTemplate_restoresFactoryDefault() =
        runTest {
            val defaultFile = File(templatesDir, BuiltInTemplates.DEFAULT_TEMPLATE_NAME)
            defaultFile.writeText("MODIFIED_AND_CORRUPTED_TEMPLATE")

            viewModel.processIntent(TemplateManagementViewModel.Action.ResetDefaultTemplate)
            advanceUntilIdle()

            assertEquals(BuiltInTemplates.FACTORY_DEFAULT_TEMPLATE, defaultFile.readText())
        }
}

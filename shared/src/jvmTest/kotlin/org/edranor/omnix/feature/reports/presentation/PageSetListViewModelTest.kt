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

package org.edranor.omnix.feature.reports.presentation

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.reports.data.PageSetRepository
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PageSetListViewModelTest {
    private lateinit var database: OmnixDatabase
    private lateinit var repository: PageSetRepository
    private lateinit var viewModel: PageSetListViewModel
    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)

        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        OmnixDatabase.Schema.create(driver)
        database = OmnixDatabase(driver)

        repository = PageSetRepository(database, UnconfinedTestDispatcher(testDispatcher.scheduler))
        val settingsRepository = org.edranor.omnix.data.repository.SettingsRepository(com.russhwolf.settings.MapSettings())
        viewModel = PageSetListViewModel(repository, settingsRepository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun testInitialStateIsEmpty() =
        runTest {
            val pageSets = viewModel.state.first().pageSets
            assertTrue(pageSets.isEmpty())
            assertNull(viewModel.state.first().message)
        }

    @Test
    fun testCreatePageSetSuccess() =
        runTest {
            viewModel.processIntent(PageSetListViewModel.Action.CreatePageSet("My First Page Set", "template.txt"))
            testDispatcher.scheduler.advanceUntilIdle()

            val pageSets = viewModel.state.first().pageSets
            assertEquals(1, pageSets.size)
            assertEquals("My First Page Set", pageSets[0].name)
            assertEquals("template.txt", pageSets[0].templateFilename)

            assertEquals("Page set created successfully.", viewModel.state.first().message)
        }

    @Test
    fun testDeletePageSetSuccess() =
        runTest {
            viewModel.processIntent(PageSetListViewModel.Action.CreatePageSet("Page Set To Delete", null))
            testDispatcher.scheduler.advanceUntilIdle()

            val pageSetsBefore = viewModel.state.first().pageSets
            assertEquals(1, pageSetsBefore.size)
            val pageSetId = pageSetsBefore[0].id

            viewModel.processIntent(PageSetListViewModel.Action.DeletePageSet(pageSetId))
            testDispatcher.scheduler.advanceUntilIdle()

            val pageSetsAfter = viewModel.state.first().pageSets
            assertTrue(pageSetsAfter.isEmpty())
        }

    @Test
    fun testCreatePageSetWithCustomDimensionsAndMargins() =
        runTest {
            viewModel.processIntent(
                PageSetListViewModel.Action.CreatePageSet(
                    name = "A4 Page Set",
                    templateFilename = "custom.jinja",
                    title = "My A4 Album Title",
                    header = "My A4 Album Header",
                    pageWidth = 210.0,
                    pageHeight = 297.0,
                    topMargin = 15.0,
                    bottomMargin = 15.0,
                    leftMargin = 25.0,
                    rightMargin = 25.0,
                    horizontalSpacing = 4.0,
                    verticalSpacing = 6.0,
                    mountBorderSize = 1.0,
                ),
            )
            testDispatcher.scheduler.advanceUntilIdle()

            val pageSets = viewModel.state.first().pageSets
            assertEquals(1, pageSets.size)
            val created = pageSets[0]
            assertEquals("A4 Page Set", created.name)
            assertEquals("My A4 Album Header", created.header)
            assertEquals("My A4 Album Title", created.title)
            assertEquals("TB", created.headerFont)
            assertEquals(24.0, created.headerFontSize)
            assertEquals("custom.jinja", created.templateFilename)
            assertEquals(210.0, created.pageWidth)
            assertEquals(297.0, created.pageHeight)
            assertEquals(15.0, created.topMargin)
            assertEquals(15.0, created.bottomMargin)
            assertEquals(25.0, created.leftMargin)
            assertEquals(25.0, created.rightMargin)
            assertEquals(4.0, created.horizontalSpacing)
            assertEquals(6.0, created.verticalSpacing)
            assertEquals(1.0, created.mountBorderSize)
        }

    @Test
    fun testCreatePageSetWithHeaderAndFontSettings() =
        runTest {
            viewModel.processIntent(
                PageSetListViewModel.Action.CreatePageSet(
                    name = "Special Album",
                    templateFilename = null,
                    header = "Special Header",
                    headerFont = "TR",
                    headerFontSize = 28.0,
                ),
            )
            testDispatcher.scheduler.advanceUntilIdle()

            val pageSets = viewModel.state.first().pageSets
            val created = pageSets.first { it.name == "Special Album" }
            assertEquals("Special Header", created.header)
            assertEquals("TR", created.headerFont)
            assertEquals(28.0, created.headerFontSize)
        }

    @Test
    fun testTemplatesLoadedByDefaultWhenLocationBlank() =
        runTest {
            testDispatcher.scheduler.advanceUntilIdle()
            val templates = viewModel.state.first().templates
            assertTrue(templates.isNotEmpty())
            assertTrue(templates.contains("default.omnix"))
        }

    @Test
    fun testThemesLoadedIntoStateWhenThemeRepositoryProvided() =
        runTest {
            val themeRepository =
                org.edranor.omnix.feature.catalog.data.ThemeRepositoryImpl(
                    database,
                    UnconfinedTestDispatcher(testDispatcher.scheduler),
                )
            themeRepository.insertTheme(
                org.edranor.omnix.feature.catalog.domain.ThemeModel(
                    id = "thm-1",
                    name = "Space Exploration",
                    parentThemeId = null,
                    description = "Space stamps",
                ),
            )
            val settingsRepository = org.edranor.omnix.data.repository.SettingsRepository(com.russhwolf.settings.MapSettings())
            val vmWithThemes =
                PageSetListViewModel(
                    pageSetRepository = repository,
                    settingsRepository = settingsRepository,
                    themeRepository = themeRepository,
                )
            testDispatcher.scheduler.advanceUntilIdle()

            val themes = vmWithThemes.state.first().themes
            assertEquals(1, themes.size)
            assertEquals("Space Exploration", themes[0].name)
        }
}

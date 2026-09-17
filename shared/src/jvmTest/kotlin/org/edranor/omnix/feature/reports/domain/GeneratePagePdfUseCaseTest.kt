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
import org.edranor.omnix.data.repository.SettingsRepository
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.catalog.data.ReferenceItemsRepository
import org.edranor.omnix.feature.reports.data.PageSetRepository
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

@OptIn(ExperimentalCoroutinesApi::class)
class GeneratePagePdfUseCaseTest {
    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var database: OmnixDatabase
    private lateinit var pageSetRepository: PageSetRepository
    private lateinit var settingsRepository: SettingsRepository
    private lateinit var useCase: GeneratePagePdfUseCase

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        OmnixDatabase.Schema.create(driver)
        database = OmnixDatabase(driver)

        pageSetRepository = PageSetRepository(database, testDispatcher)
        val referenceItemsRepository = ReferenceItemsRepository(database, driver, testDispatcher)
        settingsRepository = SettingsRepository(com.russhwolf.settings.MapSettings())
        val albumEasyGenerator = AlbumEasyGenerator(referenceItemsRepository, org.edranor.omnix.core.utils.PebbleTemplateEngine())
        val albumEasyRunner = AlbumEasyRunner()

        useCase = GeneratePagePdfUseCase(pageSetRepository, settingsRepository, albumEasyGenerator, albumEasyRunner)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun testGeneratePagePdf_missingExecutablePath() =
        runTest(testDispatcher) {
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
                    defaultHeader = null,
                    defaultSubHeader = null,
                    defaultFooter = null,
                    datasetId = null,
                )
            pageSetRepository.insertPageSet(pageSet)
            val page =
                PageModel(
                    id = "page1",
                    pageSetId = "album1",
                    sequence = 1L,
                    title = "Page 1",
                    header = null,
                    subHeader = null,
                    footer = null,
                    datasetId = null,
                    templateFilename = null,
                )
            pageSetRepository.insertPage(page)

            val result = useCase.generatePagePdf(pageSet, "page1")
            assertFalse(result.success)
            assertEquals("Error: AlbumEasy Executable Path is not configured in Settings.", result.message)
        }
}

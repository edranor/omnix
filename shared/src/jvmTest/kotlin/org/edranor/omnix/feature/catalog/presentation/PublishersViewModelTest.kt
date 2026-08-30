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

package org.edranor.omnix.feature.catalog.presentation

import androidx.lifecycle.viewModelScope
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.catalog.data.PublishersRepository
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class PublishersViewModelTest {
    private lateinit var driver: JdbcSqliteDriver
    private lateinit var database: OmnixDatabase
    private lateinit var repository: PublishersRepository
    private lateinit var viewModel: PublishersViewModel

    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setupStaticColumns() {
        org.edranor.omnix.ui.components.table.TableColumn.availableStaticColumns =
            listOf(
                org.edranor.omnix.ui.components.table.TableColumn.CoreDetail("image", "Image"),
                org.edranor.omnix.ui.components.table.TableColumn.CoreDetail("title", "Title"),
                org.edranor.omnix.ui.components.table.TableColumn.CoreDetail("country", "Country"),
                org.edranor.omnix.ui.components.table.TableColumn.CoreDetail("catalog_code", "Catalog"),
            )
    }

    @Before
    fun setup() {
        val testDispatcher = UnconfinedTestDispatcher()
        try {
            Dispatchers.setMain(testDispatcher)
        } catch (e: IllegalStateException) {
        }
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        OmnixDatabase.Schema.create(driver)
        database = OmnixDatabase(driver)
        repository = PublishersRepository(database, testDispatcher)
        viewModel = PublishersViewModel(repository, testDispatcher)
    }

    @After
    fun tearDown() {
        viewModel.viewModelScope.cancel()
        try {
            Dispatchers.resetMain()
        } catch (e: IllegalStateException) {
        }
    }

    @Test
    fun testSavePublisher() =
        runTest {
            viewModel.setAddingPublisher(true)
            viewModel.savePublisher("P1", "Publisher 1")
            advanceUntilIdle()

            var publishers = viewModel.catalogs.first { it.isNotEmpty() }
            assertEquals(1, publishers.size)
            assertEquals("P1", publishers[0].code)
            assertEquals("Publisher 1", publishers[0].name)

            val publisherId = publishers[0].id

            viewModel.setAddingPublisher(false)
            viewModel.setEditingPublisher(publishers[0])
            viewModel.savePublisher("P2", "Publisher 2")
            advanceUntilIdle()

            publishers = viewModel.catalogs.first { it.isNotEmpty() && it[0].code == "P2" }
            assertEquals(1, publishers.size)
            assertEquals(publisherId, publishers[0].id)
            assertEquals("P2", publishers[0].code)
            assertEquals("Publisher 2", publishers[0].name)
        }

    @Test
    fun testDeletePublisher() =
        runTest {
            viewModel.setAddingPublisher(true)
            viewModel.savePublisher("P1", "Publisher 1")
            advanceUntilIdle()

            var publishers = viewModel.catalogs.first { it.isNotEmpty() }
            assertEquals(1, publishers.size)
            val publisher = publishers[0]

            viewModel.attemptDeletePublisher(publisher)
            advanceUntilIdle()

            assertNotNull(viewModel.deletingCatalog.value)
            assertEquals(publisher.id, viewModel.deletingCatalog.value?.id)

            viewModel.confirmDeletePublisher()
            advanceUntilIdle()

            assertNull(viewModel.deletingCatalog.value)

            publishers = viewModel.catalogs.first()
            assertTrue(publishers.isEmpty())
        }
}

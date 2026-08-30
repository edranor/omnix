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

package org.edranor.omnix.feature.settings.presentation

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.edranor.omnix.data.repository.DatabaseSettingsRepository
import org.edranor.omnix.data.repository.SettingsRepository
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.catalog.data.ReferenceItemsRepository
import org.junit.After
import org.junit.Before

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {
    private lateinit var database: OmnixDatabase
    private lateinit var repository: ReferenceItemsRepository
    private lateinit var settingsRepository: SettingsRepository
    private lateinit var databaseSettingsRepository: DatabaseSettingsRepository
    private lateinit var viewModel: SettingsViewModel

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
        Dispatchers.setMain(testDispatcher)

        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        OmnixDatabase.Schema.create(driver)
        database = OmnixDatabase(driver)

        repository = ReferenceItemsRepository(database, driver, testDispatcher)
        val settings = com.russhwolf.settings.MapSettings()
        settingsRepository = SettingsRepository(settings)
        databaseSettingsRepository = DatabaseSettingsRepository(database, testDispatcher)
        val rulesManager = org.edranor.omnix.feature.catalog.domain.TransformationRulesManager(databaseSettingsRepository)
        viewModel = SettingsViewModel(settingsRepository, repository, rulesManager, testDispatcher)
    }

    @After
    fun teardown() {
        Dispatchers.resetMain()
    }

    @org.junit.Test
    fun testUpdateFontScaleMultiplier() {
        viewModel.updateFontScaleMultiplier(1.5f)
        kotlin.test.assertEquals(1.5f, viewModel.fontScaleMultiplier.value)
    }

    @org.junit.Test
    fun testUpdateDefaultBackupLocation() {
        viewModel.updateDefaultBackupLocation("/backup")
        kotlin.test.assertEquals("/backup", viewModel.defaultBackupLocation.value)
    }

    @org.junit.Test
    fun testUpdateDefaultTransferLocation() {
        viewModel.updateDefaultTransferLocation("/transfer")
        kotlin.test.assertEquals("/transfer", viewModel.defaultTransferLocation.value)
    }

    @org.junit.Test
    fun testUpdateDefaultDatabaseLocation() {
        viewModel.updateDefaultDatabaseLocation("/db")
        kotlin.test.assertEquals("/db", viewModel.defaultDatabaseLocation.value)
    }

    @org.junit.Test
    fun testReapplyFormattingRules() =
        kotlinx.coroutines.test.runTest {
            kotlin.test.assertFalse(viewModel.isMigrating.value)
            kotlin.test.assertFalse(viewModel.showMigrationCompleteDialog.value)

            viewModel.reapplyFormattingRules()

            advanceUntilIdle()

            kotlin.test.assertFalse(viewModel.isMigrating.value)
            kotlin.test.assertEquals(1f, viewModel.migrationProgress.value)
            kotlin.test.assertTrue(viewModel.showMigrationCompleteDialog.value)

            viewModel.dismissMigrationCompleteDialog()
            kotlin.test.assertFalse(viewModel.showMigrationCompleteDialog.value)
        }
}

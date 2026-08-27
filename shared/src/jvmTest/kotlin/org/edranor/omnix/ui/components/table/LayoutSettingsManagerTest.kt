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

package org.edranor.omnix.ui.components.table

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.russhwolf.settings.MapSettings
import org.edranor.omnix.data.repository.DatabaseSettingsRepository
import org.edranor.omnix.data.repository.SettingsRepository
import org.edranor.omnix.database.OmnixDatabase
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class LayoutSettingsManagerTest {
    private lateinit var database: OmnixDatabase
    private lateinit var driver: JdbcSqliteDriver
    private lateinit var settingsRepository: SettingsRepository
    private lateinit var databaseSettingsRepository: DatabaseSettingsRepository
    private lateinit var manager: LayoutSettingsManager

    @Before
    fun setup() {
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        OmnixDatabase.Schema.create(driver)
        database = OmnixDatabase(driver)

        settingsRepository = SettingsRepository(MapSettings())
        databaseSettingsRepository = DatabaseSettingsRepository(database)

        manager = LayoutSettingsManager(settingsRepository, databaseSettingsRepository)
    }

    @After
    fun teardown() {
        driver.close()
    }

    @Test
    fun testLoadCardSettingsDefaults() {
        val allCols = listOf(TableColumn.Title, TableColumn.Country)
        val defaultCols = listOf(TableColumn.Title)

        val settings = manager.loadCardSettings("cat1", allCols, defaultCols)

        assertEquals(defaultCols, settings.visibleColumns)
        assertEquals(32f, settings.columnSpacing)
        assertEquals(16f, settings.imageSpacing)
        assertTrue(settings.showImages)
        assertEquals(emptySet(), settings.repeatedTitleColumnIds)
        assertEquals(emptyMap(), settings.abbreviations)
    }

    @Test
    fun testSaveAndLoadVisibleColumns() {
        val allCols = listOf(TableColumn.Title, TableColumn.Country, TableColumn.Variant)
        val defaultCols = listOf(TableColumn.Title)

        // Save for table
        val newTableCols = listOf(TableColumn.Country, TableColumn.Variant)
        manager.saveVisibleColumns("cat2", newTableCols, isTable = true)

        // Save for card
        val newCardCols = listOf(TableColumn.Country)
        manager.saveVisibleColumns("cat2", newCardCols, isTable = false)

        val loadedTableCols = manager.loadVisibleColumns("cat2", allCols, defaultCols, isTable = true)
        val loadedCardCols = manager.loadVisibleColumns("cat2", allCols, defaultCols, isTable = false)

        assertEquals(newTableCols, loadedTableCols)
        assertEquals(newCardCols, loadedCardCols)
    }

    @Test
    fun testLoadDetailSettingsDefaults() {
        val allCols = listOf(TableColumn.Title, TableColumn.Country, TableColumn.Variant)
        val settings = manager.loadDetailSettings("cat1", null, allCols)

        assertTrue(settings.generalFields.contains(TableColumn.Title.id))
        assertTrue(settings.generalFields.contains(TableColumn.Country.id))
        assertTrue(settings.specificsFields.contains(TableColumn.Variant.id))
    }

    @Test
    fun testSaveAndLoadAlignments() {
        val alignments = mapOf(TableColumn.Title.id to ColumnAlignment.Center)
        manager.saveSetting(
            "cat1",
            LayoutSettingsManager.SETTING_COLUMN_ALIGNMENTS,
            "${TableColumn.Title.id}:Center",
            useDatabaseSettings = false,
        )

        val loaded = manager.loadAlignments("cat1")
        assertEquals(ColumnAlignment.Center, loaded[TableColumn.Title.id])
    }

    @Test
    fun testSaveAndLoadWeights() {
        manager.saveSetting(
            "cat1",
            LayoutSettingsManager.SETTING_COLUMN_WEIGHTS,
            "${TableColumn.Title.id}:2.5",
            useDatabaseSettings = false,
        )
        val loaded = manager.loadWeights("cat1")
        assertEquals(2.5f, loaded[TableColumn.Title.id])
    }

    @Test
    fun testLoadTableSettingsDefaults() {
        val allCols = listOf(TableColumn.Title, TableColumn.Country)
        val defaultCols = listOf(TableColumn.Title)

        val settings = manager.loadTableSettings("cat1", allCols, defaultCols)

        assertEquals(defaultCols, settings.visibleColumns)
        assertEquals(16f, settings.columnSpacing)
        assertEquals(0, settings.titleFieldCount)
        assertEquals(emptySet(), settings.repeatedTitleColumnIds)
        assertEquals(emptyMap(), settings.abbreviations)
    }
}

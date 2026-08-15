package org.edranor.timbrix.feature.catalog.presentation.layout

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.russhwolf.settings.MapSettings
import org.edranor.timbrix.data.repository.DatabaseSettingsRepository
import org.edranor.timbrix.data.repository.SettingsRepository
import org.edranor.timbrix.database.TimbrixDatabase
import org.edranor.timbrix.feature.catalog.presentation.CatalogColumn
import org.edranor.timbrix.feature.catalog.presentation.ColumnAlignment
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class LayoutSettingsManagerTest {
    private lateinit var database: TimbrixDatabase
    private lateinit var driver: JdbcSqliteDriver
    private lateinit var settingsRepository: SettingsRepository
    private lateinit var databaseSettingsRepository: DatabaseSettingsRepository
    private lateinit var manager: LayoutSettingsManager

    @Before
    fun setup() {
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        TimbrixDatabase.Schema.create(driver)
        database = TimbrixDatabase(driver)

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
        val allCols = listOf(CatalogColumn.Title, CatalogColumn.Country)
        val defaultCols = listOf(CatalogColumn.Title)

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
        val allCols = listOf(CatalogColumn.Title, CatalogColumn.Country, CatalogColumn.Variant)
        val defaultCols = listOf(CatalogColumn.Title)

        // Save for table
        val newTableCols = listOf(CatalogColumn.Country, CatalogColumn.Variant)
        manager.saveVisibleColumns("cat2", newTableCols, isTable = true)

        // Save for card
        val newCardCols = listOf(CatalogColumn.Country)
        manager.saveVisibleColumns("cat2", newCardCols, isTable = false)

        val loadedTableCols = manager.loadVisibleColumns("cat2", allCols, defaultCols, isTable = true)
        val loadedCardCols = manager.loadVisibleColumns("cat2", allCols, defaultCols, isTable = false)

        assertEquals(newTableCols, loadedTableCols)
        assertEquals(newCardCols, loadedCardCols)
    }

    @Test
    fun testLoadDetailSettingsDefaults() {
        val allCols = listOf(CatalogColumn.Title, CatalogColumn.Country, CatalogColumn.Variant)
        val settings = manager.loadDetailSettings("cat1", allCols)

        assertTrue(settings.generalFields.contains(CatalogColumn.Title.id))
        assertTrue(settings.generalFields.contains(CatalogColumn.Country.id))
        assertTrue(settings.specificsFields.contains(CatalogColumn.Variant.id))
    }

    @Test
    fun testSaveAndLoadAlignments() {
        val alignments = mapOf(CatalogColumn.Title.id to ColumnAlignment.Center)
        manager.saveSetting(
            "cat1",
            LayoutSettingsManager.SETTING_COLUMN_ALIGNMENTS,
            "${CatalogColumn.Title.id}:Center",
            useDatabaseSettings = false,
        )

        val loaded = manager.loadAlignments("cat1")
        assertEquals(ColumnAlignment.Center, loaded[CatalogColumn.Title.id])
    }

    @Test
    fun testSaveAndLoadWeights() {
        manager.saveSetting(
            "cat1",
            LayoutSettingsManager.SETTING_COLUMN_WEIGHTS,
            "${CatalogColumn.Title.id}:2.5",
            useDatabaseSettings = false,
        )
        val loaded = manager.loadWeights("cat1")
        assertEquals(2.5f, loaded[CatalogColumn.Title.id])
    }

    @Test
    fun testLoadTableSettingsDefaults() {
        val allCols = listOf(CatalogColumn.Title, CatalogColumn.Country)
        val defaultCols = listOf(CatalogColumn.Title)

        val settings = manager.loadTableSettings("cat1", allCols, defaultCols)

        assertEquals(defaultCols, settings.visibleColumns)
        assertEquals(16f, settings.columnSpacing)
        assertEquals(0, settings.titleFieldCount)
        assertEquals(emptySet(), settings.repeatedTitleColumnIds)
        assertEquals(emptyMap(), settings.abbreviations)
    }
}

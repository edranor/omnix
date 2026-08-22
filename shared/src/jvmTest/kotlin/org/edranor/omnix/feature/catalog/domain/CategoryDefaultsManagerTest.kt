@file:Suppress("ktlint:standard:max-line-length")

package org.edranor.omnix.feature.catalog.domain

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import org.edranor.omnix.data.repository.DatabaseSettingsRepository
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.ui.components.table.TableColumn
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CategoryDefaultsManagerTest {
    private lateinit var driver: JdbcSqliteDriver
    private lateinit var database: OmnixDatabase
    private lateinit var repo: DatabaseSettingsRepository
    private lateinit var manager: CategoryDefaultsManager

    @Before
    fun setup() {
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        OmnixDatabase.Schema.create(driver)
        database = OmnixDatabase(driver)
        repo = DatabaseSettingsRepository(database)
        manager = CategoryDefaultsManager(repo)
    }

    @After
    fun tearDown() {
        driver.close()
    }

    @Test
    fun `getConfig returns fallback when repository is null`() {
        val nullManager = CategoryDefaultsManager(null)
        val config = nullManager.getConfig()
        assertTrue(config.defaultColumnsByCategory.containsKey("stamp"))
        assertTrue(config.defaultColumnsByCategory.containsKey("default"))
    }

    @Test
    fun `getConfig returns fallback when json is empty`() {
        val config = manager.getConfig()
        assertTrue(config.defaultColumnsByCategory.containsKey("stamp"))
    }

    @Test
    fun `getConfig decodes json correctly`() {
        val jsonString = """{"defaultColumnsByCategory":{"custom":["fix_title","image"]}}"""
        repo.upsertSetting(CategoryDefaultsManager.SETTING_CATEGORY_DEFAULTS, jsonString)

        val config = manager.getConfig()

        assertEquals(1, config.defaultColumnsByCategory.size)
        assertEquals(listOf("fix_title", "image"), config.defaultColumnsByCategory["custom"])
    }

    @Test
    fun `saveConfig writes json to repository`() {
        val config = DefaultColumnsConfig(mapOf("test" to listOf("a", "b")))
        manager.saveConfig(config)

        val savedJson = repo.getSetting(CategoryDefaultsManager.SETTING_CATEGORY_DEFAULTS)
        assertTrue(savedJson!!.contains(""""test":["a","b"]"""))
    }

    @Test
    fun `getDefaultsForCategory maps static columns correctly`() {
        val nullManager = CategoryDefaultsManager(null)
        val columns = nullManager.getDefaultsForCategory("stamp")

        // Stamp includes Image, CatalogCode, Title, Issued, Country, FaceValue
        assertEquals(6, columns.size)
        assertEquals(TableColumn.Image.id, columns[0].id)
    }

    @Test
    fun `getDefaultsForCategory dynamically instantiates custom fields`() {
        val jsonString = """{"defaultColumnsByCategory":{"custom_cat":["fix_title","dyn_author"]}}"""
        repo.upsertSetting(CategoryDefaultsManager.SETTING_CATEGORY_DEFAULTS, jsonString)

        val columns = manager.getDefaultsForCategory("custom_cat")

        assertEquals(2, columns.size)
        assertEquals(TableColumn.Title.id, columns[0].id)

        val customCol = columns[1]
        assertTrue(customCol is TableColumn.DynamicDetail)
        assertEquals("dyn_author", customCol.id)
        assertEquals("author", customCol.displayTitle)
    }
}

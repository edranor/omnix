package org.edranor.timbrix.data.repository

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.russhwolf.settings.MapSettings
import org.edranor.timbrix.database.TimbrixDatabase
import org.junit.Test
import kotlin.test.assertEquals

class MigrationTest {
    @Test
    fun testMigration() {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        TimbrixDatabase.Schema.create(driver)
        val database = TimbrixDatabase(driver)

        val mapSettings = MapSettings()
        mapSettings.putString("table_columns", "col1,col2")
        mapSettings.putString("card_show_images", "true")
        mapSettings.putString("font_scale_multiplier", "1.5")

        val settingsRepo = SettingsRepository(mapSettings)
        val dbRepo = DatabaseSettingsRepository(database)

        dbRepo.migrateLegacySettings(settingsRepo)

        assertEquals("col1,col2", dbRepo.getSetting("table_columns"))
        assertEquals("true", dbRepo.getSetting("card_show_images"))
        assertEquals("true", dbRepo.getSetting("db_migration_complete"))

        // ensure legacy keys were removed
        assertEquals("", settingsRepo.getSetting("table_columns"))

        // ensure local key was not moved
        assertEquals(null, dbRepo.getSetting("font_scale_multiplier"))
        assertEquals("1.5", settingsRepo.getSetting("font_scale_multiplier"))
    }
}

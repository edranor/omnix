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

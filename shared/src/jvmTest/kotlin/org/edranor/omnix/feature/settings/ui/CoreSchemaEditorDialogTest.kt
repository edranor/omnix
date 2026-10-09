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

package org.edranor.omnix.feature.settings.ui

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.russhwolf.settings.MapSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.edranor.omnix.data.repository.DatabaseSettingsRepository
import org.edranor.omnix.data.repository.SettingsRepository
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.catalog.domain.CoreSchemaManager
import org.edranor.omnix.feature.catalog.domain.FieldDataType
import org.edranor.omnix.feature.catalog.domain.FieldDefinition
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class CoreSchemaEditorDialogTest {
    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var database: OmnixDatabase
    private lateinit var dbSettings: DatabaseSettingsRepository
    private lateinit var settings: SettingsRepository
    private lateinit var manager: CoreSchemaManager

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        OmnixDatabase.Schema.create(driver)
        database = OmnixDatabase(driver)

        dbSettings = DatabaseSettingsRepository(database, testDispatcher)
        settings = SettingsRepository(MapSettings())
        manager = CoreSchemaManager(dbSettings, settings)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun testDefaultSchemaHasValidFieldDefinitions() {
        val defaultSchema = CoreSchemaManager.DEFAULT_SCHEMA
        assertTrue(defaultSchema.isNotEmpty())
        assertTrue(defaultSchema.all { it.name.isNotBlank() })
    }

    @Test
    fun testSaveAndClearDatabaseSchemaOverrides() {
        assertNull(manager.getDatabaseSchema())

        val customField = FieldDefinition(name = "Country", label = "Custom Country", type = FieldDataType.TEXT)
        manager.saveDatabaseSchema(listOf(customField))

        val loaded = manager.getDatabaseSchema()
        assertNotNull(loaded)
        assertEquals(1, loaded.size)
        assertEquals("Custom Country", loaded[0].label)

        // Clear DB override
        manager.saveDatabaseSchema(null)
        assertNull(manager.getDatabaseSchema())
    }

    @Test
    fun testSaveGlobalSchemaFallbacks() {
        assertNull(manager.getGlobalSchema())

        val globalField = FieldDefinition(name = "Catalog Ref", label = "Ref #", type = FieldDataType.TEXT)
        manager.saveGlobalSchema(listOf(globalField))

        val loaded = manager.getGlobalSchema()
        assertNotNull(loaded)
        assertEquals(1, loaded.size)
        assertEquals("Ref #", loaded[0].label)
    }

    @Test
    fun testDuplicateAliasDetectionLogic() {
        val fields =
            listOf(
                FieldDefinition(name = "Country", import_aliases = listOf("Nation"), type = FieldDataType.TEXT),
                FieldDefinition(name = "Region", import_aliases = listOf("Nation"), type = FieldDataType.TEXT),
            )
        val aliases = fields.map { it.import_aliases?.firstOrNull() ?: it.name }
        val duplicates = aliases.groupBy { it.trim().lowercase() }.filter { it.value.size > 1 }.keys
        assertEquals(1, duplicates.size)
        assertTrue(duplicates.contains("nation"))
    }
}

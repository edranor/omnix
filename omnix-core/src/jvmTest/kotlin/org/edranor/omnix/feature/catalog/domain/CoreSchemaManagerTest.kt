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

package org.edranor.omnix.feature.catalog.domain

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.russhwolf.settings.MapSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.serialization.json.JsonObject
import org.edranor.omnix.data.repository.DatabaseSettingsRepository
import org.edranor.omnix.data.repository.SettingsRepository
import org.edranor.omnix.database.OmnixDatabase
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class CoreSchemaManagerTest {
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
    fun testGetCoreSchema_fallbackToDefaultSchema() {
        val schema = manager.getCoreSchema()
        assertEquals(CoreSchemaManager.DEFAULT_SCHEMA.size, schema.size)
        assertEquals("Images", schema[0].name)
    }

    @Test
    fun testGetCoreSchema_globalSchemaUsedWhenDbSchemaNull() {
        val customField = FieldDefinition(name = "CustomField", label = "Custom Field", type = FieldDataType.TEXT)
        manager.saveGlobalSchema(listOf(customField))

        val loadedManager = CoreSchemaManager(dbSettings, settings)
        val schema = loadedManager.getCoreSchema()

        assertEquals(CoreSchemaManager.DEFAULT_SCHEMA.size + 1, schema.size)
        assertEquals("CustomField", schema.first().name)
        assertTrue(schema.any { it.name == "CustomField" })
    }

    @Test
    fun testGetCoreSchema_dbSchemaTakesPrecedenceOverGlobalSchema() {
        val globalField = FieldDefinition(name = "GlobalField", label = "Global Field", type = FieldDataType.TEXT)
        val dbField = FieldDefinition(name = "DbField", label = "Db Field", type = FieldDataType.TEXT)

        manager.saveGlobalSchema(listOf(globalField))
        manager.saveDatabaseSchema(listOf(dbField))

        val loadedManager = CoreSchemaManager(dbSettings, settings)
        val schema = loadedManager.getCoreSchema()

        assertTrue(schema.any { it.name == "DbField" })
        assertFalse(schema.any { it.name == "GlobalField" })
    }

    @Test
    fun testSaveDatabaseSchema_nullDeletesSetting() {
        val dbField = FieldDefinition(name = "DbField", label = "Db Field", type = FieldDataType.TEXT)
        manager.saveDatabaseSchema(listOf(dbField))
        assertNotNull(manager.getDatabaseSchema())

        manager.saveDatabaseSchema(null)
        assertNull(manager.getDatabaseSchema())
    }

    @Test
    fun testParseToJsonElement_validAndInvalid() {
        val validJson = "{\"key\": \"value\"}"
        val element = manager.parseToJsonElement(validJson)
        assertTrue(element is JsonObject)

        val invalidJson = "not a json"
        val fallback = manager.parseToJsonElement(invalidJson)
        assertTrue(fallback is JsonObject)
        assertEquals(0, fallback.size)

        val emptyJson = ""
        val emptyResult = manager.parseToJsonElement(emptyJson)
        assertTrue(emptyResult is JsonObject)
    }

    @Test
    fun testParseToJsonArray_validAndInvalid() {
        val validJson = "[{\"id\": 1}]"
        val array = manager.parseToJsonArray(validJson)
        assertEquals(1, array.size)

        val notAnArray = "{\"id\": 1}"
        val emptyArray = manager.parseToJsonArray(notAnArray)
        assertEquals(0, emptyArray.size)
    }

    @Test
    fun testParseToJsonObject_validAndInvalid() {
        val validJson = "{\"title\": \"Stamp\"}"
        val obj = manager.parseToJsonObject(validJson)
        assertEquals(1, obj.size)

        val notAnObject = "[\"item1\"]"
        val emptyObj = manager.parseToJsonObject(notAnObject)
        assertEquals(0, emptyObj.size)
    }

    @Test
    fun testParseAndEncodeSchema_roundtrip() {
        val original =
            listOf(
                FieldDefinition(name = "Color", label = "Color", type = FieldDataType.TEXT),
                FieldDefinition(name = "Perforation", label = "Perf", type = FieldDataType.TEXT),
            )
        val encoded = manager.encodeSchema(original)
        val decoded = manager.parseSchema(encoded)

        assertEquals(2, decoded.size)
        assertEquals("Color", decoded[0].name)
        assertEquals("Perforation", decoded[1].name)

        // Invalid JSON returns emptyList
        assertTrue(manager.parseSchema("invalid json").isEmpty())
        assertTrue(manager.parseSchema("").isEmpty())
    }

    @Test
    fun testGetStableNameAndGetAlias() {
        // "source_ref" is an alias for "Data Source Item ID"
        val stableName = manager.getStableName("source_ref")
        assertEquals("Data Source Item ID", stableName)

        // Non-alias returns input string
        val unknown = manager.getStableName("unmapped_field")
        assertEquals("unmapped_field", unknown)

        // getAlias returns first alias of "Data Source Item ID"
        val alias = manager.getAlias("Data Source Item ID")
        assertEquals("data_source_item_id", alias)

        // Unknown stable name returns the input name
        assertEquals("UnknownField", manager.getAlias("UnknownField"))
    }

    @Test
    fun testNormalizeCategorySchema_normalizesAndDeduplicates() {
        val inputSchema =
            listOf(
                FieldDefinition(name = "title", label = "My Title", type = FieldDataType.TEXT),
                FieldDefinition(name = "Title", label = "Another Title", type = FieldDataType.TEXT, template = "\${custom}"),
                FieldDefinition(name = "custom_detail", label = "Custom", type = FieldDataType.TEXT),
            )

        val normalized = manager.normalizeCategorySchema(inputSchema)

        // "title" and "Title" should be deduplicated into 1, preferring the one with template
        val expectedSize = CoreSchemaManager.DEFAULT_SCHEMA.count { !it.ignored } + 1
        assertEquals(expectedSize, normalized.size)
        assertEquals(1, normalized.count { it.name.equals("Title", ignoreCase = true) })
        assertTrue(normalized.any { it.name == "custom_detail" })
        val titleField = normalized.find { it.name.equals("Title", ignoreCase = true) }
        assertNotNull(titleField)
        assertEquals("Title", titleField.name) // Core schema casing
        assertEquals("title", titleField.core_mapping)
        assertEquals("\${custom}", titleField.template)
    }
}

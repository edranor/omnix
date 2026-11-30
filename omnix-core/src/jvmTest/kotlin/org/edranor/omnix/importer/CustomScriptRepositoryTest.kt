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

package org.edranor.omnix.importer

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import org.edranor.omnix.database.Custom_script
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.settings.data.toDomainModel
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CustomScriptRepositoryTest {
    private lateinit var driver: JdbcSqliteDriver
    private lateinit var database: OmnixDatabase
    private lateinit var repository: CustomScriptRepository

    @Before
    fun setup() {
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        OmnixDatabase.Schema.create(driver)
        database = OmnixDatabase(driver)
        repository = CustomScriptRepository(database)
    }

    @After
    fun tearDown() {
        driver.close()
    }

    @Test
    fun testCustomScriptMapper() {
        val dbScript =
            Custom_script(
                id = 42L,
                name = "Test Script",
                script_content = "function process() { return []; }",
            )
        val domainModel = dbScript.toDomainModel()

        assertEquals(42L, domainModel.id)
        assertEquals("Test Script", domainModel.name)
        assertEquals("function process() { return []; }", domainModel.script)
        assertEquals("function process() { return []; }", domainModel.scriptContent)
        assertTrue(domainModel.isEnabled)
        assertNull(domainModel.description)
        assertNull(domainModel.createdAt)
        assertNull(domainModel.updatedAt)
    }

    @Test
    fun testAddAndGetAllScripts() {
        assertTrue(repository.getAllScripts().isEmpty())

        repository.addScript("Script 1", "console.log('1');")
        repository.addScript("Script 2", "console.log('2');")

        val scripts = repository.getAllScripts()
        assertEquals(2, scripts.size)
        assertEquals("Script 1", scripts[0].name)
        assertEquals("console.log('1');", scripts[0].script)
        assertEquals("Script 2", scripts[1].name)
        assertEquals("console.log('2');", scripts[1].script)
    }

    @Test
    fun testGetScriptById() {
        repository.addScript("Sample", "var x = 10;")
        val script = repository.getAllScripts().first()

        val byId = repository.getScriptById(script.id)
        assertNotNull(byId)
        assertEquals(script.id, byId.id)
        assertEquals("Sample", byId.name)
        assertEquals("var x = 10;", byId.script)

        assertNull(repository.getScriptById(9999L))
    }

    @Test
    fun testUpdateScript() {
        repository.addScript("Original", "original content")
        val script = repository.getAllScripts().first()

        repository.updateScript(script.id, "Updated Name", "updated content")

        val updated = repository.getScriptById(script.id)
        assertNotNull(updated)
        assertEquals("Updated Name", updated.name)
        assertEquals("updated content", updated.script)
    }

    @Test
    fun testDeleteScript() {
        repository.addScript("To Delete", "content")
        val script = repository.getAllScripts().first()

        repository.deleteScript(script.id)

        assertNull(repository.getScriptById(script.id))
        assertTrue(repository.getAllScripts().isEmpty())
    }
}

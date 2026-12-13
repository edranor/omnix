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

import com.russhwolf.settings.MapSettings
import kotlinx.coroutines.runBlocking
import org.edranor.omnix.core.utils.ExternalToolsLauncher
import org.edranor.omnix.data.repository.SettingsRepository
import org.edranor.omnix.feature.inventory.domain.ezentry.setNumistaApiKey
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class ToolExecutorTest {
    @Test
    fun testBuildPluginEnvironmentPassesDbPathAndNumistaApiKey() =
        runBlocking {
            val settingsRepository = SettingsRepository(MapSettings())
            settingsRepository.setNumistaApiKey("test-numista-key-123")

            val executor =
                ToolExecutor(
                    launcher = ExternalToolsLauncher(),
                    settingsRepository = settingsRepository,
                    databasePathProvider = { "/tmp/demo_coins.db" },
                )

            val env = executor.buildPluginEnvironment()
            assertEquals("/tmp/demo_coins.db", env["OMNIX_DB_PATH"])
            assertEquals("test-numista-key-123", env["NUMISTA_API_KEY"])
        }

    @Test
    fun testBuildPluginEnvironmentOmitsBlankValues() {
        val settingsRepository = SettingsRepository(MapSettings())

        val executor =
            ToolExecutor(
                launcher = ExternalToolsLauncher(),
                settingsRepository = settingsRepository,
                databasePathProvider = { "" },
            )

        val env = executor.buildPluginEnvironment()
        assertFalse(env.containsKey("OMNIX_DB_PATH"))
        assertFalse(env.containsKey("NUMISTA_API_KEY"))
    }
}

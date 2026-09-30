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

package org.edranor.omnix.core.domain.tools

import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class LifecycleHookRegistryTest {
    @Test
    fun testGetAvailableHooks_returnsLoadedDefinitions() {
        val hooks = LifecycleHookRegistry.getAvailableHooks()
        assertTrue(hooks.isNotEmpty())
        assertTrue(hooks.any { it.id == "MANUAL" })
        assertTrue(hooks.any { it.id == "ON_IMAGE_CHANGED" })
        assertTrue(hooks.any { it.id == "ON_ITEM_IMPORTED" })
        assertTrue(hooks.any { it.id == "ON_ITEM_UPDATED" })
        assertTrue(hooks.any { it.id == "ON_REPORT_COMPLETED" })
        assertTrue(hooks.any { it.id == "ON_BACKUP_COMPLETED" })
    }

    @Test
    fun testGetDisplayName_resolvesConfiguredNames() {
        assertEquals("Manual (UI Menu / Toolbar)", LifecycleHookRegistry.getDisplayName(ToolHook.MANUAL))
        assertEquals("On Image Changed", LifecycleHookRegistry.getDisplayName(ToolHook.ON_IMAGE_CHANGED))
        assertEquals("On Item Imported", LifecycleHookRegistry.getDisplayName(ToolHook.ON_ITEM_IMPORTED))
        assertEquals("On Item Updated", LifecycleHookRegistry.getDisplayName(ToolHook.ON_ITEM_UPDATED))
        assertEquals("On Report Completed", LifecycleHookRegistry.getDisplayName(ToolHook.ON_REPORT_COMPLETED))
        assertEquals("On Backup Completed", LifecycleHookRegistry.getDisplayName(ToolHook.ON_BACKUP_COMPLETED))
    }

    @Test
    fun testGetDescription_returnsNonEmptyDescriptions() {
        val desc = LifecycleHookRegistry.getDescription(ToolHook.ON_IMAGE_CHANGED)
        assertNotNull(desc)
        assertTrue(desc.contains("catalog reference images change"))
    }

    @Test
    fun testGetHookDefinition_resolvesCorrectEvent() {
        val def = LifecycleHookRegistry.getHookDefinition(ToolHook.ON_REPORT_COMPLETED)
        assertNotNull(def)
        assertEquals("ReportCompleted", def.event)
    }
}

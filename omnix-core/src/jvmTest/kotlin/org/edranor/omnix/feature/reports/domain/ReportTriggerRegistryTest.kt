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

package org.edranor.omnix.feature.reports.domain

import org.edranor.omnix.core.events.OmnixEvent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ReportTriggerRegistryTest {
    @Test
    fun testAvailableTriggerEvents_loadedFromRegistry() {
        val triggers = ReportTriggerRegistry.getAvailableTriggerEvents()
        assertTrue(triggers.isNotEmpty(), "Trigger events should not be empty")

        val ids = triggers.map { it.id }
        assertTrue(ids.contains("CATALOG_CHANGED"))
        assertTrue(ids.contains("INVENTORY_CHANGED"))
        assertTrue(ids.contains("IMPORT_COMPLETED"))
        assertTrue(ids.contains("IMAGES_CHANGED"))
        assertTrue(ids.contains("BACKUP_COMPLETED"))

        for (trigger in triggers) {
            assertTrue(trigger.name.isNotBlank(), "Name should not be blank for ${trigger.id}")
            assertTrue(trigger.description.isNotBlank(), "Description should not be blank for ${trigger.id}")
            assertTrue(trigger.events.isNotEmpty(), "Events should not be empty for ${trigger.id}")
        }
    }

    @Test
    fun testFindById() {
        val catalogDef = ReportTriggerRegistry.findById("CATALOG_CHANGED")
        assertNotNull(catalogDef)
        assertEquals("CATALOG_CHANGED", catalogDef.id)

        val backupDef = ReportTriggerRegistry.findById("BACKUP_COMPLETED")
        assertNotNull(backupDef)
        assertEquals("BACKUP_COMPLETED", backupDef.id)

        assertNull(ReportTriggerRegistry.findById("NON_EXISTENT"))
    }

    @Test
    fun testGetMatchingEventIds() {
        assertEquals(
            listOf("CATALOG_CHANGED"),
            ReportTriggerRegistry.getMatchingEventIds(OmnixEvent.ItemImported("item-1")),
        )
        assertEquals(
            listOf("CATALOG_CHANGED"),
            ReportTriggerRegistry.getMatchingEventIds(OmnixEvent.ItemUpdated("item-1")),
        )
        assertEquals(
            listOf("INVENTORY_CHANGED"),
            ReportTriggerRegistry.getMatchingEventIds(
                OmnixEvent.InventoryItemAcquired("inv-1", "item-1"),
            ),
        )
        assertEquals(
            listOf("INVENTORY_CHANGED"),
            ReportTriggerRegistry.getMatchingEventIds(
                OmnixEvent.InventoryStatusChanged("inv-1", "WANTED", "OWNED"),
            ),
        )
        assertEquals(
            listOf("IMPORT_COMPLETED"),
            ReportTriggerRegistry.getMatchingEventIds(
                OmnixEvent.ImportBatchCompleted("colnect", 10, false),
            ),
        )
        assertEquals(
            listOf("IMAGES_CHANGED"),
            ReportTriggerRegistry.getMatchingEventIds(
                OmnixEvent.ImageChanged("hash-123"),
            ),
        )
        assertEquals(
            listOf("IMAGES_CHANGED"),
            ReportTriggerRegistry.getMatchingEventIds(
                OmnixEvent.BulkImagesImported(15, 12),
            ),
        )
        assertEquals(
            listOf("BACKUP_COMPLETED"),
            ReportTriggerRegistry.getMatchingEventIds(
                OmnixEvent.DatabaseBackupCompleted("/path/to/backup.db", 1024L),
            ),
        )
        assertEquals(
            emptyList(),
            ReportTriggerRegistry.getMatchingEventIds(
                OmnixEvent.ReportCompleted("rep-1", "/path/out.html", true),
            ),
        )
    }

    @Test
    fun testReportTriggerEvents_convenienceProperties() {
        assertEquals("CATALOG_CHANGED", ReportTriggerEvents.CATALOG_CHANGED.id)
        assertEquals("INVENTORY_CHANGED", ReportTriggerEvents.INVENTORY_CHANGED.id)
        assertEquals("IMPORT_COMPLETED", ReportTriggerEvents.IMPORT_COMPLETED.id)
        assertEquals("IMAGES_CHANGED", ReportTriggerEvents.IMAGES_CHANGED.id)
        assertEquals("BACKUP_COMPLETED", ReportTriggerEvents.BACKUP_COMPLETED.id)
        assertEquals(5, ReportTriggerEvents.ALL.size)
    }
}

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

package org.edranor.omnix

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.sync.domain.InventoryItemSyncDto
import org.edranor.omnix.feature.sync.domain.SyncDeltaPayload
import org.junit.After
import org.junit.Before
import org.junit.Test
import java.io.File
import java.util.prefs.Preferences
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class AppOrchestratorSyncTest {
    private lateinit var tempDir: File
    private lateinit var orchestrator: AppOrchestrator
    private lateinit var prefs: Preferences

    @Before
    fun setup() {
        tempDir = java.nio.file.Files.createTempDirectory("omnix_sync_orchestrator_test").toFile()
        prefs = Preferences.userRoot().node("omnix_test_${System.currentTimeMillis()}")
        prefs.put("database_workspace_dir", tempDir.absolutePath)
        prefs.put("active_database_name", "test_sync.db")
        orchestrator = AppOrchestrator(prefs = prefs, defaultDatabaseName = "test_sync.db", userHomeDir = tempDir.absolutePath)
        orchestrator.initDatabase()
    }

    @After
    fun tearDown() {
        orchestrator.closeDatabase()
        tempDir.deleteRecursively()
        try {
            prefs.removeNode()
        } catch (_: Exception) {
        }
    }

    @Test
    fun testCreateSnapshotClearsSyncDeltaLog() {
        val dbFile = File(tempDir, "test_sync.db")
        val driver = JdbcSqliteDriver("jdbc:sqlite:${dbFile.absolutePath}")
        val db = OmnixDatabase(driver)
        db.collectiblesQueries.insertSyncDelta(
            id = "delta_101",
            action_type = "INSERT",
            entity_type = "inventory_item",
            entity_id = "inv_1",
            payload = "{}",
            created_at = "2026-10-21",
        )
        val initialCount = db.collectiblesQueries.countSyncDeltas().executeAsOne()
        assertEquals(1L, initialCount)
        driver.close()

        val snapshot = orchestrator.createSnapshot("test_sync.db")
        assertNotNull(snapshot)
        assertTrue(snapshot.exists())
        assertTrue(snapshot.length() > 0)

        // Snapshot must have 0 sync deltas so companion starts clean
        val snapshotDriver = JdbcSqliteDriver("jdbc:sqlite:${snapshot.absolutePath}")
        val snapshotDb = OmnixDatabase(snapshotDriver)
        val snapshotDeltaCount = snapshotDb.collectiblesQueries.countSyncDeltas().executeAsOne()
        snapshotDriver.close()
        snapshot.delete()

        assertEquals(0L, snapshotDeltaCount, "Snapshot served to mobile must have clean sync_delta_log")
    }

    @Test
    fun testMergeDeltasClearsSyncDeltasAndUpdatesDatabase() {
        val payload =
            SyncDeltaPayload(
                deviceId = "TestCompanion",
                timestamp = "2026-10-21",
                inventoryAdditions =
                    listOf(
                        InventoryItemSyncDto(
                            id = "inv_from_companion",
                            status = "OWNED",
                            acquiredFrom = "Table 12",
                        ),
                    ),
            )

        val response = orchestrator.mergeDeltas(payload)
        assertTrue(response.success)
        assertEquals(1, response.mergedRecords)

        // Verify delta log on master is cleared post-merge
        val dbFile = File(tempDir, "test_sync.db")
        val driver = JdbcSqliteDriver("jdbc:sqlite:${dbFile.absolutePath}")
        val db = OmnixDatabase(driver)
        val deltaCount = db.collectiblesQueries.countSyncDeltas().executeAsOne()
        val item = db.collectiblesQueries.getInventoryItemById("inv_from_companion").executeAsOneOrNull()
        driver.close()

        assertEquals(0L, deltaCount, "Master sync_delta_log should be cleared after merge")
        assertNotNull(item, "Merged item must exist in database")
        assertEquals("OWNED", item.status)
        assertEquals("Table 12", item.acquired_from)
    }
}

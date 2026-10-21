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

package org.edranor.omnix.feature.sync

import kotlinx.coroutines.runBlocking
import org.edranor.omnix.feature.api.ActiveItemTracker
import org.edranor.omnix.feature.api.DatabaseSyncProvider
import org.edranor.omnix.feature.api.DefaultActiveItemTracker
import org.edranor.omnix.feature.api.JvmEmbeddedApiServer
import org.edranor.omnix.feature.catalog.data.ImageRepository
import org.edranor.omnix.feature.sync.data.MobileSyncClient
import org.edranor.omnix.feature.sync.domain.PlatformDatabaseRestorer
import org.edranor.omnix.feature.sync.domain.SyncConnectionConfig
import org.junit.After
import org.junit.Before
import org.junit.Test
import java.io.File
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class MobileSyncIntegrationTest {
    private lateinit var server: JvmEmbeddedApiServer
    private lateinit var syncClient: MobileSyncClient
    private var serverPort: Int = 0
    private lateinit var sampleData: ByteArray
    private lateinit var tempRestoredFile: File

    @Before
    fun setup() {
        val tempDb = File.createTempFile("test_source_db_", ".db")
        val tempDriver =
            app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver(
                "jdbc:sqlite:${tempDb.absolutePath}",
            )
        org.edranor.omnix.database.OmnixDatabase.Schema.create(tempDriver)
        tempDriver.close()
        sampleData = tempDb.readBytes()
        tempDb.delete()

        tempRestoredFile = File.createTempFile("test_target_restored_", ".db")
        PlatformDatabaseRestorer.targetPathOverride = tempRestoredFile.absolutePath

        val fakeSyncProvider =
            object : DatabaseSyncProvider {
                override fun getActiveDatabaseName(): String = "test_sync.db"

                override fun getDatabaseSizeBytes(databaseName: String?): Long = sampleData.size.toLong()

                override fun createSnapshot(databaseName: String?): File {
                    val f = File.createTempFile("test_snapshot_", ".db")
                    f.writeBytes(sampleData)
                    return f
                }

                override fun mergeDeltas(
                    payload: org.edranor.omnix.feature.sync.domain.SyncDeltaPayload,
                ): org.edranor.omnix.feature.sync.domain.SyncDeltaResponse {
                    return org.edranor.omnix.feature.sync.domain.SyncDeltaResponse(
                        success = true,
                        mergedRecords = payload.inventoryAdditions.size,
                        message = "Merged ${payload.inventoryAdditions.size} items",
                    )
                }
            }

        val activeItemTracker: ActiveItemTracker = DefaultActiveItemTracker()
        val driver =
            app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver(
                app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver.IN_MEMORY,
            )
        org.edranor.omnix.database.OmnixDatabase.Schema.create(driver)
        val imageRepo = ImageRepository(org.edranor.omnix.database.OmnixDatabase(driver))

        server =
            JvmEmbeddedApiServer(
                activeItemTracker = activeItemTracker,
                imageRepository = imageRepo,
                databaseSyncProvider = fakeSyncProvider,
            )
        assertTrue(server.start(0))
        serverPort = server.boundPort.value
        syncClient = MobileSyncClient()
    }

    @After
    fun teardown() {
        PlatformDatabaseRestorer.targetPathOverride = null
        tempRestoredFile.delete()
        server.stop()
        syncClient.close()
    }

    @Test
    fun testEndToEndSyncMetadataAndDownload() =
        runBlocking {
            val token = server.generateSyncToken(300)
            val config =
                SyncConnectionConfig(
                    host = "127.0.0.1",
                    port = serverPort,
                    token = token,
                    databaseName = "test_sync.db",
                )

            // 1. Fetch info
            val infoResult = syncClient.getSyncInfo(config)
            assertTrue(infoResult.isSuccess, "getSyncInfo should succeed: ${infoResult.exceptionOrNull()?.message}")
            val info = infoResult.getOrNull()
            assertNotNull(info)
            assertEquals("READY", info.status)
            assertEquals("test_sync.db", info.activeDatabase)

            // 2. Download snapshot with progress
            var progressReported = false
            val downloadResult =
                syncClient.downloadSnapshot(config) { bytes, total ->
                    if (bytes > 0) progressReported = true
                }
            assertTrue(downloadResult.isSuccess, "downloadSnapshot should succeed: ${downloadResult.exceptionOrNull()?.message}")
            val snapshot = downloadResult.getOrNull()
            assertNotNull(snapshot)
            assertEquals(sampleData.size, snapshot.data.size)
            assertNotNull(snapshot.sha256)

            // 3. Apply via PlatformDatabaseRestorer
            val applied = PlatformDatabaseRestorer.applyDatabaseSnapshot(snapshot.data)
            assertTrue(applied, "PlatformDatabaseRestorer should report success")
            assertEquals(sampleData.size.toLong(), tempRestoredFile.length())
        }

    @Test
    fun testDownloadSnapshotToSink_chunkedStreamingAndIntegrity() =
        runBlocking {
            val token = server.generateSyncToken(300)
            val config =
                SyncConnectionConfig(
                    host = "127.0.0.1",
                    port = serverPort,
                    token = token,
                    databaseName = "test_sync.db",
                )

            val sink = PlatformDatabaseRestorer.openStagingSink()
            var progressReported = false
            val result =
                syncClient.downloadSnapshotToSink(config, sink) { bytes, total ->
                    if (bytes > 0) progressReported = true
                }

            assertTrue(result.isSuccess, "downloadSnapshotToSink should succeed: ${result.exceptionOrNull()?.message}")
            assertTrue(progressReported, "Progress updates should have been reported")
            assertTrue(tempRestoredFile.exists(), "Restored target file must exist")
            assertEquals(sampleData.size.toLong(), tempRestoredFile.length())
        }

    @Test
    fun testDownloadSnapshotToSink_multiChunkStreaming() =
        runBlocking {
            val token = server.generateSyncToken(300)
            val config =
                SyncConnectionConfig(
                    host = "127.0.0.1",
                    port = serverPort,
                    token = token,
                    databaseName = "test_sync.db",
                )

            val sink = PlatformDatabaseRestorer.openStagingSink()
            val progressSteps = mutableListOf<Long>()
            // sampleData is ~16KB. With chunkSize = 4KB, it requires multiple chunks.
            val result =
                syncClient.downloadSnapshotToSink(config, sink, chunkSize = 4096L) { bytes, _ ->
                    progressSteps.add(bytes)
                }

            assertTrue(result.isSuccess, "downloadSnapshotToSink multi-chunk should succeed: ${result.exceptionOrNull()?.message}")
            assertTrue(progressSteps.size >= 4, "Should have received multiple progress updates across chunks: ${progressSteps.size}")
            assertTrue(tempRestoredFile.exists(), "Restored target file must exist")
            assertEquals(sampleData.size.toLong(), tempRestoredFile.length())
        }

    @Test
    fun testApplyDatabaseSnapshotRejectsInvalidSqliteFile() {
        val invalidBytes = "This is not a valid SQLite database file".encodeToByteArray()
        val result = PlatformDatabaseRestorer.applyDatabaseSnapshot(invalidBytes)
        kotlin.test.assertFalse(result, "PlatformDatabaseRestorer must reject non-SQLite binary payload")
    }

    @Test
    fun testEndToEndPushDeltasAndMerge() =
        runBlocking {
            val token = server.generateSyncToken(300)
            val config =
                SyncConnectionConfig(
                    host = "127.0.0.1",
                    port = serverPort,
                    token = token,
                )

            val payload =
                org.edranor.omnix.feature.sync.domain.SyncDeltaPayload(
                    token = token,
                    deviceId = "Integration-Test-Device",
                    inventoryAdditions =
                        listOf(
                            org.edranor.omnix.feature.sync.domain.InventoryItemSyncDto(
                                id = "inv_e2e_01",
                                status = "OWNED",
                                acquiredFrom = "Bourse Table 99",
                            ),
                        ),
                )

            val result = syncClient.pushDeltas(config, payload)
            assertTrue(result.isSuccess, "pushDeltas should succeed: ${result.exceptionOrNull()?.message}")
            val response = result.getOrNull()
            assertNotNull(response)
            assertTrue(response.success)
            assertEquals(1, response.mergedRecords)
        }
}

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
    private val sampleData = "SQLite format 3\u0000test-database-content-integration".toByteArray(Charsets.UTF_8)

    @Before
    fun setup() {
        val fakeSyncProvider =
            object : DatabaseSyncProvider {
                override fun getActiveDatabaseName(): String = "test_sync.db"

                override fun getDatabaseSizeBytes(databaseName: String?): Long = sampleData.size.toLong()

                override fun createSnapshot(databaseName: String?): File {
                    val f = File.createTempFile("test_snapshot_", ".db")
                    f.writeBytes(sampleData)
                    return f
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
        }
}

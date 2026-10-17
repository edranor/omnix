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

import org.edranor.omnix.feature.sync.domain.SyncConnectionConfig
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class SyncConnectionConfigTest {
    @Test
    fun testParseOmnixCustomUri() {
        val uri = "omnix://sync/192.168.1.50:8765?token=sec_token_123&db=stamps.db"
        val config = SyncConnectionConfig.parse(uri)
        assertNotNull(config)
        assertEquals("192.168.1.50", config.host)
        assertEquals(8765, config.port)
        assertEquals("sec_token_123", config.token)
        assertEquals("stamps.db", config.databaseName)
        assertEquals("http://192.168.1.50:8765", config.baseUrl)
    }

    @Test
    fun testParseHttpUrl() {
        val url = "http://10.0.0.15:9000/api/sync/download?token=tok999"
        val config = SyncConnectionConfig.parse(url)
        assertNotNull(config)
        assertEquals("10.0.0.15", config.host)
        assertEquals(9000, config.port)
        assertEquals("tok999", config.token)
        assertNull(config.databaseName)
        assertEquals("http://10.0.0.15:9000", config.baseUrl)
    }

    @Test
    fun testParseRawHostAndPort() {
        val raw = "192.168.1.200:8765"
        val config = SyncConnectionConfig.parse(raw)
        assertNotNull(config)
        assertEquals("192.168.1.200", config.host)
        assertEquals(8765, config.port)
        assertNull(config.token)
        assertEquals("http://192.168.1.200:8765", config.baseUrl)
    }

    @Test
    fun testParseHostOnlyUsesDefaultPort() {
        val raw = "192.168.1.200"
        val config = SyncConnectionConfig.parse(raw)
        assertNotNull(config)
        assertEquals("192.168.1.200", config.host)
        assertEquals(8765, config.port)
    }

    @Test
    fun testToUriString() {
        val config =
            SyncConnectionConfig(
                host = "192.168.1.10",
                port = 8765,
                token = "secret123",
                databaseName = "collection.db",
            )
        val uri = config.toUriString()
        assertEquals("omnix://sync/192.168.1.10:8765?token=secret123&db=collection.db", uri)
    }
}

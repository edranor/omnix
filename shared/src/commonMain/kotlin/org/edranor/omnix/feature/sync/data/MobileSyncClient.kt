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

package org.edranor.omnix.feature.sync.data

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.onDownload
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.statement.HttpResponse
import io.ktor.http.HttpStatusCode
import kotlinx.serialization.json.Json
import org.edranor.omnix.core.logging.OmnixLogger
import org.edranor.omnix.feature.sync.domain.DownloadedSnapshot
import org.edranor.omnix.feature.sync.domain.SyncConnectionConfig
import org.edranor.omnix.feature.sync.domain.SyncInfoResponse
import org.edranor.omnix.util.sha256

/**
 * Network client responsible for contacting the desktop API server, validating connectivity,
 * and downloading database snapshots over local Wi-Fi.
 *
 * @param client Preconfigured or default [HttpClient] instance.
 */
class MobileSyncClient(
    private val client: HttpClient = HttpClient(),
) {
    private val json = Json { ignoreUnknownKeys = true }

    /**
     * Queries desktop server metadata and verifies reachability and token authentication.
     *
     * @param config The connection configuration (host, port, token).
     * @return [Result] containing [SyncInfoResponse] on success.
     */
    suspend fun getSyncInfo(config: SyncConnectionConfig): Result<SyncInfoResponse> {
        return try {
            val url = "${config.baseUrl}/api/sync/info"
            val response: HttpResponse =
                client.get(url) {
                    if (!config.token.isNullOrBlank()) {
                        parameter("token", config.token)
                    }
                }

            if (response.status == HttpStatusCode.OK) {
                val bodyText: String = response.body()
                val info = json.decodeFromString(SyncInfoResponse.serializer(), bodyText)
                Result.success(info)
            } else if (response.status == HttpStatusCode.Unauthorized) {
                Result.failure(IllegalStateException("Invalid or expired pairing token. Please rescan the QR code on your desktop."))
            } else {
                Result.failure(IllegalStateException("Server returned HTTP ${response.status.value}: ${response.status.description}"))
            }
        } catch (e: Exception) {
            OmnixLogger.e("MobileSyncClient", "Failed to connect to ${config.baseUrl}: ${e.message}", e)
            Result.failure(e)
        }
    }

    /**
     * Downloads the complete SQLite database snapshot from the desktop server with progress updates.
     *
     * @param config The connection configuration.
     * @param onProgress Callback invoked periodically with downloaded bytes and total bytes (if known).
     * @return [Result] containing [DownloadedSnapshot] verified against the server SHA-256 checksum.
     */
    suspend fun downloadSnapshot(
        config: SyncConnectionConfig,
        onProgress: ((bytesDownloaded: Long, totalBytes: Long) -> Unit)? = null,
    ): Result<DownloadedSnapshot> {
        return try {
            val url = "${config.baseUrl}/api/sync/download"
            val response: HttpResponse =
                client.get(url) {
                    if (!config.token.isNullOrBlank()) {
                        parameter("token", config.token)
                    }
                    if (!config.databaseName.isNullOrBlank()) {
                        parameter("db", config.databaseName)
                    }
                    onDownload { bytesSentTotal, contentLength ->
                        onProgress?.invoke(bytesSentTotal, contentLength)
                    }
                }

            if (response.status != HttpStatusCode.OK) {
                return if (response.status == HttpStatusCode.Unauthorized) {
                    Result.failure(IllegalStateException("Invalid or expired pairing token. Please rescan the QR code on desktop."))
                } else {
                    Result.failure(IllegalStateException("Server error HTTP ${response.status.value}: ${response.status.description}"))
                }
            }

            val data: ByteArray = response.body()

            val expectedHash = response.headers["X-Omnix-Database-Hash"]
            if (!expectedHash.isNullOrBlank()) {
                val actualHash = data.sha256()
                if (!actualHash.equals(expectedHash, ignoreCase = true)) {
                    return Result.failure(
                        IllegalStateException("Database integrity check failed. Expected: $expectedHash, got: $actualHash"),
                    )
                }
            }

            val filename =
                response.headers["Content-Disposition"]
                    ?.substringAfter("filename=\"", "")
                    ?.substringBefore("\"", "")
                    ?.takeIf { it.isNotBlank() } ?: "omnix.db"

            Result.success(
                DownloadedSnapshot(
                    data = data,
                    sha256 = expectedHash,
                    filename = filename,
                ),
            )
        } catch (e: Exception) {
            OmnixLogger.e("MobileSyncClient", "Error downloading database snapshot: ${e.message}", e)
            Result.failure(e)
        }
    }

    /**
     * Closes the underlying HTTP client.
     */
    fun close() {
        client.close()
    }
}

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
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.onDownload
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.prepareGet
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsChannel
import io.ktor.http.HttpStatusCode
import io.ktor.utils.io.ByteReadChannel
import io.ktor.utils.io.readAvailable
import kotlinx.serialization.json.Json
import org.edranor.omnix.core.logging.OmnixLogger
import org.edranor.omnix.feature.sync.domain.DownloadedSnapshot
import org.edranor.omnix.feature.sync.domain.PlatformSnapshotSink
import org.edranor.omnix.feature.sync.domain.SyncConnectionConfig
import org.edranor.omnix.feature.sync.domain.SyncInfoResponse
import org.edranor.omnix.util.sha256
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeSource

/**
 * Network client responsible for contacting the desktop API server, validating connectivity,
 * and downloading database snapshots over local Wi-Fi.
 *
 * @param client Preconfigured or default [HttpClient] instance.
 */
class MobileSyncClient(
    private val client: HttpClient =
        HttpClient {
            install(HttpTimeout) {
                requestTimeoutMillis = 600_000L
                connectTimeoutMillis = 30_000L
                socketTimeoutMillis = 600_000L
            }
        },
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
     * Streams the complete SQLite database snapshot directly into a [PlatformSnapshotSink] in 64KB chunks.
     * Peak memory consumption is capped at 64KB, eliminating OutOfMemoryError and GC pauses.
     *
     * @param config The connection configuration.
     * @param sink Target streaming sink receiving data and applying the database.
     * @param onProgress Callback invoked periodically with downloaded bytes and total bytes (if known).
     * @return [Result] containing [Unit] on success.
     */
    suspend fun downloadSnapshotToSink(
        config: SyncConnectionConfig,
        sink: PlatformSnapshotSink,
        onProgress: ((bytesDownloaded: Long, totalBytes: Long) -> Unit)? = null,
    ): Result<Unit> {
        return try {
            val url = "${config.baseUrl}/api/sync/download"
            client.prepareGet(url) {
                if (!config.token.isNullOrBlank()) {
                    parameter("token", config.token)
                }
                if (!config.databaseName.isNullOrBlank()) {
                    parameter("db", config.databaseName)
                }
            }.execute { response ->
                if (response.status != HttpStatusCode.OK) {
                    sink.abort()
                    val msg =
                        if (response.status == HttpStatusCode.Unauthorized) {
                            "Invalid or expired pairing token. Please rescan the QR code on desktop."
                        } else {
                            "Server error HTTP ${response.status.value}: ${response.status.description}"
                        }
                    return@execute Result.failure(IllegalStateException(msg))
                }

                val contentLength = response.headers["Content-Length"]?.toLongOrNull() ?: 0L
                val expectedHash = response.headers["X-Omnix-Database-Hash"]
                val channel: ByteReadChannel = response.bodyAsChannel()
                val buf = ByteArray(262144)
                var bytesDownloaded = 0L
                val timeSource = kotlin.time.TimeSource.Monotonic
                var lastProgressMark = timeSource.markNow()

                while (!channel.isClosedForRead) {
                    val read = channel.readAvailable(buf, 0, buf.size)
                    if (read <= 0) break
                    sink.writeChunk(buf, 0, read)
                    bytesDownloaded += read

                    if (lastProgressMark.elapsedNow() >= 100.milliseconds || bytesDownloaded == contentLength) {
                        lastProgressMark = timeSource.markNow()
                        onProgress?.invoke(bytesDownloaded, contentLength)
                    }
                }
                onProgress?.invoke(bytesDownloaded, contentLength)

                val applied = sink.finishAndApply(expectedHash)
                if (applied) {
                    Result.success(Unit)
                } else {
                    sink.abort()
                    Result.failure(IllegalStateException("Database integrity check or restoration failed."))
                }
            }
        } catch (e: Exception) {
            sink.abort()
            OmnixLogger.e("MobileSyncClient", "Error downloading database snapshot to sink: ${e.message}", e)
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

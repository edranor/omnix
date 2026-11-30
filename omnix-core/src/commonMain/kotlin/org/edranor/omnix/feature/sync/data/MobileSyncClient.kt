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
import io.ktor.client.request.post
import io.ktor.client.request.prepareGet
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsChannel
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.utils.io.ByteReadChannel
import io.ktor.utils.io.readAvailable
import kotlinx.serialization.json.Json
import org.edranor.omnix.core.logging.OmnixLogger
import org.edranor.omnix.feature.sync.domain.DownloadedSnapshot
import org.edranor.omnix.feature.sync.domain.PlatformSnapshotSink
import org.edranor.omnix.feature.sync.domain.SyncConnectionConfig
import org.edranor.omnix.feature.sync.domain.SyncDeltaPayload
import org.edranor.omnix.feature.sync.domain.SyncDeltaResponse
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

    companion object {
        const val DEFAULT_CHUNK_SIZE = 4 * 1024 * 1024L
    }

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
     * Streams the complete SQLite database snapshot directly into a [PlatformSnapshotSink] in chunks.
     * Peak memory consumption is capped at 256KB, eliminating OutOfMemoryError and GC pauses.
     *
     * @param config The connection configuration.
     * @param sink Target streaming sink receiving data and applying the database.
     * @param chunkSize Size of each chunk in bytes (defaults to 4MB).
     * @param onProgress Callback invoked periodically with downloaded bytes and total bytes (if known).
     * @return [Result] containing [Unit] on success.
     */
    suspend fun downloadSnapshotToSink(
        config: SyncConnectionConfig,
        sink: PlatformSnapshotSink,
        chunkSize: Long = DEFAULT_CHUNK_SIZE,
        onProgress: ((bytesDownloaded: Long, totalBytes: Long) -> Unit)? = null,
    ): Result<Unit> {
        return try {
            val url = "${config.baseUrl}/api/sync/download"
            var isChunked = false
            var totalBytes = 0L
            var expectedHash: String? = null
            var firstChunkBytes = 0L

            client.prepareGet(url) {
                if (!config.token.isNullOrBlank()) parameter("token", config.token)
                if (!config.databaseName.isNullOrBlank()) parameter("db", config.databaseName)
                parameter("chunkIndex", 0)
                parameter("chunkSize", chunkSize)
                headers.append("Range", "bytes=0-${chunkSize - 1}")
            }.execute { response ->
                when (response.status) {
                    HttpStatusCode.PartialContent -> {
                        isChunked = true
                        val contentRange = response.headers["Content-Range"]
                        totalBytes = contentRange?.substringAfter("/")?.toLongOrNull() ?: 0L
                        expectedHash = response.headers["X-Omnix-Database-Hash"]
                        firstChunkBytes = readChannelToSink(response.bodyAsChannel(), totalBytes, 0L, sink, onProgress)
                    }
                    HttpStatusCode.OK -> {
                        isChunked = false
                        totalBytes = response.headers["Content-Length"]?.toLongOrNull() ?: 0L
                        expectedHash = response.headers["X-Omnix-Database-Hash"]
                        firstChunkBytes = readChannelToSink(response.bodyAsChannel(), totalBytes, 0L, sink, onProgress)
                    }
                    HttpStatusCode.Unauthorized -> {
                        sink.abort()
                        error("Invalid or expired pairing token. Please rescan the QR code on desktop.")
                    }
                    else -> {
                        sink.abort()
                        error("Server error HTTP ${response.status.value}: ${response.status.description}")
                    }
                }
            }

            if (isChunked && firstChunkBytes < totalBytes) {
                downloadRemainingChunks(config, url, firstChunkBytes, totalBytes, chunkSize, sink, onProgress)
            }

            val applied = sink.finishAndApply(expectedHash)
            if (applied) {
                Result.success(Unit)
            } else {
                sink.abort()
                Result.failure(IllegalStateException("Database integrity check or restoration failed."))
            }
        } catch (e: Exception) {
            sink.abort()
            OmnixLogger.e("MobileSyncClient", "Error downloading database snapshot to sink: ${e.message}", e)
            Result.failure(e)
        }
    }

    private suspend fun downloadRemainingChunks(
        config: SyncConnectionConfig,
        baseUrl: String,
        initialDownloaded: Long,
        totalBytes: Long,
        chunkSize: Long,
        sink: PlatformSnapshotSink,
        onProgress: ((bytesDownloaded: Long, totalBytes: Long) -> Unit)?,
    ) {
        var bytesDownloaded = initialDownloaded
        var chunkIndex = 1

        while (bytesDownloaded < totalBytes) {
            val start = bytesDownloaded
            val end = minOf(start + chunkSize - 1, totalBytes - 1)
            var chunkBytesRead = 0L

            client.prepareGet(baseUrl) {
                if (!config.token.isNullOrBlank()) parameter("token", config.token)
                if (!config.databaseName.isNullOrBlank()) parameter("db", config.databaseName)
                parameter("chunkIndex", chunkIndex)
                parameter("chunkSize", chunkSize)
                headers.append("Range", "bytes=$start-$end")
            }.execute { response ->
                if (response.status != HttpStatusCode.PartialContent && response.status != HttpStatusCode.OK) {
                    error("Failed downloading chunk $chunkIndex: HTTP ${response.status}")
                }
                chunkBytesRead = readChannelToSink(response.bodyAsChannel(), totalBytes, bytesDownloaded, sink, onProgress)
            }

            if (chunkBytesRead <= 0L) {
                error("Received 0 bytes for chunk $chunkIndex at offset $bytesDownloaded of $totalBytes")
            }
            bytesDownloaded += chunkBytesRead
            chunkIndex++
        }
    }

    private suspend fun readChannelToSink(
        channel: ByteReadChannel,
        totalBytes: Long,
        initialBytesDownloaded: Long,
        sink: PlatformSnapshotSink,
        onProgress: ((bytesDownloaded: Long, totalBytes: Long) -> Unit)?,
    ): Long {
        val buf = ByteArray(262144)
        var bytesInThisChannel = 0L
        val timeSource = TimeSource.Monotonic
        var lastProgressMark = timeSource.markNow()

        while (!channel.isClosedForRead) {
            val read = channel.readAvailable(buf, 0, buf.size)
            if (read <= 0) break
            sink.writeChunk(buf, 0, read)
            bytesInThisChannel += read

            val currentTotal = initialBytesDownloaded + bytesInThisChannel
            if (lastProgressMark.elapsedNow() >= 100.milliseconds || currentTotal == totalBytes) {
                lastProgressMark = timeSource.markNow()
                onProgress?.invoke(currentTotal, totalBytes)
            }
        }
        onProgress?.invoke(initialBytesDownloaded + bytesInThisChannel, totalBytes)
        return bytesInThisChannel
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
     * Pushes mobile field acquisitions, image BLOBs, and updates to the desktop master server.
     *
     * @param config The connection configuration (host, port, token).
     * @param payload Compiled field delta records and images.
     * @return [Result] containing [SyncDeltaResponse] summarizing the merge results.
     */
    suspend fun pushDeltas(
        config: SyncConnectionConfig,
        payload: SyncDeltaPayload,
    ): Result<SyncDeltaResponse> {
        return try {
            val url = "${config.baseUrl}/api/sync/merge-deltas"
            val effectivePayload =
                if (payload.token.isNullOrBlank() && !config.token.isNullOrBlank()) {
                    payload.copy(token = config.token)
                } else {
                    payload
                }

            val response: HttpResponse =
                client.post(url) {
                    contentType(ContentType.Application.Json)
                    setBody(json.encodeToString(SyncDeltaPayload.serializer(), effectivePayload))
                }

            val bodyText: String = response.body()
            when (response.status) {
                HttpStatusCode.OK -> {
                    val result = json.decodeFromString(SyncDeltaResponse.serializer(), bodyText)
                    Result.success(result)
                }
                HttpStatusCode.Unauthorized -> {
                    Result.failure(IllegalStateException("Invalid or expired pairing token. Please rescan the QR code on desktop."))
                }
                else -> {
                    val errorDetail =
                        try {
                            json.decodeFromString(SyncDeltaResponse.serializer(), bodyText).message
                        } catch (_: Exception) {
                            "HTTP ${response.status.value}: ${response.status.description}"
                        }
                    Result.failure(IllegalStateException(errorDetail))
                }
            }
        } catch (e: Exception) {
            OmnixLogger.e("MobileSyncClient", "Failed to push deltas to ${config.baseUrl}: ${e.message}", e)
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

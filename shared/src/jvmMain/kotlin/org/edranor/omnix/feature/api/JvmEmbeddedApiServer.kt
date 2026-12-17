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

package org.edranor.omnix.feature.api

import com.sun.net.httpserver.HttpExchange
import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.serialization.Serializable
import org.edranor.omnix.core.AppInfo
import org.edranor.omnix.core.eventbus.AppEventBus
import org.edranor.omnix.core.logging.OmnixLogger
import org.edranor.omnix.core.serialization.AppJson
import org.edranor.omnix.domain.repository.SettingsRepository
import org.edranor.omnix.feature.ai.domain.GeminiAiService
import org.edranor.omnix.feature.catalog.domain.ReferenceItemImageModel
import org.edranor.omnix.feature.catalog.domain.repository.ImageRepository
import org.edranor.omnix.feature.catalog.domain.repository.ReferenceItemsRepository
import org.edranor.omnix.feature.catalog.ui.ImageExportUtils
import org.edranor.omnix.feature.sync.domain.SyncInfoResponse
import java.io.File
import java.io.OutputStream
import java.net.Inet4Address
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.URI
import java.security.MessageDigest
import java.util.Base64
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors

@Serializable
internal data class StatusResponse(
    val status: String,
    val version: String = AppInfo.APP_VERSION,
    val lanIp: String? = null,
    val port: Int? = null,
    val activeItem: ActiveItemInfo? = null,
    val queuePosition: Int? = null,
    val queueTotal: Int = 0,
    val hasNext: Boolean = false,
    val hasPrev: Boolean = false,
)

@Serializable
internal data class StepQueueRequest(
    val skipWithImages: Boolean = false,
    val requireExternalUrl: Boolean = true,
)

@Serializable
internal data class StepQueueResponse(
    val success: Boolean,
    val item: ActiveItemInfo? = null,
    val queuePosition: Int? = null,
    val queueTotal: Int = 0,
    val hasNext: Boolean = false,
    val hasPrev: Boolean = false,
    val endOfQueue: Boolean = false,
    val skippedCount: Int = 0,
    val error: String? = null,
)

@Serializable
internal data class ClipImageRequest(
    val imageUrl: String? = null,
    val imageBase64: String? = null,
    val filename: String? = null,
    val caption: String? = null,
    val targetItemId: String? = null,
    val replace: Boolean? = null,
)

@Serializable
internal data class ClipImageResponse(
    val success: Boolean,
    val itemId: String? = null,
    val itemTitle: String? = null,
    val imageId: String? = null,
    val message: String? = null,
    val error: String? = null,
    val queuePosition: Int? = null,
    val queueTotal: Int = 0,
    val hasNext: Boolean = false,
    val hasPrev: Boolean = false,
)

@Serializable
internal data class IdentifyStampRequest(
    val imageBase64: String? = null,
    val imageUrl: String? = null,
    val apiKey: String? = null,
)

@Serializable
internal data class IdentifyStampResponse(
    val success: Boolean,
    val aiIdentification: org.edranor.omnix.core.domain.tools.AiIdentificationData? = null,
    val queryImageBase64: String? = null,
    val error: String? = null,
)

@Serializable
internal data class ErrorResponse(
    val success: Boolean = false,
    val error: String,
)

@Serializable
internal data class VisualSearchRequest(
    val imageBase64: String? = null,
    val imageUrl: String? = null,
)

@Serializable
internal data class VisualSearchResponse(
    val success: Boolean,
    val matchCount: Int = 0,
    val message: String? = null,
    val error: String? = null,
)

@Serializable
internal data class OpenItemRequest(
    val inventoryItemId: String? = null,
    val referenceItemId: String? = null,
    val sku: String? = null,
    val edit: Boolean = true,
)

@Serializable
internal data class OpenItemResponse(
    val success: Boolean,
    val inventoryItemId: String? = null,
    val referenceItemId: String? = null,
    val title: String? = null,
    val message: String? = null,
    val error: String? = null,
)

internal data class ResolvedItemMatch(
    val itemIds: List<String>,
    val role: String?,
) {
    val itemId: String
        get() = itemIds.first()
}

/**
 * JVM implementation of [ApiServer] utilizing standard library `com.sun.net.httpserver.HttpServer`.
 * Provides a lightweight, zero-dependency local REST API bound to localhost (127.0.0.1).
 *
 * @param activeItemTracker Tracks the currently active reference item in the UI.
 * @param imageRepository Persistence repository for storing clipped images in the database.
 * @param onImageClipped Optional callback invoked when a new image is successfully clipped.
 * @param geminiAiService Optional native service for Cloud Gemini AI stamp identification.
 * @param settingsRepository Optional repository for loading saved API keys.
 * @param appEventBus Optional event bus to notify UI when stamps are identified.
 * @param visualSearchUseCase Optional native visual similarity search use case.
 * @param referenceItemsRepository Optional catalog repository for resolving items by filename and source reference.
 * @param databaseSyncProvider Optional provider for database metadata and atomic snapshots.
 * @param inventoryRepository Optional inventory repository for resolving inventory items on `/api/open-item`.
 * @param storefrontSkuResolver Optional resolver mapping a Storefront SKU to its local inventory item ID.
 * @param onBringToFront Optional desktop callback invoked to restore and focus the Omnix window.
 * @param colnectImporter Optional Colnect QuickJS importer for single-item clipping from Colnect pages.
 * @param publishersRepository Optional publishers repository for resolving catalog publishers during Colnect merges.
 */
@Suppress("LargeClass")
class JvmEmbeddedApiServer(
    private val activeItemTracker: ActiveItemTracker,
    private val imageRepository: ImageRepository,
    private val onImageClipped: ((itemId: String) -> Unit)? = null,
    private val geminiAiService: GeminiAiService? = null,
    private val settingsRepository: SettingsRepository? = null,
    private val appEventBus: AppEventBus? = null,
    private val visualSearchUseCase: org.edranor.omnix.feature.catalog.domain.usecase.NativeVisualSearchUseCase? = null,
    private val referenceItemsRepository: ReferenceItemsRepository? = null,
    private val databaseSyncProvider: DatabaseSyncProvider? = null,
    private val inventoryRepository: org.edranor.omnix.feature.inventory.domain.repository.InventoryRepository? = null,
    private val storefrontSkuResolver: ((String) -> String?)? = null,
    private val onBringToFront: (() -> Unit)? = null,
    private val colnectImporter: org.edranor.omnix.importer.ColnectQuickJsImporter? = null,
    private val publishersRepository: org.edranor.omnix.feature.catalog.domain.repository.PublishersRepository? = null,
) : ApiServer {
    private val json = AppJson

    private val colnectApiHandler: ColnectApiHandler by lazy {
        ColnectApiHandler(
            referenceItemsRepository = referenceItemsRepository,
            imageRepository = imageRepository,
            colnectImporter = colnectImporter,
            appEventBus = appEventBus,
            onBringToFront = onBringToFront,
            publishersRepository = publishersRepository,
        )
    }

    private val syncTokens = ConcurrentHashMap<String, Long>()

    private val _status = MutableStateFlow(ApiServerStatus.STOPPED)
    override val status: StateFlow<ApiServerStatus> = _status.asStateFlow()

    private val _boundPort = MutableStateFlow(8765)
    override val boundPort: StateFlow<Int> = _boundPort.asStateFlow()

    private val _lastError = MutableStateFlow<String?>(null)
    override val lastError: StateFlow<String?> = _lastError.asStateFlow()

    override val localIpAddress: String?
        get() = resolveLanIpAddress()

    override val availableLanIpAddresses: List<String>
        get() = resolveAllLanIpAddresses()

    private var server: HttpServer? = null
    private val lock = Any()

    private var cachedSnapshotFile: File? = null
    private var cachedSnapshotHash: String? = null
    private var cachedSnapshotDbName: String? = null
    private var cachedSnapshotTime: Long = 0L
    private val snapshotCacheLock = Any()

    /**
     * Generates a short-lived sync pairing token for mobile Wi-Fi synchronization.
     *
     * @param validitySeconds The number of seconds the token remains valid.
     * @return Generated pairing token UUID string.
     */
    override fun generateSyncToken(validitySeconds: Long): String {
        val token = java.util.UUID.randomUUID().toString()
        val expiry = System.currentTimeMillis() + (validitySeconds * 1000)
        syncTokens[token] = expiry
        return token
    }

    /**
     * Validates whether a provided sync pairing token is currently active and unexpired.
     *
     * @param token The token string to validate.
     * @return `true` if valid and unexpired; `false` otherwise.
     */
    fun validateSyncToken(token: String?): Boolean {
        if (token.isNullOrBlank()) return false
        val savedKey = settingsRepository?.syncMobileKey?.value
        if (!savedKey.isNullOrBlank() && token == savedKey) {
            return true
        }
        val expiry = syncTokens[token] ?: return false
        if (System.currentTimeMillis() > expiry) {
            syncTokens.remove(token)
            return false
        }
        return true
    }

    private fun isSyncAuthRequired(): Boolean = !settingsRepository?.syncMobileKey?.value.isNullOrBlank() || syncTokens.isNotEmpty()

    override fun start(port: Int): Boolean {
        synchronized(lock) {
            stop()
            try {
                // Bind to wildcard address (0.0.0.0) to allow loopback (127.0.0.1) and LAN mobile devices
                val address = InetSocketAddress(port)
                val newServer = HttpServer.create(address, 0)

                newServer.createContext("/api/status") { exchange ->
                    handleCorsAndRoute(exchange) { handleStatus(exchange) }
                }

                newServer.createContext("/api/clip-image") { exchange ->
                    handleCorsAndRoute(exchange) { handleClipImage(exchange) }
                }

                newServer.createContext("/api/upload-photo") { exchange ->
                    handleCorsAndRoute(exchange) { handleClipImage(exchange) }
                }

                newServer.createContext("/camera") { exchange ->
                    handleCorsAndRoute(exchange) { handleCameraWebPage(exchange) }
                }

                newServer.createContext("/api/identify-stamp") { exchange ->
                    handleCorsAndRoute(exchange) { handleIdentifyStamp(exchange) }
                }

                newServer.createContext("/api/visual-search") { exchange ->
                    handleCorsAndRoute(exchange) { handleVisualSearch(exchange) }
                }

                newServer.createContext("/api/sync/info") { exchange ->
                    handleCorsAndRoute(exchange) { handleSyncInfo(exchange) }
                }

                newServer.createContext("/api/sync/download") { exchange ->
                    handleCorsAndRoute(exchange) { handleSyncDownload(exchange) }
                }

                newServer.createContext("/api/sync/merge-deltas") { exchange ->
                    handleCorsAndRoute(exchange) { handleSyncMergeDeltas(exchange) }
                }

                newServer.createContext("/api/open-item") { exchange ->
                    handleCorsAndRoute(exchange) { handleOpenItem(exchange) }
                }

                newServer.createContext("/api/active-item/next") { exchange ->
                    handleCorsAndRoute(exchange) { handleStepQueue(exchange, direction = 1) }
                }

                newServer.createContext("/api/active-item/prev") { exchange ->
                    handleCorsAndRoute(exchange) { handleStepQueue(exchange, direction = -1) }
                }

                newServer.createContext("/api/colnect/lookup") { exchange ->
                    handleCorsAndRoute(exchange) { handleColnectLookup(exchange) }
                }

                newServer.createContext("/api/colnect/clip-item") { exchange ->
                    handleCorsAndRoute(exchange) { handleColnectClipItem(exchange) }
                }

                val executor =
                    Executors.newFixedThreadPool(4) { runnable ->
                        Thread(runnable, "Omnix-ApiServer-Worker").apply { isDaemon = true }
                    }
                newServer.executor = executor
                newServer.start()

                server = newServer
                _boundPort.value = newServer.address.port
                _lastError.value = null
                _status.value = ApiServerStatus.RUNNING
                OmnixLogger.i("JvmEmbeddedApiServer", "Started successfully on port ${_boundPort.value} (LAN IP: $localIpAddress)")
                return true
            } catch (e: Exception) {
                _status.value = ApiServerStatus.ERROR
                _lastError.value = e.message ?: "Failed to start server on port $port"
                OmnixLogger.e("JvmEmbeddedApiServer", "Failed to start on port $port: ${e.message}", e)
                return false
            }
        }
    }

    override fun stop() {
        synchronized(lock) {
            try {
                clearSnapshotCache()
                server?.stop(0)
                server = null
                _status.value = ApiServerStatus.STOPPED
                _lastError.value = null
                OmnixLogger.i("JvmEmbeddedApiServer", "Stopped")
            } catch (e: Exception) {
                OmnixLogger.e("JvmEmbeddedApiServer", "Error stopping: ${e.message}", e)
            }
        }
    }

    private fun handleCorsAndRoute(
        exchange: HttpExchange,
        block: () -> Unit,
    ) {
        val headers = exchange.responseHeaders
        headers.set("Access-Control-Allow-Origin", "*")
        headers.set("Access-Control-Allow-Methods", "GET, POST, OPTIONS")
        headers.set("Access-Control-Allow-Headers", "Content-Type, Authorization, Range")
        headers.set(
            "Access-Control-Expose-Headers",
            "Content-Range, Accept-Ranges, Content-Length, X-Omnix-Database-Hash, X-Omnix-App-Version",
        )

        if (exchange.requestMethod.equals("OPTIONS", ignoreCase = true)) {
            exchange.sendResponseHeaders(204, -1)
            exchange.close()
            return
        }

        try {
            block()
        } catch (e: Exception) {
            OmnixLogger.e("JvmEmbeddedApiServer", "Handler error: ${e.message}", e)
            sendErrorResponse(exchange, 500, e.message ?: "Internal server error")
        }
    }

    private fun handleStatus(exchange: HttpExchange) {
        if (!exchange.requestMethod.equals("GET", ignoreCase = true)) {
            sendErrorResponse(exchange, 405, "Method Not Allowed")
            return
        }

        val active =
            if (activeItemTracker.hasSpecimenPhotoReceiver()) {
                ActiveItemInfo(
                    id = EZENTRY_SPECIMEN_TARGET_ID,
                    title = "Omnix EZEntry Specimen",
                )
            } else {
                activeItemTracker.activeItem.value
            }
        val queue = activeItemTracker.clipQueue.value
        val response =
            StatusResponse(
                status = "ok",
                version = AppInfo.APP_VERSION,
                lanIp = localIpAddress,
                port = _boundPort.value,
                activeItem = active,
                queuePosition = queue.position,
                queueTotal = queue.total,
                hasNext = queue.hasNext,
                hasPrev = queue.hasPrev,
            )
        sendJsonResponse(exchange, 200, json.encodeToString(StatusResponse.serializer(), response))
    }

    private fun handleStepQueue(
        exchange: HttpExchange,
        direction: Int,
    ) {
        if (!exchange.requestMethod.equals("POST", ignoreCase = true)) {
            sendErrorResponse(exchange, 405, "Method Not Allowed")
            return
        }

        val bodyText = exchange.requestBody.bufferedReader(Charsets.UTF_8).use { it.readText() }.trim()
        val request =
            if (bodyText.isEmpty()) {
                StepQueueRequest()
            } else {
                try {
                    json.decodeFromString(StepQueueRequest.serializer(), bodyText)
                } catch (e: Exception) {
                    val resp = StepQueueResponse(success = false, error = "Invalid JSON: ${e.message}")
                    sendJsonResponse(exchange, 400, json.encodeToString(StepQueueResponse.serializer(), resp))
                    return
                }
            }

        val queue = activeItemTracker.clipQueue.value
        if (queue.itemIds.isEmpty()) {
            val resp =
                StepQueueResponse(
                    success = false,
                    error = "No active item queue. Open an item in browser from Omnix first.",
                )
            sendJsonResponse(exchange, 404, json.encodeToString(StepQueueResponse.serializer(), resp))
            return
        }

        val repo = referenceItemsRepository
        if (repo == null) {
            val resp = StepQueueResponse(success = false, error = "Catalog repository unavailable")
            sendJsonResponse(exchange, 503, json.encodeToString(StepQueueResponse.serializer(), resp))
            return
        }

        var idx =
            when {
                queue.currentIndex in queue.itemIds.indices -> queue.currentIndex + direction
                direction > 0 -> 0
                else -> queue.itemIds.lastIndex
            }
        var skipped = 0

        while (idx in queue.itemIds.indices) {
            val candidate = repo.getReferenceItemByIdSync(queue.itemIds[idx])
            if (candidate == null) {
                skipped++
                idx += direction
                continue
            }
            val externalUrl = candidate.getExternalUrl()
            val hasImage = !candidate.primaryImage.isNullOrBlank()
            if (request.requireExternalUrl && externalUrl.isNullOrBlank()) {
                skipped++
                idx += direction
                continue
            }
            if (request.skipWithImages && hasImage) {
                skipped++
                idx += direction
                continue
            }

            val info = ActiveItemInfo.from(candidate)
            activeItemTracker.updateQueuePosition(idx, info)

            val resp =
                StepQueueResponse(
                    success = true,
                    item = info,
                    queuePosition = idx + 1,
                    queueTotal = queue.total,
                    hasNext = idx < queue.itemIds.lastIndex,
                    hasPrev = idx > 0,
                    endOfQueue = false,
                    skippedCount = skipped,
                )
            sendJsonResponse(exchange, 200, json.encodeToString(StepQueueResponse.serializer(), resp))
            return
        }

        val resp =
            StepQueueResponse(
                success = true,
                item = null,
                queuePosition = queue.position,
                queueTotal = queue.total,
                hasNext = direction < 0 && queue.currentIndex in 0 until queue.itemIds.lastIndex,
                hasPrev = direction > 0 && queue.currentIndex > 0,
                endOfQueue = true,
                skippedCount = skipped,
            )
        sendJsonResponse(exchange, 200, json.encodeToString(StepQueueResponse.serializer(), resp))
    }

    private fun isAllowedLocalBridgeRequest(exchange: HttpExchange): Boolean {
        val remoteAddr = exchange.remoteAddress?.address
        if (remoteAddr == null || !remoteAddr.isLoopbackAddress) {
            return false
        }
        val origin = exchange.requestHeaders.getFirst("Origin")?.trim()?.lowercase()
        if (!origin.isNullOrEmpty() && (origin.startsWith("http://") || origin.startsWith("https://"))) {
            return false
        }
        return true
    }

    private fun handleOpenItem(exchange: HttpExchange) {
        if (!exchange.requestMethod.equals("POST", ignoreCase = true)) {
            sendErrorResponse(exchange, 405, "Method Not Allowed")
            return
        }

        if (!isAllowedLocalBridgeRequest(exchange)) {
            sendErrorResponse(exchange, 403, "Forbidden: /api/open-item only accepts local non-web bridge requests")
            return
        }

        val bodyText = exchange.requestBody.bufferedReader(Charsets.UTF_8).use { it.readText() }
        val request =
            try {
                json.decodeFromString(OpenItemRequest.serializer(), bodyText)
            } catch (e: Exception) {
                val resp = OpenItemResponse(success = false, error = "Invalid JSON: ${e.message}")
                sendJsonResponse(exchange, 400, json.encodeToString(OpenItemResponse.serializer(), resp))
                return
            }

        val requestedInvId = request.inventoryItemId?.trim()?.takeIf { it.isNotEmpty() }
        val requestedRefId = request.referenceItemId?.trim()?.takeIf { it.isNotEmpty() }
        val requestedSku = request.sku?.trim()?.takeIf { it.isNotEmpty() }

        if (requestedInvId == null && requestedRefId == null && requestedSku == null) {
            val resp = OpenItemResponse(success = false, error = "Provide inventoryItemId, referenceItemId, or sku")
            sendJsonResponse(exchange, 400, json.encodeToString(OpenItemResponse.serializer(), resp))
            return
        }

        val resolvedInventoryItem =
            kotlinx.coroutines.runBlocking {
                val invRepo = inventoryRepository ?: return@runBlocking null
                val byId =
                    requestedInvId?.let { id ->
                        invRepo.getInventoryItemById(id).firstOrNull()
                    }
                if (byId != null) return@runBlocking byId

                val skuInvId = requestedSku?.let { sku -> storefrontSkuResolver?.invoke(sku) }
                skuInvId?.let { id ->
                    invRepo.getInventoryItemById(id).firstOrNull()
                }
            }

        if (resolvedInventoryItem != null) {
            val refItem =
                resolvedInventoryItem.referenceItemId?.let { refId ->
                    referenceItemsRepository?.getReferenceItemByIdSync(refId)
                }
            val title = refItem?.title
            appEventBus?.notifyOpenItem(
                org.edranor.omnix.core.eventbus.OpenItemEvent(
                    referenceItemId = resolvedInventoryItem.referenceItemId,
                    inventoryItemId = resolvedInventoryItem.id,
                    openEditDialog = request.edit,
                    requestId = System.nanoTime(),
                ),
            )
            onBringToFront?.invoke()
            val resp =
                OpenItemResponse(
                    success = true,
                    inventoryItemId = resolvedInventoryItem.id,
                    referenceItemId = resolvedInventoryItem.referenceItemId,
                    title = title,
                    message = "Opened inventory item in Omnix",
                )
            sendJsonResponse(exchange, 200, json.encodeToString(OpenItemResponse.serializer(), resp))
            return
        }

        val fallbackRefId = requestedRefId ?: requestedInvId
        val resolvedReferenceItem = fallbackRefId?.let { referenceItemsRepository?.getReferenceItemByIdSync(it) }
        if (resolvedReferenceItem != null) {
            appEventBus?.notifyOpenItem(
                org.edranor.omnix.core.eventbus.OpenItemEvent(
                    referenceItemId = resolvedReferenceItem.id,
                    inventoryItemId = null,
                    openEditDialog = request.edit,
                    requestId = System.nanoTime(),
                ),
            )
            onBringToFront?.invoke()
            val resp =
                OpenItemResponse(
                    success = true,
                    referenceItemId = resolvedReferenceItem.id,
                    title = resolvedReferenceItem.title,
                    message = "Opened reference item in Omnix",
                )
            sendJsonResponse(exchange, 200, json.encodeToString(OpenItemResponse.serializer(), resp))
            return
        }

        val resp =
            OpenItemResponse(
                success = false,
                error = "Item not found in the active Omnix database",
            )
        sendJsonResponse(exchange, 404, json.encodeToString(OpenItemResponse.serializer(), resp))
    }

    private fun handleColnectLookup(exchange: HttpExchange) {
        if (!exchange.requestMethod.equals("GET", ignoreCase = true)) {
            sendErrorResponse(exchange, 405, "Method Not Allowed")
            return
        }
        if (!isAllowedLocalBridgeRequest(exchange)) {
            sendErrorResponse(exchange, 403, "Forbidden: /api/colnect/lookup only accepts local non-web bridge requests")
            return
        }
        val queryParams = parseQueryParams(exchange.requestURI)
        val urlOrId = queryParams["url"] ?: queryParams["colnectId"]
        val (statusCode, response) = colnectApiHandler.lookup(urlOrId)
        sendJsonResponse(exchange, statusCode, json.encodeToString(ColnectLookupResponse.serializer(), response))
    }

    private fun handleColnectClipItem(exchange: HttpExchange) {
        if (!exchange.requestMethod.equals("POST", ignoreCase = true)) {
            sendErrorResponse(exchange, 405, "Method Not Allowed")
            return
        }
        if (!isAllowedLocalBridgeRequest(exchange)) {
            sendErrorResponse(exchange, 403, "Forbidden: /api/colnect/clip-item only accepts local non-web bridge requests")
            return
        }
        val bodyText = exchange.requestBody.bufferedReader(Charsets.UTF_8).use { it.readText() }
        val request =
            try {
                json.decodeFromString(ColnectClipItemRequest.serializer(), bodyText)
            } catch (e: Exception) {
                val resp = ColnectClipItemResponse(success = false, error = "Invalid JSON: ${e.message}")
                sendJsonResponse(exchange, 400, json.encodeToString(ColnectClipItemResponse.serializer(), resp))
                return
            }
        val (statusCode, response) = kotlinx.coroutines.runBlocking { colnectApiHandler.clipItem(request) }
        sendJsonResponse(exchange, statusCode, json.encodeToString(ColnectClipItemResponse.serializer(), response))
    }

    private fun handleCameraWebPage(exchange: HttpExchange) {
        if (!exchange.requestMethod.equals("GET", ignoreCase = true)) {
            sendErrorResponse(exchange, 405, "Method Not Allowed")
            return
        }

        val uri = exchange.requestURI
        val queryParams =
            (uri.query ?: "")
                .split("&")
                .mapNotNull {
                    val parts = it.split("=", limit = 2)
                    if (parts.isNotEmpty() && parts[0].isNotEmpty()) {
                        parts[0] to (parts.getOrNull(1) ?: "")
                    } else {
                        null
                    }
                }.toMap()
        val paramItemId = queryParams["itemId"] ?: ""
        val paramMode = queryParams["mode"] ?: "clip"

        val html = CameraWebPage.generateHtml(paramItemId, paramMode)
        val bytes = html.toByteArray(Charsets.UTF_8)
        exchange.responseHeaders.set("Content-Type", "text/html; charset=utf-8")
        exchange.sendResponseHeaders(200, bytes.size.toLong())
        val os: OutputStream = exchange.responseBody
        os.write(bytes)
        os.close()
    }

    private fun handleIdentifyStamp(exchange: HttpExchange) {
        if (!exchange.requestMethod.equals("POST", ignoreCase = true)) {
            sendErrorResponse(exchange, 405, "Method Not Allowed")
            return
        }

        val contentType = exchange.requestHeaders.getFirst("Content-Type") ?: ""
        var imageBytes: ByteArray? = null
        var passedApiKey: String? = null

        if (contentType.contains("application/json", ignoreCase = true)) {
            val bodyText = exchange.requestBody.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val request =
                try {
                    json.decodeFromString(IdentifyStampRequest.serializer(), bodyText)
                } catch (e: Exception) {
                    val resp = IdentifyStampResponse(success = false, error = "Invalid JSON: ${e.message}")
                    sendJsonResponse(exchange, 400, json.encodeToString(IdentifyStampResponse.serializer(), resp))
                    return
                }
            passedApiKey = request.apiKey
            val b64 = request.imageBase64
            if (!b64.isNullOrEmpty()) {
                val cleanB64 = if (b64.contains(",")) b64.substringAfter(",") else b64
                imageBytes =
                    try {
                        Base64.getDecoder().decode(cleanB64)
                    } catch (e: Exception) {
                        val resp = IdentifyStampResponse(success = false, error = "Invalid base64: ${e.message}")
                        sendJsonResponse(exchange, 400, json.encodeToString(IdentifyStampResponse.serializer(), resp))
                        return
                    }
            } else if (!request.imageUrl.isNullOrEmpty()) {
                imageBytes =
                    try {
                        URI(request.imageUrl).toURL().openStream().use { it.readBytes() }
                    } catch (e: Exception) {
                        val resp = IdentifyStampResponse(success = false, error = "Failed to download imageUrl: ${e.message}")
                        sendJsonResponse(exchange, 400, json.encodeToString(IdentifyStampResponse.serializer(), resp))
                        return
                    }
            }
        } else {
            imageBytes = exchange.requestBody.readBytes()
        }

        if (imageBytes == null || imageBytes.isEmpty()) {
            val resp = IdentifyStampResponse(success = false, error = "No image data provided")
            sendJsonResponse(exchange, 400, json.encodeToString(IdentifyStampResponse.serializer(), resp))
            return
        }

        val uri = exchange.requestURI
        val queryParams =
            (uri.query ?: "")
                .split("&")
                .mapNotNull {
                    val parts = it.split("=", limit = 2)
                    if (parts.isNotEmpty() && parts[0].isNotEmpty()) {
                        parts[0] to (parts.getOrNull(1) ?: "")
                    } else {
                        null
                    }
                }.toMap()
        val queryApiKey = queryParams["apiKey"]?.takeIf { it.isNotBlank() }
        val explicitKeyOverride = passedApiKey?.trim()?.takeIf { it.isNotEmpty() } ?: queryApiKey
        val service = geminiAiService
        if (service == null) {
            val resp = IdentifyStampResponse(success = false, error = "Vision AI service is not initialized.")
            sendJsonResponse(exchange, 503, json.encodeToString(IdentifyStampResponse.serializer(), resp))
            return
        }

        val queryCategory = queryParams["category"]?.takeIf { it.isNotBlank() }
        val visionConfig =
            org.edranor.omnix.feature.ai.domain.VisionAiConfig.resolveFromSettings(
                settingsRepository = settingsRepository,
                providerOverride =
                    if (service !is org.edranor.omnix.feature.ai.domain.VisionAiService) {
                        org.edranor.omnix.feature.ai.domain.VisionAiProvider.GEMINI
                    } else {
                        null
                    },
                explicitApiKeyOverride = explicitKeyOverride,
            ).copy(categoryName = queryCategory)

        if (visionConfig.provider.requiresApiKey && visionConfig.apiKey.isNullOrBlank()) {
            val resp =
                IdentifyStampResponse(
                    success = false,
                    error = "${visionConfig.provider.displayName} API key is missing. Please configure it in Omnix Settings -> APIs.",
                )
            sendJsonResponse(exchange, 400, json.encodeToString(IdentifyStampResponse.serializer(), resp))
            return
        }

        val result =
            kotlinx.coroutines.runBlocking {
                if (service is org.edranor.omnix.feature.ai.domain.VisionAiService) {
                    service.identifyItem(imageBytes, visionConfig)
                } else {
                    service.identifyStamp(imageBytes, visionConfig.apiKey.orEmpty())
                }
            }

        result.onSuccess { data ->
            val dataUri = "data:image/jpeg;base64," + Base64.getEncoder().encodeToString(imageBytes)
            appEventBus?.notifyAiIdentified(data, dataUri)
            val response =
                IdentifyStampResponse(
                    success = true,
                    aiIdentification = data,
                    queryImageBase64 = dataUri,
                )
            sendJsonResponse(exchange, 200, json.encodeToString(IdentifyStampResponse.serializer(), response))
        }.onFailure { err ->
            val errorMsg = err.message ?: "Stamp identification failed"
            val response = IdentifyStampResponse(success = false, error = errorMsg)
            sendJsonResponse(exchange, 500, json.encodeToString(IdentifyStampResponse.serializer(), response))
        }
    }

    private fun handleVisualSearch(exchange: HttpExchange) {
        if (!exchange.requestMethod.equals("POST", ignoreCase = true)) {
            sendErrorResponse(exchange, 405, "Method Not Allowed")
            return
        }

        val contentType = exchange.requestHeaders.getFirst("Content-Type") ?: ""
        var imageBytes: ByteArray? = null

        if (contentType.contains("application/json", ignoreCase = true)) {
            val bodyText = exchange.requestBody.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val request =
                try {
                    json.decodeFromString(VisualSearchRequest.serializer(), bodyText)
                } catch (e: Exception) {
                    val resp = VisualSearchResponse(success = false, error = "Invalid JSON: ${e.message}")
                    sendJsonResponse(exchange, 400, json.encodeToString(VisualSearchResponse.serializer(), resp))
                    return
                }
            val b64 = request.imageBase64
            if (!b64.isNullOrEmpty()) {
                val cleanB64 = if (b64.contains(",")) b64.substringAfter(",") else b64
                imageBytes =
                    try {
                        Base64.getDecoder().decode(cleanB64)
                    } catch (e: Exception) {
                        val resp = VisualSearchResponse(success = false, error = "Invalid base64: ${e.message}")
                        sendJsonResponse(exchange, 400, json.encodeToString(VisualSearchResponse.serializer(), resp))
                        return
                    }
            } else if (!request.imageUrl.isNullOrEmpty()) {
                imageBytes =
                    try {
                        URI(request.imageUrl).toURL().openStream().use { it.readBytes() }
                    } catch (e: Exception) {
                        val resp = VisualSearchResponse(success = false, error = "Failed to download imageUrl: ${e.message}")
                        sendJsonResponse(exchange, 400, json.encodeToString(VisualSearchResponse.serializer(), resp))
                        return
                    }
            }
        } else {
            imageBytes = exchange.requestBody.readBytes()
        }

        if (imageBytes == null || imageBytes.isEmpty()) {
            val resp = VisualSearchResponse(success = false, error = "No image data provided")
            sendJsonResponse(exchange, 400, json.encodeToString(VisualSearchResponse.serializer(), resp))
            return
        }

        val useCase = visualSearchUseCase
        if (useCase == null) {
            val resp = VisualSearchResponse(success = false, error = "Visual search engine is not initialized.")
            sendJsonResponse(exchange, 503, json.encodeToString(VisualSearchResponse.serializer(), resp))
            return
        }

        val payload = useCase.execute(imageBytes)
        if (payload == null) {
            val resp = VisualSearchResponse(success = false, error = "Could not decode image or compute perceptual features.")
            sendJsonResponse(exchange, 400, json.encodeToString(VisualSearchResponse.serializer(), resp))
            return
        }

        appEventBus?.notifyVisualSearchResults(payload)

        val response =
            VisualSearchResponse(
                success = true,
                matchCount = payload.matches.size,
                message = "Visual similarity search completed with ${payload.matches.size} candidate match(es).",
            )
        sendJsonResponse(exchange, 200, json.encodeToString(VisualSearchResponse.serializer(), response))
    }

    private fun handleClipImage(exchange: HttpExchange) {
        if (!exchange.requestMethod.equals("POST", ignoreCase = true)) {
            sendErrorResponse(exchange, 405, "Method Not Allowed")
            return
        }

        val bodyText = exchange.requestBody.bufferedReader(Charsets.UTF_8).use { it.readText() }
        val request =
            try {
                json.decodeFromString(ClipImageRequest.serializer(), bodyText)
            } catch (e: Exception) {
                val resp = ClipImageResponse(success = false, error = "Invalid JSON: ${e.message}")
                sendJsonResponse(exchange, 400, json.encodeToString(ClipImageResponse.serializer(), resp))
                return
            }

        val candidateFilename =
            request.filename?.trim()?.takeIf { it.isNotEmpty() }
                ?: request.imageUrl?.trim()?.takeIf { it.isNotEmpty() }
                    ?.substringAfterLast('/')
                    ?.substringBefore('?')

        val resolvedFromFilename =
            if (!candidateFilename.isNullOrBlank() && referenceItemsRepository != null) {
                resolveItemByFilename(candidateFilename, referenceItemsRepository)
            } else {
                null
            }

        val trimmedTargetId = request.targetItemId?.trim()
        val isSpecialSpecimenTarget =
            trimmedTargetId == EZENTRY_SPECIMEN_TARGET_ID || trimmedTargetId == CATALOG_PAGE_TARGET_ID
        val targetIsSpecimenReceiver =
            isSpecialSpecimenTarget ||
                (
                    trimmedTargetId.isNullOrEmpty() &&
                        resolvedFromFilename == null &&
                        activeItemTracker.hasSpecimenPhotoReceiver()
                )

        if (targetIsSpecimenReceiver && tryHandleSpecimenReceiverUpload(exchange, request, candidateFilename, isSpecialSpecimenTarget)) {
            return
        }

        val targetItemIds = resolveTargetItemIds(request, resolvedFromFilename)
        if (targetItemIds.isEmpty()) {
            val resp =
                ClipImageResponse(
                    success = false,
                    error = "No item is currently active in Omnix and no targetItemId was provided",
                )
            sendJsonResponse(exchange, 400, json.encodeToString(ClipImageResponse.serializer(), resp))
            return
        }

        val imageBytes = obtainValidClipImageBytes(exchange, request) ?: return
        val originalFilename = candidateFilename ?: "clipped-image.jpg"
        val caption = ImageExportUtils.cleanCaption(request.caption)
        val activeItemId = activeItemTracker.activeItem.value?.id
        val orderedTargetIds =
            if (activeItemId != null && activeItemId in targetItemIds) {
                listOf(activeItemId) + targetItemIds.filter { it != activeItemId }
            } else {
                targetItemIds
            }

        var primaryItemId = orderedTargetIds.first()
        var primaryImageId = ""
        var primaryMessage = "Image attached successfully"

        orderedTargetIds.forEachIndexed { index, itemId ->
            val (imageId, message) =
                saveOrUpdateImage(
                    targetItemId = itemId,
                    imageBytes = imageBytes,
                    originalFilename = originalFilename,
                    caption = caption,
                    resolvedRole = resolvedFromFilename?.role,
                    replace = request.replace,
                )
            if (index == 0) {
                primaryItemId = itemId
                primaryImageId = imageId
                primaryMessage =
                    if (orderedTargetIds.size > 1) {
                        "$message (${orderedTargetIds.size} matching items)"
                    } else {
                        message
                    }
            }
            onImageClipped?.invoke(itemId)
        }

        val response = buildClipSuccessResponse(primaryItemId, primaryImageId, primaryMessage)
        sendJsonResponse(exchange, 200, json.encodeToString(ClipImageResponse.serializer(), response))
    }

    private fun buildClipSuccessResponse(
        itemId: String,
        imageId: String,
        message: String,
    ): ClipImageResponse {
        val activeTitle = activeItemTracker.activeItem.value?.takeIf { it.id == itemId }?.title
        val itemTitle = activeTitle ?: referenceItemsRepository?.getReferenceItemByIdSync(itemId)?.title
        val queue = activeItemTracker.clipQueue.value
        return ClipImageResponse(
            success = true,
            itemId = itemId,
            itemTitle = itemTitle,
            imageId = imageId,
            message = message,
            queuePosition = queue.position,
            queueTotal = queue.total,
            hasNext = queue.hasNext,
            hasPrev = queue.hasPrev,
        )
    }

    private fun tryHandleSpecimenReceiverUpload(
        exchange: HttpExchange,
        request: ClipImageRequest,
        candidateFilename: String?,
        isSpecialTarget: Boolean,
    ): Boolean {
        val imageBytes = obtainValidClipImageBytes(exchange, request) ?: return true
        val trimmedTarget = request.targetItemId?.trim()
        val isCatalogPage = trimmedTarget == CATALOG_PAGE_TARGET_ID
        val originalFilename = candidateFilename ?: if (isCatalogPage) "catalog-page.jpg" else "camera-specimen.jpg"
        if (!activeItemTracker.deliverSpecimenPhoto(imageBytes, originalFilename)) {
            if (isSpecialTarget) {
                val resp =
                    ClipImageResponse(
                        success = false,
                        error = "Omnix capture dialog is not open. Re-open it in Omnix and try again.",
                    )
                sendJsonResponse(exchange, 409, json.encodeToString(ClipImageResponse.serializer(), resp))
                return true
            }
            return false
        }
        val response =
            ClipImageResponse(
                success = true,
                itemId = if (isCatalogPage) CATALOG_PAGE_TARGET_ID else EZENTRY_SPECIMEN_TARGET_ID,
                itemTitle = if (isCatalogPage) "Catalog Page Scan" else "Omnix EZEntry Specimen",
                message =
                    if (isCatalogPage) {
                        "Photo delivered to Omnix Catalog Page Scanner"
                    } else {
                        "Photo delivered to Omnix EZEntry specimen buffer"
                    },
            )
        sendJsonResponse(exchange, 200, json.encodeToString(ClipImageResponse.serializer(), response))
        return true
    }

    private fun obtainValidClipImageBytes(
        exchange: HttpExchange,
        request: ClipImageRequest,
    ): ByteArray? {
        val imageBytes =
            try {
                resolveImageBytes(request)
            } catch (e: Exception) {
                val resp = ClipImageResponse(success = false, error = "Failed to obtain image: ${e.message}")
                sendJsonResponse(exchange, 400, json.encodeToString(ClipImageResponse.serializer(), resp))
                return null
            }
        if (imageBytes == null || imageBytes.isEmpty()) {
            val resp = ClipImageResponse(success = false, error = "No image data or URL provided")
            sendJsonResponse(exchange, 400, json.encodeToString(ClipImageResponse.serializer(), resp))
            return null
        }
        return imageBytes
    }

    private fun resolveTargetItemIds(
        request: ClipImageRequest,
        resolvedFromFilename: ResolvedItemMatch?,
    ): List<String> {
        val explicitTargetId = request.targetItemId?.trim()?.takeIf { it.isNotEmpty() }
        if (explicitTargetId != null) {
            return resolveExplicitTargetIds(explicitTargetId)
        }
        if (resolvedFromFilename != null && resolvedFromFilename.itemIds.isNotEmpty()) {
            return resolvedFromFilename.itemIds
        }
        return listOfNotNull(activeItemTracker.activeItem.value?.id)
    }

    private fun resolveExplicitTargetIds(explicitTargetId: String): List<String> {
        val repo = referenceItemsRepository ?: return listOf(explicitTargetId)
        if (!explicitTargetId.contains("-")) return listOf(explicitTargetId)
        if (repo.getReferenceItemByIdSync(explicitTargetId) != null) return listOf(explicitTargetId)
        val resolvedTarget = resolveItemByFilename(explicitTargetId, repo)
        return resolvedTarget?.itemIds?.takeIf { it.isNotEmpty() } ?: listOf(explicitTargetId)
    }

    private fun saveOrUpdateImage(
        targetItemId: String,
        imageBytes: ByteArray,
        originalFilename: String,
        caption: String?,
        resolvedRole: String?,
        replace: Boolean?,
    ): Pair<String, String> {
        val existingImages = imageRepository.getImagesListForReferenceItem(targetItemId)
        val existingToReplace =
            if (replace == false) {
                null
            } else {
                findExistingImageToReplace(
                    existingImages = existingImages,
                    originalFilename = originalFilename,
                    resolvedRole = resolvedRole,
                    forceReplace = (replace == true),
                )
            }

        return if (existingToReplace != null) {
            kotlinx.coroutines.runBlocking {
                imageRepository.updateReferenceItemImage(
                    id = existingToReplace.id,
                    originalFilename = originalFilename,
                    imageData = imageBytes,
                )
                if (caption != null) {
                    imageRepository.updateImageCaption(existingToReplace.id, caption)
                }
            }
            Pair(existingToReplace.id, "Image replaced successfully")
        } else {
            val (isPrimary, isAlt) = computePrimaryAndAltStatus(existingImages, resolvedRole ?: originalFilename)
            val maxSort = existingImages.maxOfOrNull { it.sortOrder } ?: -1L
            val imageId =
                imageRepository.insertImage(
                    itemId = targetItemId,
                    imageData = imageBytes,
                    originalFilename = originalFilename,
                    caption = caption,
                    isPrimary = isPrimary,
                    isAltImage = isAlt,
                    sortOrder = maxSort + 1,
                )
            Pair(imageId, "Image attached successfully")
        }
    }

    internal fun resolveItemByFilename(
        filename: String,
        repository: ReferenceItemsRepository,
    ): ResolvedItemMatch? {
        val cleanName = filename.trim().substringAfterLast('/').substringAfterLast('\\')
        val firstDash = cleanName.indexOf('-')
        if (firstDash <= 0) return null

        val sourceStr = cleanName.substring(0, firstDash).trim()
        val restAndExt = cleanName.substring(firstDash + 1).trim()
        if (restAndExt.isEmpty()) return null

        val rest = if (restAndExt.contains('.')) restAndExt.substringBeforeLast('.') else restAndExt
        if (rest.isEmpty()) return null

        val dataSources = repository.getAllDataSources()
        val matchedSource =
            dataSources.firstOrNull {
                it.name.equals(sourceStr, ignoreCase = true) ||
                    it.id.equals(sourceStr, ignoreCase = true) ||
                    (it.code != null && it.code.equals(sourceStr, ignoreCase = true))
            } ?: return null

        val sourceId = matchedSource.id

        val directMatch = repository.getReferenceItemIdBySource(sourceId, rest)
        if (directMatch != null) {
            return ResolvedItemMatch(itemIds = listOf(directMatch), role = null)
        }

        val allSourceRefs = repository.getAllDataSourceItemIdsForDataSource(sourceId)
        val segments = rest.split("-")
        for (i in segments.size downTo 1) {
            val prefix = segments.take(i).joinToString("-")
            val role = if (i < segments.size) segments.drop(i).joinToString("-") else null
            val match = matchSegmentPrefix(prefix, allSourceRefs, sourceId, repository, role)
            if (match != null) return match
        }

        return null
    }

    private fun matchSegmentPrefix(
        prefix: String,
        allSourceRefs: List<String>,
        sourceId: String,
        repository: ReferenceItemsRepository,
        role: String?,
    ): ResolvedItemMatch? {
        val exactMatches = allSourceRefs.filter { it == prefix || it.startsWith("$prefix-") }
        if (exactMatches.isNotEmpty()) {
            val matchedRefs = exactMatches.filter { it == prefix }.ifEmpty { exactMatches }
            val itemIds = matchedRefs.mapNotNull { repository.getReferenceItemIdBySource(sourceId, it) }.distinct()
            if (itemIds.isNotEmpty()) {
                return ResolvedItemMatch(itemIds = itemIds, role = role)
            }
        }

        val hashRegex = Regex("^${Regex.escape(prefix)}_[a-f0-9]{8,32}(?:-.*)?$", RegexOption.IGNORE_CASE)
        val hashMatches = allSourceRefs.filter { it.matches(hashRegex) }
        if (hashMatches.isNotEmpty()) {
            val itemIds = hashMatches.mapNotNull { repository.getReferenceItemIdBySource(sourceId, it) }.distinct()
            if (itemIds.isNotEmpty()) {
                return ResolvedItemMatch(itemIds = itemIds, role = role)
            }
        }

        return null
    }

    private fun findExistingImageToReplace(
        existingImages: List<ReferenceItemImageModel>,
        originalFilename: String,
        resolvedRole: String?,
        forceReplace: Boolean = false,
    ): ReferenceItemImageModel? {
        if (existingImages.isEmpty()) return null

        val cleanName = originalFilename.trim().substringAfterLast('/').substringAfterLast('\\')
        val nameWithoutExt = if (cleanName.contains('.')) cleanName.substringBeforeLast('.') else cleanName

        val exactMatch =
            existingImages.firstOrNull { img ->
                val orig = img.originalFilename
                orig.equals(cleanName, ignoreCase = true) ||
                    (orig != null && orig.substringBeforeLast('.').equals(nameWithoutExt, ignoreCase = true))
            }
        if (exactMatch != null) return exactMatch

        if (resolvedRole != null) {
            val roleMatch =
                existingImages.firstOrNull {
                    val ex = it.originalFilename ?: ""
                    val exWithoutExt = ex.substringBeforeLast('.')
                    ex.equals(resolvedRole, ignoreCase = true) ||
                        exWithoutExt.equals(resolvedRole, ignoreCase = true) ||
                        (resolvedRole.equals("front", ignoreCase = true) && it.isPrimary == 1L)
                }
            if (roleMatch != null) return roleMatch
        }

        if ((resolvedRole == null || resolvedRole.equals("image", ignoreCase = true)) && existingImages.size == 1) {
            return existingImages.first()
        }

        if (forceReplace) {
            return existingImages.firstOrNull { it.isPrimary == 1L } ?: existingImages.first()
        }

        return null
    }

    private fun computePrimaryAndAltStatus(
        existingImages: List<ReferenceItemImageModel>,
        roleOrFilename: String,
    ): Pair<Boolean, Long> {
        val lower = roleOrFilename.lowercase()
        val isAlt =
            if (lower.contains("watermark") || lower.endsWith("back") || lower.contains("-back")) {
                1L
            } else {
                0L
            }

        val maxSort = existingImages.maxOfOrNull { it.sortOrder } ?: -1L
        if (maxSort == -1L) {
            return Pair(true, isAlt)
        }

        val incomingRank =
            when {
                lower.contains("front") -> 1
                lower.contains("back") -> 3
                lower.contains("watermark") || lower.contains("wmk") -> 2
                else -> 1
            }

        val currentPrimary = existingImages.find { it.isPrimary == 1L }
        val isPrimary =
            if (currentPrimary != null) {
                val currentName = currentPrimary.originalFilename?.lowercase() ?: ""
                val currentRank =
                    when {
                        currentName.contains("front") -> 1
                        currentName.contains("back") -> 3
                        currentName.contains("watermark") || currentName.contains("wmk") -> 2
                        else -> 1
                    }
                incomingRank < currentRank
            } else {
                true
            }

        return Pair(isPrimary, isAlt)
    }

    private fun resolveImageBytes(request: ClipImageRequest): ByteArray? {
        val b64 = request.imageBase64?.trim()
        if (!b64.isNullOrEmpty()) {
            val cleanB64 =
                if (b64.contains(",")) {
                    b64.substringAfter(",")
                } else {
                    b64
                }
            return Base64.getDecoder().decode(cleanB64)
        }

        val urlStr = request.imageUrl?.trim()
        if (!urlStr.isNullOrEmpty()) {
            val uri = URI(urlStr)
            return uri.toURL().openStream().use { it.readBytes() }
        }

        return null
    }

    private fun parseQueryParams(uri: URI): Map<String, String> {
        return (uri.query ?: "")
            .split("&")
            .mapNotNull {
                val parts = it.split("=", limit = 2)
                if (parts.isNotEmpty() && parts[0].isNotEmpty()) {
                    parts[0] to (parts.getOrNull(1) ?: "")
                } else {
                    null
                }
            }.toMap()
    }

    private fun handleSyncInfo(exchange: HttpExchange) {
        if (!exchange.requestMethod.equals("GET", ignoreCase = true)) {
            sendErrorResponse(exchange, 405, "Method Not Allowed")
            return
        }

        val queryParams = parseQueryParams(exchange.requestURI)
        val token = queryParams["token"]
        if (isSyncAuthRequired() && !validateSyncToken(token)) {
            sendErrorResponse(exchange, 401, "Unauthorized: Invalid or expired pairing token")
            return
        }

        val activeDb = databaseSyncProvider?.getActiveDatabaseName() ?: "omnix.db"
        val sizeBytes = databaseSyncProvider?.getDatabaseSizeBytes(activeDb) ?: 0L
        val response =
            SyncInfoResponse(
                status = "READY",
                activeDatabase = activeDb,
                appVersion = AppInfo.APP_VERSION,
                databaseSizeBytes = sizeBytes,
                serverTime = java.time.Instant.now().toString(),
            )
        sendJsonResponse(exchange, 200, json.encodeToString(SyncInfoResponse.serializer(), response))
    }

    private fun clearSnapshotCache() {
        synchronized(snapshotCacheLock) {
            try {
                cachedSnapshotFile?.delete()
            } catch (e: Exception) {
                OmnixLogger.w("JvmEmbeddedApiServer", "Failed to delete cached snapshot: ${e.message}")
            }
            cachedSnapshotFile = null
            cachedSnapshotHash = null
            cachedSnapshotDbName = null
            cachedSnapshotTime = 0L
        }
    }

    private fun isSnapshotCacheValid(
        now: Long,
        dbName: String?,
    ): Boolean {
        val file = cachedSnapshotFile ?: return false
        if (cachedSnapshotHash == null) return false
        val isFresh = (now - cachedSnapshotTime) < 60_000L
        return file.exists() && cachedSnapshotDbName == dbName && isFresh
    }

    private fun getOrCreateCachedSnapshot(
        provider: DatabaseSyncProvider,
        dbName: String?,
    ): Pair<File, String>? {
        synchronized(snapshotCacheLock) {
            val now = System.currentTimeMillis()
            if (isSnapshotCacheValid(now, dbName)) {
                return Pair(cachedSnapshotFile!!, cachedSnapshotHash!!)
            }

            clearSnapshotCache()
            val file = provider.createSnapshot(dbName) ?: return null
            if (!file.exists()) return null
            val hash = computeFileSha256(file)
            cachedSnapshotFile = file
            cachedSnapshotHash = hash
            cachedSnapshotDbName = dbName
            cachedSnapshotTime = System.currentTimeMillis()
            return Pair(file, hash)
        }
    }

    private fun handleSyncDownload(exchange: HttpExchange) {
        if (!exchange.requestMethod.equals("GET", ignoreCase = true)) {
            sendErrorResponse(exchange, 405, "Method Not Allowed")
            return
        }

        val queryParams = parseQueryParams(exchange.requestURI)
        val token = queryParams["token"]
        if (isSyncAuthRequired() && !validateSyncToken(token)) {
            sendErrorResponse(exchange, 401, "Unauthorized: Invalid or expired pairing token")
            return
        }

        val provider = databaseSyncProvider
        if (provider == null) {
            sendErrorResponse(exchange, 503, "Database sync provider not configured on server")
            return
        }

        val dbName = queryParams["db"]?.takeIf { it.isNotBlank() }
        val snapshotPair = getOrCreateCachedSnapshot(provider, dbName)
        if (snapshotPair == null) {
            sendErrorResponse(exchange, 500, "Failed to create database snapshot")
            return
        }

        val (snapshotFile, hashHex) = snapshotPair
        val rangeHeader = exchange.requestHeaders.getFirst("Range")
        val chunkIndex = queryParams["chunkIndex"]?.toIntOrNull()
        val chunkSize = queryParams["chunkSize"]?.toLongOrNull()

        if (rangeHeader != null || (chunkIndex != null && chunkSize != null)) {
            servePartialContent(exchange, snapshotFile, hashHex, rangeHeader, chunkIndex, chunkSize)
        } else {
            serveFullContent(exchange, snapshotFile, hashHex)
        }
    }

    private fun handleSyncMergeDeltas(exchange: HttpExchange) {
        if (!exchange.requestMethod.equals("POST", ignoreCase = true)) {
            sendErrorResponse(exchange, 405, "Method Not Allowed")
            return
        }

        val bodyText = exchange.requestBody.bufferedReader(Charsets.UTF_8).use { it.readText() }
        val payload =
            try {
                json.decodeFromString(org.edranor.omnix.feature.sync.domain.SyncDeltaPayload.serializer(), bodyText)
            } catch (e: Exception) {
                OmnixLogger.w("JvmEmbeddedApiServer", "Invalid sync delta JSON payload: ${e.message}")
                val resp =
                    org.edranor.omnix.feature.sync.domain.SyncDeltaResponse(
                        success = false,
                        mergedRecords = 0,
                        message = "Invalid JSON: ${e.message}",
                        errors = listOf(e.message ?: "Invalid JSON"),
                    )
                sendJsonResponse(
                    exchange,
                    400,
                    json.encodeToString(org.edranor.omnix.feature.sync.domain.SyncDeltaResponse.serializer(), resp),
                )
                return
            }

        val token = payload.token ?: parseQueryParams(exchange.requestURI)["token"]
        if (isSyncAuthRequired() && !validateSyncToken(token)) {
            val resp =
                org.edranor.omnix.feature.sync.domain.SyncDeltaResponse(
                    success = false,
                    mergedRecords = 0,
                    message = "Unauthorized: Invalid or expired pairing token",
                    errors = listOf("Unauthorized"),
                )
            sendJsonResponse(
                exchange,
                401,
                json.encodeToString(org.edranor.omnix.feature.sync.domain.SyncDeltaResponse.serializer(), resp),
            )
            return
        }

        val provider = databaseSyncProvider
        if (provider == null) {
            val resp =
                org.edranor.omnix.feature.sync.domain.SyncDeltaResponse(
                    success = false,
                    mergedRecords = 0,
                    message = "Database sync provider not configured on server",
                    errors = listOf("503 Service Unavailable"),
                )
            sendJsonResponse(
                exchange,
                503,
                json.encodeToString(org.edranor.omnix.feature.sync.domain.SyncDeltaResponse.serializer(), resp),
            )
            return
        }

        val response = provider.mergeDeltas(payload)
        clearSnapshotCache()
        val statusCode = if (response.success) 200 else 500
        sendJsonResponse(
            exchange,
            statusCode,
            json.encodeToString(org.edranor.omnix.feature.sync.domain.SyncDeltaResponse.serializer(), response),
        )
    }

    private fun servePartialContent(
        exchange: HttpExchange,
        snapshotFile: File,
        hashHex: String,
        rangeHeader: String?,
        chunkIndex: Int?,
        chunkSize: Long?,
    ) {
        val totalLength = snapshotFile.length()
        val (start, end) = parseContentRange(rangeHeader, chunkIndex, chunkSize, totalLength)

        if (start > end || start >= totalLength) {
            val headers = exchange.responseHeaders
            headers.set("Content-Range", "bytes */$totalLength")
            exchange.sendResponseHeaders(416, -1)
            exchange.close()
            return
        }

        val contentLength = end - start + 1
        val headers = exchange.responseHeaders
        headers.set("Content-Type", "application/x-sqlite3")
        headers.set("Content-Disposition", "attachment; filename=\"${snapshotFile.name}\"")
        headers.set("Content-Range", "bytes $start-$end/$totalLength")
        headers.set("Accept-Ranges", "bytes")
        headers.set("X-Omnix-Database-Hash", hashHex)
        headers.set("X-Omnix-App-Version", AppInfo.APP_VERSION)
        exchange.sendResponseHeaders(206, contentLength)

        streamFileRangeToResponse(snapshotFile, exchange, start, contentLength)
    }

    private fun parseContentRange(
        rangeHeader: String?,
        chunkIndex: Int?,
        chunkSize: Long?,
        totalLength: Long,
    ): Pair<Long, Long> {
        return if (rangeHeader != null && rangeHeader.startsWith("bytes=")) {
            val rangeStr = rangeHeader.removePrefix("bytes=").trim()
            val parts = rangeStr.split("-")
            val s = parts[0].toLongOrNull() ?: 0L
            val e = parts.getOrNull(1)?.takeIf { it.isNotBlank() }?.toLongOrNull() ?: (totalLength - 1)
            s to minOf(e, totalLength - 1)
        } else if (chunkIndex != null && chunkSize != null) {
            val s = chunkIndex * chunkSize
            val e = minOf(s + chunkSize - 1, totalLength - 1)
            s to e
        } else {
            0L to (totalLength - 1)
        }
    }

    private fun serveFullContent(
        exchange: HttpExchange,
        snapshotFile: File,
        hashHex: String,
    ) {
        val headers = exchange.responseHeaders
        headers.set("Content-Type", "application/x-sqlite3")
        headers.set("Content-Disposition", "attachment; filename=\"${snapshotFile.name}\"")
        headers.set("Accept-Ranges", "bytes")
        headers.set("X-Omnix-Database-Hash", hashHex)
        headers.set("X-Omnix-App-Version", AppInfo.APP_VERSION)
        exchange.sendResponseHeaders(200, snapshotFile.length())

        streamFileToResponse(snapshotFile, exchange)
        OmnixLogger.i(
            "JvmEmbeddedApiServer",
            "Database snapshot (${snapshotFile.length()} bytes) streamed successfully to ${exchange.remoteAddress}",
        )
    }

    private fun streamFileRangeToResponse(
        file: File,
        exchange: HttpExchange,
        start: Long,
        length: Long,
    ) {
        try {
            java.io.RandomAccessFile(file, "r").use { raf ->
                raf.seek(start)
                java.io.BufferedOutputStream(exchange.responseBody, 262144).use { os ->
                    copyRange(raf, os, length)
                }
            }
        } finally {
            closeExchangeQuietly(exchange)
        }
    }

    private fun copyRange(
        raf: java.io.RandomAccessFile,
        os: java.io.BufferedOutputStream,
        length: Long,
    ) {
        val buf = ByteArray(262144)
        var remaining = length
        while (remaining > 0) {
            val toRead = minOf(buf.size.toLong(), remaining).toInt()
            val read = raf.read(buf, 0, toRead)
            if (read <= 0) break
            os.write(buf, 0, read)
            remaining -= read
        }
        os.flush()
    }

    private fun computeFileSha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        java.io.BufferedInputStream(file.inputStream(), 262144).use { input ->
            val buf = ByteArray(262144)
            var len: Int
            while (input.read(buf).also { len = it } != -1) {
                digest.update(buf, 0, len)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    private fun streamFileToResponse(
        file: File,
        exchange: HttpExchange,
    ) {
        try {
            java.io.BufferedInputStream(file.inputStream(), 262144).use { input ->
                java.io.BufferedOutputStream(exchange.responseBody, 262144).use { output ->
                    input.copyTo(output, 262144)
                    output.flush()
                }
            }
        } finally {
            closeExchangeQuietly(exchange)
        }
    }

    private fun closeExchangeQuietly(exchange: HttpExchange) {
        try {
            exchange.close()
        } catch (_: Exception) {
        }
    }

    private fun sendErrorResponse(
        exchange: HttpExchange,
        statusCode: Int,
        errorMessage: String,
    ) {
        val payload = json.encodeToString(ErrorResponse.serializer(), ErrorResponse(success = false, error = errorMessage))
        sendJsonResponse(exchange, statusCode, payload)
    }

    private fun sendJsonResponse(
        exchange: HttpExchange,
        statusCode: Int,
        jsonBody: String,
    ) {
        try {
            val bytes = jsonBody.toByteArray(Charsets.UTF_8)
            exchange.responseHeaders.set("Content-Type", "application/json; charset=utf-8")
            exchange.sendResponseHeaders(statusCode, bytes.size.toLong())
            val os: OutputStream = exchange.responseBody
            os.write(bytes)
            os.flush()
            os.close()
        } finally {
            closeExchangeQuietly(exchange)
        }
    }

    companion object {
        private const val EZENTRY_SPECIMEN_TARGET_ID = "__ezentry__"
        private const val CATALOG_PAGE_TARGET_ID = "__catalog_page__"
        private val VIRTUAL_IFACE_PREFIXES =
            listOf("docker", "br-", "veth", "tailscale", "virbr", "vmnet", "vboxnet", "tun", "tap")

        /**
         * Discovers the primary local network IPv4 address for Wi-Fi mobile bridge pairing.
         * Filters out loopback, virtual, docker, bridge, and tailscale interfaces.
         */
        fun resolveLanIpAddress(): String? = resolveAllLanIpAddresses().firstOrNull()

        /**
         * Discovers all non-loopback local IPv4 addresses sorted by LAN pairing likelihood
         * (`192.168.*`, then `10.*`, then other private subnets).
         */
        fun resolveAllLanIpAddresses(): List<String> {
            return try {
                val interfaces = NetworkInterface.getNetworkInterfaces() ?: return emptyList()
                val candidates = mutableListOf<String>()
                for (iface in interfaces) {
                    if (isVirtualOrInactive(iface)) continue
                    collectSiteLocalIpv4(iface, candidates)
                }
                candidates
                    .distinct()
                    .sortedWith(
                        compareBy<String>(
                            {
                                when {
                                    it.startsWith("192.168.") -> 0
                                    it.startsWith("10.") -> 1
                                    else -> 2
                                }
                            },
                            { it },
                        ),
                    )
            } catch (_: Exception) {
                emptyList()
            }
        }

        private fun isVirtualOrInactive(iface: NetworkInterface): Boolean {
            if (iface.isLoopback || !iface.isUp || iface.isVirtual) return true
            val name = iface.name.lowercase()
            return VIRTUAL_IFACE_PREFIXES.any { prefix -> name.startsWith(prefix) }
        }

        private fun collectSiteLocalIpv4(
            iface: NetworkInterface,
            out: MutableList<String>,
        ) {
            for (addr in iface.inetAddresses) {
                if (addr is Inet4Address && !addr.isLoopbackAddress && addr.isSiteLocalAddress) {
                    out.add(addr.hostAddress)
                }
            }
        }
    }
}

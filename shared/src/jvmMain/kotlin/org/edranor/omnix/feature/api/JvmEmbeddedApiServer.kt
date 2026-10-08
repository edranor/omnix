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
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.edranor.omnix.core.AppInfo
import org.edranor.omnix.core.eventbus.AppEventBus
import org.edranor.omnix.core.logging.OmnixLogger
import org.edranor.omnix.domain.repository.SettingsRepository
import org.edranor.omnix.feature.ai.domain.GeminiAiService
import org.edranor.omnix.feature.catalog.domain.repository.ImageRepository
import java.io.OutputStream
import java.net.Inet4Address
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.URI
import java.util.Base64
import java.util.concurrent.Executors

@Serializable
internal data class StatusResponse(
    val status: String,
    val version: String = AppInfo.APP_VERSION,
    val lanIp: String? = null,
    val port: Int? = null,
    val activeItem: ActiveItemInfo? = null,
)

@Serializable
internal data class ClipImageRequest(
    val imageUrl: String? = null,
    val imageBase64: String? = null,
    val filename: String? = null,
    val caption: String? = null,
    val targetItemId: String? = null,
)

@Serializable
internal data class ClipImageResponse(
    val success: Boolean,
    val itemId: String? = null,
    val itemTitle: String? = null,
    val imageId: String? = null,
    val message: String? = null,
    val error: String? = null,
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
 */
class JvmEmbeddedApiServer(
    private val activeItemTracker: ActiveItemTracker,
    private val imageRepository: ImageRepository,
    private val onImageClipped: ((itemId: String) -> Unit)? = null,
    private val geminiAiService: GeminiAiService? = null,
    private val settingsRepository: SettingsRepository? = null,
    private val appEventBus: AppEventBus? = null,
    private val visualSearchUseCase: org.edranor.omnix.feature.catalog.domain.usecase.NativeVisualSearchUseCase? = null,
) : ApiServer {
    private val json =
        Json {
            ignoreUnknownKeys = true
            prettyPrint = false
            encodeDefaults = true
            explicitNulls = true
        }

    private val _status = MutableStateFlow(ApiServerStatus.STOPPED)
    override val status: StateFlow<ApiServerStatus> = _status.asStateFlow()

    private val _boundPort = MutableStateFlow(8765)
    override val boundPort: StateFlow<Int> = _boundPort.asStateFlow()

    private val _lastError = MutableStateFlow<String?>(null)
    override val lastError: StateFlow<String?> = _lastError.asStateFlow()

    override val localIpAddress: String?
        get() = resolveLanIpAddress()

    private var server: HttpServer? = null
    private val lock = Any()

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
        headers.set("Access-Control-Allow-Headers", "Content-Type, Authorization")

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

        val active = activeItemTracker.activeItem.value
        val response =
            StatusResponse(
                status = "ok",
                version = AppInfo.APP_VERSION,
                lanIp = localIpAddress,
                port = _boundPort.value,
                activeItem = active,
            )
        sendJsonResponse(exchange, 200, json.encodeToString(StatusResponse.serializer(), response))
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

        val apiKey =
            passedApiKey?.trim()?.takeIf { it.isNotEmpty() }
                ?: queryApiKey
                ?: settingsRepository?.getSetting("gemini_api_key")?.trim()

        if (apiKey.isNullOrEmpty()) {
            val resp =
                IdentifyStampResponse(
                    success = false,
                    error = "Google Gemini API key is missing. Please configure it in Omnix Settings -> APIs.",
                )
            sendJsonResponse(exchange, 400, json.encodeToString(IdentifyStampResponse.serializer(), resp))
            return
        }

        val service = geminiAiService
        if (service == null) {
            val resp = IdentifyStampResponse(success = false, error = "Gemini AI service is not initialized.")
            sendJsonResponse(exchange, 503, json.encodeToString(IdentifyStampResponse.serializer(), resp))
            return
        }

        val result =
            kotlinx.coroutines.runBlocking {
                service.identifyStamp(imageBytes, apiKey)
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

        val targetItemId =
            request.targetItemId?.trim()?.takeIf { it.isNotEmpty() }
                ?: activeItemTracker.activeItem.value?.id

        if (targetItemId == null) {
            val resp =
                ClipImageResponse(
                    success = false,
                    error = "No item is currently active in Omnix and no targetItemId was provided",
                )
            sendJsonResponse(exchange, 400, json.encodeToString(ClipImageResponse.serializer(), resp))
            return
        }

        val imageBytes =
            try {
                resolveImageBytes(request)
            } catch (e: Exception) {
                val resp = ClipImageResponse(success = false, error = "Failed to obtain image: ${e.message}")
                sendJsonResponse(exchange, 400, json.encodeToString(ClipImageResponse.serializer(), resp))
                return
            }

        if (imageBytes == null || imageBytes.isEmpty()) {
            val resp = ClipImageResponse(success = false, error = "No image data or URL provided")
            sendJsonResponse(exchange, 400, json.encodeToString(ClipImageResponse.serializer(), resp))
            return
        }

        // Determine filename and primary status
        val existingImages = imageRepository.getImagesListForReferenceItem(targetItemId)
        val isPrimary = existingImages.isEmpty()
        val originalFilename = request.filename?.trim()?.takeIf { it.isNotEmpty() } ?: "clipped-image.jpg"
        val caption = request.caption?.trim()?.takeIf { it.isNotEmpty() }

        val imageId =
            imageRepository.insertImage(
                itemId = targetItemId,
                imageData = imageBytes,
                originalFilename = originalFilename,
                caption = caption,
                isPrimary = isPrimary,
            )

        onImageClipped?.invoke(targetItemId)

        val activeTitle = activeItemTracker.activeItem.value?.takeIf { it.id == targetItemId }?.title

        val response =
            ClipImageResponse(
                success = true,
                itemId = targetItemId,
                itemTitle = activeTitle,
                imageId = imageId,
                message = "Image attached successfully",
            )
        sendJsonResponse(exchange, 200, json.encodeToString(ClipImageResponse.serializer(), response))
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
        val bytes = jsonBody.toByteArray(Charsets.UTF_8)
        exchange.responseHeaders.set("Content-Type", "application/json; charset=utf-8")
        exchange.sendResponseHeaders(statusCode, bytes.size.toLong())
        val os: OutputStream = exchange.responseBody
        os.write(bytes)
        os.close()
    }

    companion object {
        /**
         * Discovers the primary local network IPv4 address for Wi-Fi mobile bridge pairing.
         * Filters out loopback, virtual, docker, bridge, and tailscale interfaces.
         */
        fun resolveLanIpAddress(): String? {
            return try {
                val interfaces = NetworkInterface.getNetworkInterfaces() ?: return null
                val validIpv4s = mutableListOf<Inet4Address>()
                for (iface in interfaces) {
                    if (iface.isLoopback || !iface.isUp || iface.isVirtual) continue
                    val name = iface.name.lowercase()
                    if (name.startsWith("docker") || name.startsWith("br-") ||
                        name.startsWith("veth") || name.startsWith("tailscale")
                    ) {
                        continue
                    }
                    for (addr in iface.inetAddresses) {
                        if (addr is Inet4Address && !addr.isLoopbackAddress && addr.isSiteLocalAddress) {
                            validIpv4s.add(addr)
                        }
                    }
                }
                validIpv4s.firstOrNull { it.hostAddress.startsWith("192.168.") }?.hostAddress
                    ?: validIpv4s.firstOrNull { it.hostAddress.startsWith("10.") }?.hostAddress
                    ?: validIpv4s.firstOrNull()?.hostAddress
            } catch (_: Exception) {
                null
            }
        }
    }
}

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

package org.edranor.omnix.feature.storefront.data

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import org.edranor.omnix.core.logging.OmnixLogger
import org.edranor.omnix.feature.storefront.domain.BatchListingRequest
import org.edranor.omnix.feature.storefront.domain.BatchListingResponse
import org.edranor.omnix.feature.storefront.domain.HealthResponse
import org.edranor.omnix.feature.storefront.domain.ImagesCheckRequest
import org.edranor.omnix.feature.storefront.domain.ImagesCheckResponse
import org.edranor.omnix.feature.storefront.domain.ListingPayload
import org.edranor.omnix.feature.storefront.domain.ListingResponse
import org.edranor.omnix.feature.storefront.domain.StoreCapabilities
import org.edranor.omnix.feature.storefront.domain.StorefrontConfigPayload
import org.edranor.omnix.feature.storefront.domain.SyncAckRequest
import org.edranor.omnix.feature.storefront.domain.SyncUpdatesResponse

class StorefrontApiClient(
    private val client: HttpClient =
        HttpClient {
            install(HttpTimeout) {
                requestTimeoutMillis = 60_000L
                connectTimeoutMillis = 15_000L
                socketTimeoutMillis = 60_000L
            }
        },
) {
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun getHealth(
        baseUrl: String,
        token: String,
    ): Result<HealthResponse> {
        return try {
            val url = "${normalizeBaseUrl(baseUrl)}/api/v1/health"
            val response: HttpResponse =
                client.get(url) {
                    header(HttpHeaders.Authorization, "Bearer $token")
                }
            if (response.status == HttpStatusCode.OK) {
                val bodyText: String = response.body()
                Result.success(json.decodeFromString(HealthResponse.serializer(), bodyText))
            } else {
                Result.failure(IllegalStateException("Server returned HTTP ${response.status.value}: ${response.status.description}"))
            }
        } catch (e: Exception) {
            OmnixLogger.e("StorefrontApiClient", "Health check failed: ${e.message}", e)
            Result.failure(e)
        }
    }

    suspend fun getCapabilities(
        baseUrl: String,
        token: String,
    ): Result<List<StoreCapabilities>> {
        return try {
            val url = "${normalizeBaseUrl(baseUrl)}/api/v1/adapters/capabilities"
            val response: HttpResponse =
                client.get(url) {
                    header(HttpHeaders.Authorization, "Bearer $token")
                }
            if (response.status == HttpStatusCode.OK) {
                val bodyText: String = response.body()
                val list = json.decodeFromString(ListSerializer(StoreCapabilities.serializer()), bodyText)
                Result.success(list)
            } else {
                Result.failure(
                    IllegalStateException("Failed to get capabilities. HTTP ${response.status.value}: ${response.status.description}"),
                )
            }
        } catch (e: Exception) {
            OmnixLogger.e("StorefrontApiClient", "Get capabilities failed: ${e.message}", e)
            Result.failure(e)
        }
    }

    suspend fun checkImages(
        baseUrl: String,
        token: String,
        hashes: List<String>,
    ): Result<List<String>> {
        if (hashes.isEmpty()) return Result.success(emptyList())
        return try {
            val url = "${normalizeBaseUrl(baseUrl)}/api/v1/images/check"
            val reqPayload = json.encodeToString(ImagesCheckRequest.serializer(), ImagesCheckRequest(hashes))
            val response: HttpResponse =
                client.post(url) {
                    header(HttpHeaders.Authorization, "Bearer $token")
                    contentType(ContentType.Application.Json)
                    setBody(reqPayload)
                }
            if (response.status == HttpStatusCode.OK) {
                val bodyText: String = response.body()
                val resp = json.decodeFromString(ImagesCheckResponse.serializer(), bodyText)
                Result.success(resp.missing)
            } else {
                Result.failure(IllegalStateException("Check images failed with HTTP ${response.status.value}"))
            }
        } catch (e: Exception) {
            OmnixLogger.e("StorefrontApiClient", "Check images failed: ${e.message}", e)
            Result.failure(e)
        }
    }

    suspend fun uploadImage(
        baseUrl: String,
        token: String,
        hash: String,
        bytes: ByteArray,
        mimeType: String,
    ): Result<Unit> {
        return try {
            val url = "${normalizeBaseUrl(baseUrl)}/api/v1/images"
            val response: HttpResponse =
                client.post(url) {
                    header(HttpHeaders.Authorization, "Bearer $token")
                    header("X-Image-Hash", hash)
                    contentType(
                        try {
                            ContentType.parse(mimeType)
                        } catch (_: Exception) {
                            ContentType.Application.OctetStream
                        },
                    )
                    setBody(bytes)
                }
            if (response.status == HttpStatusCode.OK || response.status == HttpStatusCode.Created) {
                Result.success(Unit)
            } else {
                Result.failure(IllegalStateException("Upload image failed with HTTP ${response.status.value}"))
            }
        } catch (e: Exception) {
            OmnixLogger.e("StorefrontApiClient", "Upload image failed: ${e.message}", e)
            Result.failure(e)
        }
    }

    suspend fun getStorefrontConfig(
        baseUrl: String,
        token: String,
    ): Result<StorefrontConfigPayload> {
        return try {
            val url = "${normalizeBaseUrl(baseUrl)}/api/v1/storefront"
            val response: HttpResponse =
                client.get(url) {
                    header(HttpHeaders.Authorization, "Bearer $token")
                }
            if (response.status == HttpStatusCode.OK) {
                val bodyText: String = response.body()
                Result.success(json.decodeFromString(StorefrontConfigPayload.serializer(), bodyText))
            } else {
                Result.failure(IllegalStateException("Get storefront config failed with HTTP ${response.status.value}"))
            }
        } catch (e: Exception) {
            OmnixLogger.e("StorefrontApiClient", "Get storefront config failed: ${e.message}", e)
            Result.failure(e)
        }
    }

    suspend fun updateStorefrontConfig(
        baseUrl: String,
        token: String,
        config: StorefrontConfigPayload,
    ): Result<Unit> {
        return try {
            val url = "${normalizeBaseUrl(baseUrl)}/api/v1/storefront"
            val bodyPayload = json.encodeToString(StorefrontConfigPayload.serializer(), config)
            val response: HttpResponse =
                client.put(url) {
                    header(HttpHeaders.Authorization, "Bearer $token")
                    contentType(ContentType.Application.Json)
                    setBody(bodyPayload)
                }
            if (response.status == HttpStatusCode.OK || response.status == HttpStatusCode.NoContent) {
                Result.success(Unit)
            } else {
                Result.failure(IllegalStateException("Update storefront config failed with HTTP ${response.status.value}"))
            }
        } catch (e: Exception) {
            OmnixLogger.e("StorefrontApiClient", "Update storefront config failed: ${e.message}", e)
            Result.failure(e)
        }
    }

    /**
     * Publishes a listing using a 3-tier cascade: primary URL -> alternate queue URL -> local outbox.
     *
     * @param baseUrl Primary BackOffice URL.
     * @param token API Bearer token.
     * @param payload Listing information payload.
     * @param alternateUrl Optional alternate holding queue URL.
     * @return Result containing [ListingResponse].
     */
    suspend fun publishListing(
        baseUrl: String,
        token: String,
        payload: ListingPayload,
        alternateUrl: String? = null,
    ): Result<ListingResponse> {
        var lastError: Throwable? = null

        // Tier 1: Try Primary BackOffice URL
        if (baseUrl.isNotBlank()) {
            val primaryRes = executePublish(baseUrl, token, payload, isQueue = false)
            if (primaryRes.isSuccess) {
                return primaryRes
            }
            lastError = primaryRes.exceptionOrNull()
            OmnixLogger.w(
                "StorefrontApiClient",
                "Primary BackOffice publish failed ($baseUrl): ${lastError?.message}. Trying fallback...",
            )
        }

        // Tier 2: Try Alternate Website Queue URL (?mode=queue)
        val cleanAlt = alternateUrl?.trim()?.removeSuffix("/")
        if (!cleanAlt.isNullOrBlank()) {
            val altRes = executePublish(cleanAlt, token, payload, isQueue = true)
            if (altRes.isSuccess) {
                return altRes
            }
            lastError = altRes.exceptionOrNull()
            OmnixLogger.w(
                "StorefrontApiClient",
                "Alternate queue publish failed ($cleanAlt): ${lastError?.message}. Falling back...",
            )
        }

        // If both primary and alternate endpoints are unreachable, the publish operation has failed
        val itemLabel = formatPayloadItemLabel(payload)
        val errorMsg =
            lastError?.message
                ?: "Storefront service is unreachable. Unable to publish listing for $itemLabel."
        OmnixLogger.e("StorefrontApiClient", errorMsg)
        return Result.failure(IllegalStateException(errorMsg, lastError))
    }

    private suspend fun executePublish(
        urlBase: String,
        token: String,
        payload: ListingPayload,
        isQueue: Boolean,
    ): Result<ListingResponse> {
        return try {
            val endpoint =
                if (isQueue) {
                    "${normalizeBaseUrl(urlBase)}/api/v1/listings?mode=queue"
                } else {
                    "${normalizeBaseUrl(urlBase)}/api/v1/listings"
                }
            val bodyPayload = json.encodeToString(ListingPayload.serializer(), payload)
            val response: HttpResponse =
                client.post(endpoint) {
                    if (token.isNotBlank()) {
                        header(HttpHeaders.Authorization, "Bearer $token")
                    }
                    contentType(ContentType.Application.Json)
                    setBody(bodyPayload)
                }
            if (response.status == HttpStatusCode.OK ||
                response.status == HttpStatusCode.Created ||
                response.status == HttpStatusCode.Accepted
            ) {
                val bodyText: String = response.body()
                Result.success(json.decodeFromString(ListingResponse.serializer(), bodyText))
            } else {
                Result.failure(
                    IllegalStateException("Publish listing failed with HTTP ${response.status.value}: ${response.body<String>()}"),
                )
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun publishListingsBatch(
        baseUrl: String,
        token: String,
        payloads: List<ListingPayload>,
    ): Result<BatchListingResponse> {
        if (payloads.isEmpty()) {
            return Result.success(BatchListingResponse(total = 0, successful = 0, failed = 0))
        }
        return try {
            val url = "${normalizeBaseUrl(baseUrl)}/api/v1/listings/batch"
            val req = BatchListingRequest(listings = payloads)
            val bodyPayload = json.encodeToString(BatchListingRequest.serializer(), req)
            val response: HttpResponse =
                client.post(url) {
                    header(HttpHeaders.Authorization, "Bearer $token")
                    contentType(ContentType.Application.Json)
                    setBody(bodyPayload)
                }
            if (response.status == HttpStatusCode.OK || response.status == HttpStatusCode.Created) {
                val bodyText: String = response.body()
                Result.success(json.decodeFromString(BatchListingResponse.serializer(), bodyText))
            } else {
                Result.failure(IllegalStateException("Batch publish failed with HTTP ${response.status.value}: ${response.body<String>()}"))
            }
        } catch (e: Exception) {
            OmnixLogger.e("StorefrontApiClient", "Batch publish failed: ${e.message}", e)
            Result.failure(e)
        }
    }

    suspend fun updateListing(
        baseUrl: String,
        token: String,
        remoteId: String,
        payload: ListingPayload,
    ): Result<ListingResponse> {
        return try {
            val url = "${normalizeBaseUrl(baseUrl)}/api/v1/listings/$remoteId"
            val bodyPayload = json.encodeToString(ListingPayload.serializer(), payload)
            val response: HttpResponse =
                client.put(url) {
                    header(HttpHeaders.Authorization, "Bearer $token")
                    contentType(ContentType.Application.Json)
                    setBody(bodyPayload)
                }
            if (response.status == HttpStatusCode.OK) {
                val bodyText: String = response.body()
                Result.success(json.decodeFromString(ListingResponse.serializer(), bodyText))
            } else {
                Result.failure(
                    IllegalStateException("Update listing failed with HTTP ${response.status.value}: ${response.body<String>()}"),
                )
            }
        } catch (e: Exception) {
            OmnixLogger.e("StorefrontApiClient", "Update listing failed: ${e.message}", e)
            Result.failure(e)
        }
    }

    suspend fun getListings(
        baseUrl: String,
        token: String,
        status: String? = null,
    ): Result<List<org.edranor.omnix.feature.storefront.domain.StorefrontRemoteListing>> {
        return try {
            val url = "${normalizeBaseUrl(baseUrl)}/api/v1/listings"
            val response: HttpResponse =
                client.get(url) {
                    header(HttpHeaders.Authorization, "Bearer $token")
                    if (!status.isNullOrBlank()) {
                        parameter("status", status)
                    }
                }
            if (response.status == HttpStatusCode.OK) {
                val bodyText: String = response.body()
                val resp =
                    json.decodeFromString(
                        org.edranor.omnix.feature.storefront.domain.StorefrontRemoteListingsResponse.serializer(),
                        bodyText,
                    )
                Result.success(resp.listings)
            } else {
                Result.failure(
                    IllegalStateException("Fetch listings failed with HTTP ${response.status.value}: ${response.body<String>()}"),
                )
            }
        } catch (e: Exception) {
            OmnixLogger.e("StorefrontApiClient", "Fetch listings failed: ${e.message}", e)
            Result.failure(e)
        }
    }

    suspend fun endListing(
        baseUrl: String,
        token: String,
        remoteId: String,
        purge: Boolean = false,
    ): Result<Unit> {
        return try {
            val url = "${normalizeBaseUrl(baseUrl)}/api/v1/listings/$remoteId"
            val response: HttpResponse =
                client.delete(url) {
                    header(HttpHeaders.Authorization, "Bearer $token")
                    if (purge) {
                        parameter("purge", "true")
                    }
                }
            if (response.status == HttpStatusCode.OK || response.status == HttpStatusCode.NoContent) {
                Result.success(Unit)
            } else {
                Result.failure(IllegalStateException("End listing failed with HTTP ${response.status.value}"))
            }
        } catch (e: Exception) {
            OmnixLogger.e("StorefrontApiClient", "End listing failed: ${e.message}", e)
            Result.failure(e)
        }
    }

    suspend fun pullUpdates(
        baseUrl: String,
        token: String,
        sinceCursor: String?,
    ): Result<SyncUpdatesResponse> {
        return try {
            val url = "${normalizeBaseUrl(baseUrl)}/api/v1/sync/updates"
            val response: HttpResponse =
                client.get(url) {
                    header(HttpHeaders.Authorization, "Bearer $token")
                    if (!sinceCursor.isNullOrBlank()) {
                        parameter("since", sinceCursor)
                    }
                }
            if (response.status == HttpStatusCode.OK) {
                val bodyText: String = response.body()
                Result.success(json.decodeFromString(SyncUpdatesResponse.serializer(), bodyText))
            } else {
                Result.failure(IllegalStateException("Pull updates failed with HTTP ${response.status.value}"))
            }
        } catch (e: Exception) {
            OmnixLogger.e("StorefrontApiClient", "Pull updates failed: ${e.message}", e)
            Result.failure(e)
        }
    }

    suspend fun ackUpdates(
        baseUrl: String,
        token: String,
        cursor: String,
    ): Result<Unit> {
        return try {
            val url = "${normalizeBaseUrl(baseUrl)}/api/v1/sync/ack"
            val reqPayload = json.encodeToString(SyncAckRequest.serializer(), SyncAckRequest(cursor))
            val response: HttpResponse =
                client.post(url) {
                    header(HttpHeaders.Authorization, "Bearer $token")
                    contentType(ContentType.Application.Json)
                    setBody(reqPayload)
                }
            if (response.status == HttpStatusCode.OK || response.status == HttpStatusCode.NoContent) {
                Result.success(Unit)
            } else {
                Result.failure(IllegalStateException("Ack updates failed with HTTP ${response.status.value}"))
            }
        } catch (e: Exception) {
            OmnixLogger.e("StorefrontApiClient", "Ack updates failed: ${e.message}", e)
            Result.failure(e)
        }
    }

    /**
     * Sends a request to the local BackOffice daemon to open/focus its application window.
     *
     * @param baseUrl Base URL of the local BackOffice daemon.
     * @param token Optional API Bearer token.
     * @return Result indicating success or failure.
     */
    suspend fun showBackofficeWindow(
        baseUrl: String,
        token: String = "",
    ): Result<Unit> {
        return try {
            val url = "${normalizeBaseUrl(baseUrl)}/api/v1/local/show-window"
            val response: HttpResponse =
                client.post(url) {
                    if (token.isNotBlank()) {
                        header(HttpHeaders.Authorization, "Bearer $token")
                    }
                }
            if (response.status == HttpStatusCode.OK ||
                response.status == HttpStatusCode.Accepted ||
                response.status == HttpStatusCode.NoContent
            ) {
                Result.success(Unit)
            } else {
                Result.failure(IllegalStateException("Failed to open BackOffice window with HTTP ${response.status.value}"))
            }
        } catch (e: Exception) {
            OmnixLogger.e("StorefrontApiClient", "showBackofficeWindow failed: ${e.message}", e)
            Result.failure(e)
        }
    }

    private fun normalizeBaseUrl(url: String): String {
        return url.trim().removeSuffix("/")
    }

    private fun formatPayloadItemLabel(payload: ListingPayload): String {
        val title = payload.item.title.takeIf { it.isNotBlank() }
        val sku = payload.sku?.takeIf { it.isNotBlank() } ?: payload.item.sku?.takeIf { it.isNotBlank() }
        return when {
            title != null && sku != null -> "$title ($sku)"
            title != null -> title
            sku != null -> sku
            else -> "selected specimen"
        }
    }
}

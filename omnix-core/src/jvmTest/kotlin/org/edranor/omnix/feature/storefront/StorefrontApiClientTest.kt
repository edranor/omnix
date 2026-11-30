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

package org.edranor.omnix.feature.storefront

import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.test.runTest
import org.edranor.omnix.feature.storefront.data.StorefrontApiClient
import org.edranor.omnix.feature.storefront.domain.ListingItemDetails
import org.edranor.omnix.feature.storefront.domain.ListingPayload
import org.edranor.omnix.feature.storefront.domain.ListingPricing
import org.junit.After
import org.junit.Before
import org.junit.Test
import java.net.InetSocketAddress
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class StorefrontApiClientTest {
    private lateinit var server: HttpServer
    private var port: Int = 0
    private lateinit var client: StorefrontApiClient
    private val token = "omnix_sk_test_token"

    @Before
    fun setup() {
        server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        port = server.address.port

        server.createContext("/api/v1/health") { exchange ->
            val auth = exchange.requestHeaders.getFirst("Authorization")
            if (auth == "Bearer $token") {
                val resp = """{"status":"ok","version":"1.0.0"}"""
                exchange.responseHeaders.add("Content-Type", "application/json")
                exchange.sendResponseHeaders(200, resp.toByteArray().size.toLong())
                exchange.responseBody.write(resp.toByteArray())
            } else {
                exchange.sendResponseHeaders(401, -1)
            }
            exchange.close()
        }

        server.createContext("/api/v1/adapters/capabilities") { exchange ->
            val resp =
                """
                [
                  {
                    "adapterId": "ebay",
                    "displayName": "eBay UK",
                    "isConfigured": true,
                    "listingFormats": ["FIXED_PRICE", "BEST_OFFER"],
                    "imagePolicy": {
                      "maxPhotos": 24,
                      "maxFileSizeBytes": 10485760,
                      "allowedMimeTypes": ["image/jpeg", "image/png"]
                    },
                    "descriptionFormat": "PLAIN_TEXT",
                    "supportedCurrencies": ["GBP", "USD"],
                    "features": ["AUTO_DELIST_ON_SOLD", "OFFERS_ENABLED"]
                  }
                ]
                """.trimIndent()
            exchange.responseHeaders.add("Content-Type", "application/json")
            exchange.sendResponseHeaders(200, resp.toByteArray().size.toLong())
            exchange.responseBody.write(resp.toByteArray())
            exchange.close()
        }

        server.createContext("/api/v1/images/check") { exchange ->
            val resp = """{"missing":["missing_hash_456"]}"""
            exchange.responseHeaders.add("Content-Type", "application/json")
            exchange.sendResponseHeaders(200, resp.toByteArray().size.toLong())
            exchange.responseBody.write(resp.toByteArray())
            exchange.close()
        }

        server.createContext("/api/v1/images") { exchange ->
            exchange.sendResponseHeaders(201, -1)
            exchange.close()
        }

        server.createContext("/api/v1/storefront") { exchange ->
            if (exchange.requestMethod == "GET") {
                val resp =
                    """
                    {
                      "branding": { "storeName": "Albion Coins", "themePreset": "HERITAGE_GOLD" },
                      "contactPage": { "headline": "Contact", "enableGeneralInquiryForm": true },
                      "termsPage": { "headline": "Terms of Sale", "requireTermsAcknowledgementOnInquiry": true }
                    }
                    """.trimIndent()
                exchange.responseHeaders.add("Content-Type", "application/json")
                exchange.sendResponseHeaders(200, resp.toByteArray().size.toLong())
                exchange.responseBody.write(resp.toByteArray())
            } else if (exchange.requestMethod == "PUT") {
                exchange.sendResponseHeaders(200, -1)
            }
            exchange.close()
        }

        server.createContext("/api/v1/listings") { exchange ->
            if (exchange.requestMethod == "GET") {
                val resp =
                    """
                    {
                      "listings": [
                        {
                          "storefrontListingId": "lst_orphan1",
                          "inventoryItemId": null,
                          "status": "ACTIVE",
                          "targetChannel": "DIRECT",
                          "showcaseUrl": "https://test/item/lst_orphan1",
                          "pricing": { "askingPrice": 45.0, "currency": "GBP" },
                          "item": { "title": "Sample Silver Coin", "categoryCode": "COINS" }
                        }
                      ]
                    }
                    """.trimIndent()
                exchange.responseHeaders.add("Content-Type", "application/json")
                exchange.sendResponseHeaders(200, resp.toByteArray().size.toLong())
                exchange.responseBody.write(resp.toByteArray())
            } else {
                val query = exchange.requestURI.query ?: ""
                val isQueue = query.contains("mode=queue")
                val resp =
                    if (isQueue) {
                        """
                        {
                          "storefrontListingId": "queue_01J9TEST",
                          "inventoryItemId": "inv_123",
                          "status": "QUEUED"
                        }
                        """.trimIndent()
                    } else {
                        """
                        {
                          "storefrontListingId": "lst_01J9TEST",
                          "inventoryItemId": "inv_123",
                          "status": "ACTIVE",
                          "showcaseUrl": "https://showcase.test/item/lst_01J9TEST",
                          "channelResult": {
                            "channel": "ebay",
                            "externalListingId": "ebay_999",
                            "externalUrl": "https://ebay.test/itm/999"
                          }
                        }
                        """.trimIndent()
                    }
                exchange.responseHeaders.add("Content-Type", "application/json")
                exchange.sendResponseHeaders(201, resp.toByteArray().size.toLong())
                exchange.responseBody.write(resp.toByteArray())
            }
            exchange.close()
        }

        server.createContext("/api/v1/local/show-window") { exchange ->
            if (exchange.requestMethod == "POST") {
                val resp = """{"status":"ok","action":"window_focused"}"""
                exchange.responseHeaders.add("Content-Type", "application/json")
                exchange.sendResponseHeaders(200, resp.toByteArray().size.toLong())
                exchange.responseBody.write(resp.toByteArray())
            } else {
                exchange.sendResponseHeaders(405, -1)
            }
            exchange.close()
        }

        server.createContext("/api/v1/listings/lst_orphan1") { exchange ->
            if (exchange.requestMethod == "DELETE") {
                val query = exchange.requestURI.query ?: ""
                if (query.contains("purge=true")) {
                    val resp = """{"status":"purged"}"""
                    exchange.responseHeaders.add("Content-Type", "application/json")
                    exchange.sendResponseHeaders(200, resp.toByteArray().size.toLong())
                    exchange.responseBody.write(resp.toByteArray())
                } else {
                    val resp = """{"status":"ended"}"""
                    exchange.responseHeaders.add("Content-Type", "application/json")
                    exchange.sendResponseHeaders(200, resp.toByteArray().size.toLong())
                    exchange.responseBody.write(resp.toByteArray())
                }
            } else {
                exchange.sendResponseHeaders(405, -1)
            }
            exchange.close()
        }

        server.createContext("/api/v1/sync/updates") { exchange ->
            val resp =
                """
                {
                  "cursor": "evt_02",
                  "hasMore": false,
                  "events": [
                    {
                      "eventId": "evt_01",
                      "timestamp": "2026-10-30T10:00:00Z",
                      "type": "ITEM_SOLD",
                      "inventoryItemId": "inv_123",
                      "saleDetails": {
                        "soldPrice": 150.0,
                        "currency": "GBP"
                      }
                    }
                  ]
                }
                """.trimIndent()
            exchange.responseHeaders.add("Content-Type", "application/json")
            exchange.sendResponseHeaders(200, resp.toByteArray().size.toLong())
            exchange.responseBody.write(resp.toByteArray())
            exchange.close()
        }

        server.createContext("/api/v1/sync/ack") { exchange ->
            exchange.sendResponseHeaders(200, -1)
            exchange.close()
        }

        server.start()
        client = StorefrontApiClient()
    }

    @After
    fun tearDown() {
        server.stop(0)
    }

    @Test
    fun testGetHealthSuccess() =
        runTest {
            val result = client.getHealth("http://127.0.0.1:$port", token)
            assertTrue(result.isSuccess)
            val health = result.getOrThrow()
            assertEquals("ok", health.status)
            assertEquals("1.0.0", health.version)
        }

    @Test
    fun testGetHealthUnauthorized() =
        runTest {
            val result = client.getHealth("http://127.0.0.1:$port", "wrong_token")
            assertTrue(result.isFailure)
        }

    @Test
    fun testGetCapabilities() =
        runTest {
            val result = client.getCapabilities("http://127.0.0.1:$port", token)
            assertTrue(result.isSuccess)
            val caps = result.getOrThrow()
            assertEquals(1, caps.size)
            assertEquals("ebay", caps[0].adapterId)
            assertEquals(24, caps[0].imagePolicy.maxPhotos)
        }

    @Test
    fun testCheckImagesAndUpload() =
        runTest {
            val checkResult = client.checkImages("http://127.0.0.1:$port", token, listOf("hash_123", "missing_hash_456"))
            assertTrue(checkResult.isSuccess)
            assertEquals(listOf("missing_hash_456"), checkResult.getOrThrow())

            val uploadResult = client.uploadImage("http://127.0.0.1:$port", token, "missing_hash_456", byteArrayOf(1, 2, 3), "image/jpeg")
            assertTrue(uploadResult.isSuccess)
        }

    @Test
    fun testGetAndUpdateStorefrontConfig() =
        runTest {
            val getResult = client.getStorefrontConfig("http://127.0.0.1:$port", token)
            assertTrue(getResult.isSuccess)
            val config = getResult.getOrThrow()
            assertEquals("Albion Coins", config.branding.storeName)

            val updatedConfig =
                config.copy(
                    branding = config.branding.copy(storeName = "Albion Coins & Medals"),
                )
            val updateResult = client.updateStorefrontConfig("http://127.0.0.1:$port", token, updatedConfig)
            assertTrue(updateResult.isSuccess)
        }

    @Test
    fun testPublishListing() =
        runTest {
            val payload =
                ListingPayload(
                    inventoryItemId = "inv_123",
                    targetChannel = "ebay",
                    pricing = ListingPricing(askingPrice = 175.0, currency = "GBP"),
                    item = ListingItemDetails(title = "1887 Double Florin"),
                )
            val result = client.publishListing("http://127.0.0.1:$port", token, payload)
            assertTrue(result.isSuccess)
            val response = result.getOrThrow()
            assertEquals("lst_01J9TEST", response.storefrontListingId)
            assertEquals("ACTIVE", response.status)
            assertEquals("ebay", response.channelResult?.channel)
            assertEquals("ebay_999", response.channelResult?.externalListingId)
        }

    @Test
    fun testPullAndAckUpdates() =
        runTest {
            val pullResult = client.pullUpdates("http://127.0.0.1:$port", token, null)
            assertTrue(pullResult.isSuccess)
            val updates = pullResult.getOrThrow()
            assertEquals("evt_02", updates.cursor)
            assertEquals(1, updates.events.size)
            assertEquals("ITEM_SOLD", updates.events[0].type)
            assertEquals(150.0, updates.events[0].saleDetails?.soldPrice)

            val ackResult = client.ackUpdates("http://127.0.0.1:$port", token, updates.cursor!!)
            assertTrue(ackResult.isSuccess)
        }

    @Test
    fun testGetListings() =
        runTest {
            val result = client.getListings("http://127.0.0.1:$port", token)
            assertTrue(result.isSuccess)
            val listings = result.getOrThrow()
            assertEquals(1, listings.size)
            assertEquals("lst_orphan1", listings[0].storefrontListingId)
            assertEquals(null, listings[0].inventoryItemId)
            assertEquals("Sample Silver Coin", listings[0].item?.title)
        }

    @Test
    fun testEndListingPurge() =
        runTest {
            val result = client.endListing("http://127.0.0.1:$port", token, "lst_orphan1", purge = true)
            assertTrue(result.isSuccess)
        }

    @Test
    fun testPublishListingFailoverToAlternateQueue() =
        runTest {
            val payload =
                ListingPayload(
                    inventoryItemId = "inv_123",
                    targetChannel = "DIRECT",
                    pricing = ListingPricing(askingPrice = 50.0, currency = "GBP"),
                    item = ListingItemDetails(title = "1902 Sovereign"),
                )
            // Primary URL points to an unreachable port, alternate URL points to our active server
            val result =
                client.publishListing(
                    baseUrl = "http://127.0.0.1:1",
                    token = token,
                    payload = payload,
                    alternateUrl = "http://127.0.0.1:$port",
                )
            assertTrue(result.isSuccess)
            val response = result.getOrThrow()
            assertEquals("queue_01J9TEST", response.storefrontListingId)
            assertEquals("QUEUED", response.status)
        }

    @Test
    fun testPublishListingFailsWhenEndpointsUnreachable() =
        runTest {
            val payload =
                ListingPayload(
                    inventoryItemId = "inv_999",
                    targetChannel = "DIRECT",
                    pricing = ListingPricing(askingPrice = 25.0, currency = "GBP"),
                    item = ListingItemDetails(title = "1840 Penny Black"),
                )
            // Both primary and alternate URLs are unreachable
            val result =
                client.publishListing(
                    baseUrl = "http://127.0.0.1:1",
                    token = token,
                    payload = payload,
                    alternateUrl = "http://127.0.0.1:2",
                )
            assertTrue(result.isFailure, "Publishing must fail when endpoints are unreachable")
        }

    @Test
    fun testShowBackofficeWindowSuccess() =
        runTest {
            val result = client.showBackofficeWindow("http://127.0.0.1:$port", token)
            assertTrue(result.isSuccess)
        }

    @Test
    fun testShowBackofficeWindowFailure() =
        runTest {
            val result = client.showBackofficeWindow("http://127.0.0.1:1", token)
            assertTrue(result.isFailure)
        }
}

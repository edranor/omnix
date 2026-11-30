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

package org.edranor.omnix.feature.inventory.domain.ezentry

import com.sun.net.httpserver.HttpServer
import io.ktor.client.HttpClient
import kotlinx.coroutines.test.runTest
import org.edranor.omnix.feature.catalog.domain.ImageRightsStatus
import java.net.InetSocketAddress
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class NumistaReferenceResolverTest {
    @Test
    fun `searches and fetches Numista details with restricted image tagging`() =
        runTest {
            var capturedApiKey: String? = null
            val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
            server.createContext("/types") { exchange ->
                capturedApiKey = exchange.requestHeaders.getFirst("Numista-API-Key")
                val path = exchange.requestURI.path
                val body =
                    if (path == "/types/5734") {
                        """
                        {
                          "id": 5734,
                          "title": "1/2 Crown - George VI",
                          "issuer": {"name": "United Kingdom"},
                          "min_year": 1937,
                          "max_year": 1946,
                          "value": {"text": "Half Crown", "numeric_value": 2.5},
                          "composition": {"text": "Silver (.500)"},
                          "weight": 14.14,
                          "size": 32.3,
                          "shape": "Round",
                          "edge": {"type": "Reeded"},
                          "ruler": [{"name": "George VI"}],
                          "references": [
                            {"catalogue": {"code": "KM"}, "number": "856"},
                            {"catalogue": {"code": "SP"}, "number": "4080"}
                          ],
                          "obverse": {"picture": "https://example.invalid/obv.jpg"},
                          "reverse": {"picture": "https://example.invalid/rev.jpg"}
                        }
                        """.trimIndent()
                    } else {
                        """
                        {
                          "count": 1,
                          "types": [
                            {
                              "id": 5734,
                              "title": "1/2 Crown - George VI",
                              "issuer": {"name": "United Kingdom"},
                              "min_year": 1937,
                              "max_year": 1946,
                              "obverse_thumbnail": "https://example.invalid/obv_thumb.jpg",
                              "reverse_thumbnail": "https://example.invalid/rev_thumb.jpg"
                            }
                          ]
                        }
                        """.trimIndent()
                    }
                val bytes = body.toByteArray(Charsets.UTF_8)
                exchange.responseHeaders.set("Content-Type", "application/json")
                exchange.sendResponseHeaders(200, bytes.size.toLong())
                exchange.responseBody.use { it.write(bytes) }
            }
            server.start()

            val client = HttpClient()
            try {
                val resolver =
                    NumistaReferenceResolver(
                        httpClient = client,
                        apiKeyProvider = { "test-numista-key" },
                        baseUrl = "http://127.0.0.1:${server.address.port}",
                    )
                val draft = CoinIntakeSanitizer().sanitize("UK 1942 Half Crown")
                val searchHits = resolver.search(draft, "COINS")

                assertEquals("test-numista-key", capturedApiKey)
                assertEquals(1, searchHits.size)
                val first = searchHits.first()
                assertEquals(CatalogSource.NUMISTA, first.source)
                assertEquals("N#5734", first.catalogCode)
                assertEquals(ImageRightsStatus.THIRD_PARTY_RESTRICTED, first.referenceImageRights)

                val detail = resolver.fetchDetails(first.id)
                assertNotNull(detail)
                assertEquals("numista", detail.sourceId)
                assertEquals("5734", detail.sourceItemId)
                assertEquals("George VI", detail.sectionName)
                assertTrue(detail.publisherCodes.contains("KM" to "KM# 856"))
                assertTrue(detail.publisherCodes.contains("S" to "S.4080"))
                assertEquals("14.14 g", detail.specs["Weight"])
                assertEquals(ImageRightsStatus.THIRD_PARTY_RESTRICTED, detail.imageRightsStatus)
                assertEquals(2, detail.referenceImageUrls.size)
            } finally {
                client.close()
                server.stop(0)
            }
        }

    @Test
    fun `returns empty when api key is missing`() =
        runTest {
            val client = HttpClient()
            try {
                val resolver = NumistaReferenceResolver(client, apiKeyProvider = { "" })
                assertTrue(resolver.search(CoinIntakeSanitizer().sanitize("UK 1942 2/6"), "COINS").isEmpty())
                assertNull(resolver.fetchDetails("5734"))
            } finally {
                client.close()
            }
        }
}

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

package org.edranor.omnix.feature.ai.data

import com.russhwolf.settings.MapSettings
import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.test.runTest
import org.edranor.omnix.data.repository.SettingsRepository
import org.edranor.omnix.feature.ai.domain.VisionAiConfig
import org.edranor.omnix.feature.ai.domain.VisionAiProvider
import org.edranor.omnix.feature.valuation.domain.BaselineExtractorRequest
import java.net.InetSocketAddress
import java.nio.charset.StandardCharsets
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class JvmVisionAiServiceTest {
    private val service = JvmVisionAiService()

    @Test
    fun resolveFromSettings_honorsExplicitProviderAndAutoFallbackPriority() {
        val settings = SettingsRepository(MapSettings())

        // No keys -> falls back to Local Ollama
        val defaultCfg = VisionAiConfig.resolveFromSettings(settings)
        assertEquals(VisionAiProvider.OLLAMA, defaultCfg.provider)

        // Gemini key only -> selects Gemini
        settings.upsertSetting(BaselineExtractorRequest.SETTING_GEMINI_API_KEY, "gem-key")
        val gemCfg = VisionAiConfig.resolveFromSettings(settings)
        assertEquals(VisionAiProvider.GEMINI, gemCfg.provider)
        assertEquals("gem-key", gemCfg.apiKey)

        // OpenCode key added -> auto prefers OpenCode Go
        settings.upsertSetting(BaselineExtractorRequest.SETTING_OPENCODE_API_KEY, "oc-key")
        val ocCfg = VisionAiConfig.resolveFromSettings(settings)
        assertEquals(VisionAiProvider.OPENCODE, ocCfg.provider)
        assertEquals("oc-key", ocCfg.apiKey)

        // Explicit default provider overrides auto priority
        settings.upsertSetting(BaselineExtractorRequest.SETTING_DEFAULT_VISION_PROVIDER, "ollama")
        val forcedOllama = VisionAiConfig.resolveFromSettings(settings)
        assertEquals(VisionAiProvider.OLLAMA, forcedOllama.provider)
    }

    @Test
    fun identifyItem_viaOpenCode_sendsSessionHeaderAndParsesIdentification() =
        runTest {
            var receivedAuth: String? = null
            var receivedSession: String? = null
            var receivedPath: String? = null
            val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
            server.createContext("/") { exchange ->
                receivedPath = exchange.requestURI.path
                receivedAuth = exchange.requestHeaders.getFirst("Authorization")
                receivedSession = exchange.requestHeaders.getFirst("x-opencode-session")
                val body =
                    """
                    {
                      "choices": [
                        {
                          "message": {
                            "content": "```json\n{\"country\":\"Great Britain\",\"year\":\"1940\",\"denomination\":\"1/2d\",\"catalog_number\":\"SG 479\",\"confidence\":\"HIGH\"}\n```"
                          }
                        }
                      ]
                    }
                    """.trimIndent().toByteArray(StandardCharsets.UTF_8)
                exchange.sendResponseHeaders(200, body.size.toLong())
                exchange.responseBody.use { it.write(body) }
            }
            server.start()
            try {
                val baseUrl = "http://127.0.0.1:${server.address.port}/zen/go/v1"
                val result =
                    service.identifyItem(
                        imageBytes = byteArrayOf(1, 2, 3, 4),
                        config =
                            VisionAiConfig(
                                provider = VisionAiProvider.OPENCODE,
                                model = "kimi-k2.5",
                                apiKey = "oc-secret",
                                baseUrl = baseUrl,
                            ),
                    )
                assertTrue(result.isSuccess, "Expected success but got ${result.exceptionOrNull()}")
                val data = result.getOrThrow()
                assertEquals("/zen/go/v1/chat/completions", receivedPath)
                assertEquals("Bearer oc-secret", receivedAuth)
                assertNotNull(receivedSession)
                assertTrue(receivedSession!!.startsWith("omnix-"))
                assertEquals("Great Britain", data.country)
                assertEquals("1940", data.year)
                assertEquals("SG 479", data.catalogNumber)
            } finally {
                server.stop(0)
            }
        }

    @Test
    fun identifyItem_viaOllama_postsToApiChatAndParsesIdentification() =
        runTest {
            var receivedPath: String? = null
            val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
            server.createContext("/") { exchange ->
                receivedPath = exchange.requestURI.path
                val body =
                    """
                    {
                      "message": {
                        "content": "{\"country\":\"United Kingdom\",\"year\":\"1937\",\"denomination\":\"1 1/2d\",\"catalog_number\":\"SG 461\",\"confidence\":\"MEDIUM\"}"
                      }
                    }
                    """.trimIndent().toByteArray(StandardCharsets.UTF_8)
                exchange.sendResponseHeaders(200, body.size.toLong())
                exchange.responseBody.use { it.write(body) }
            }
            server.start()
            try {
                val baseUrl = "http://127.0.0.1:${server.address.port}"
                val result =
                    service.identifyItem(
                        imageBytes = byteArrayOf(5, 6, 7, 8),
                        config =
                            VisionAiConfig(
                                provider = VisionAiProvider.OLLAMA,
                                model = "qwen2.5vl",
                                baseUrl = baseUrl,
                            ),
                    )
                assertTrue(result.isSuccess, "Expected success but got ${result.exceptionOrNull()}")
                val data = result.getOrThrow()
                assertEquals("/api/chat", receivedPath)
                assertEquals("United Kingdom", data.country)
                assertEquals("1937", data.year)
                assertEquals("SG 461", data.catalogNumber)
            } finally {
                server.stop(0)
            }
        }

    @Test
    fun identifyItem_viaOpenCode_failsCleanlyWhenApiKeyBlank() =
        runTest {
            val result =
                service.identifyItem(
                    imageBytes = byteArrayOf(1, 2, 3),
                    config = VisionAiConfig(provider = VisionAiProvider.OPENCODE, model = "kimi-k2.5", apiKey = ""),
                )
            assertTrue(result.isFailure)
            assertTrue(result.exceptionOrNull()?.message?.contains("OpenCode API key") == true)
        }

    @Test
    fun buildIdentificationPrompt_adaptsToCollectibleCategory() {
        val stampPrompt = service.buildIdentificationPrompt(categoryName = "Stamps")
        assertTrue(stampPrompt.contains("philatelist"))
        assertTrue(stampPrompt.contains("SG 484"))

        val coinPrompt = service.buildIdentificationPrompt(categoryName = "Coins")
        assertTrue(coinPrompt.contains("numismatist"))
        assertTrue(coinPrompt.contains("KM 911"))
        assertTrue(coinPrompt.contains("mint mark"))

        val banknotePrompt = service.buildIdentificationPrompt(categoryName = "Banknotes")
        assertTrue(banknotePrompt.contains("notaphilist"))
        assertTrue(banknotePrompt.contains("Pick P-374"))

        val customPrompt = service.buildIdentificationPrompt(categoryName = "Diecast Cars")
        assertTrue(customPrompt.contains("Diecast Cars"))
        assertTrue(!customPrompt.contains("philatelist"))

        val genericPrompt = service.buildIdentificationPrompt(categoryName = null)
        assertTrue(genericPrompt.contains("collectibles identification specialist"))
        assertTrue(!genericPrompt.contains("philatelist"))
    }
}

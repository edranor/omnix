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

package org.edranor.omnix.feature.valuation.presentation

import com.russhwolf.settings.MapSettings
import org.edranor.omnix.data.repository.SettingsRepository
import org.edranor.omnix.feature.valuation.domain.BaselineExtractorRequest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class BaselineExtractorRunnerTest {
    private fun createSettings(): SettingsRepository =
        SettingsRepository(MapSettings()).apply {
            upsertSetting(BaselineExtractorRequest.SETTING_GEMINI_API_KEY, "gem-secret-key")
            upsertSetting(BaselineExtractorRequest.SETTING_OPENCODE_API_KEY, "oc-secret-key")
            upsertSetting(BaselineExtractorRequest.SETTING_OPENCODE_URL, "https://opencode.ai/zen/v1")
            upsertSetting(BaselineExtractorRequest.SETTING_OLLAMA_URL, "http://192.168.1.50:11434")
        }

    @Test
    fun opencodeRequestResolvesOnlyOpenCodeKeyAndFallbackUrl() {
        val settings = createSettings()
        val req =
            BaselineExtractorRequest(
                aiProvider = BaselineExtractorRequest.PROVIDER_OPENCODE,
                opencodeUrl = "",
                geminiApiKey = "stale-gem-key",
            )

        val resolved = resolveEffectiveExtractorRequest(req, settings)

        assertEquals("oc-secret-key", resolved.opencodeApiKey)
        assertEquals("https://opencode.ai/zen/v1", resolved.opencodeUrl)
        assertNull(resolved.geminiApiKey, "Gemini key must not be forwarded on OpenCode requests")
    }

    @Test
    fun geminiRequestResolvesOnlyGeminiKeyAndDropsOpenCodeKey() {
        val settings = createSettings()
        val req =
            BaselineExtractorRequest(
                aiProvider = BaselineExtractorRequest.PROVIDER_GEMINI,
                opencodeApiKey = "stale-oc-key",
            )

        val resolved = resolveEffectiveExtractorRequest(req, settings)

        assertEquals("gem-secret-key", resolved.geminiApiKey)
        assertNull(resolved.opencodeApiKey, "OpenCode key must not be forwarded on Gemini requests")
    }

    @Test
    fun ollamaRequestDropsCloudKeysAndFallsBackToConfiguredOllamaUrl() {
        val settings = createSettings()
        val req =
            BaselineExtractorRequest(
                aiProvider = BaselineExtractorRequest.PROVIDER_OLLAMA,
                ollamaUrl = "   ",
                geminiApiKey = "stale-gem",
                opencodeApiKey = "stale-oc",
            )

        val resolved = resolveEffectiveExtractorRequest(req, settings)

        assertNull(resolved.geminiApiKey)
        assertNull(resolved.opencodeApiKey)
        assertEquals("http://192.168.1.50:11434", resolved.ollamaUrl)
    }
}

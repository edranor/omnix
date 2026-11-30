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

import com.russhwolf.settings.MapSettings
import org.edranor.omnix.core.utils.ExternalToolsLauncher
import org.edranor.omnix.data.repository.SettingsRepository
import org.edranor.omnix.feature.storefront.domain.SalesChannelRegistry
import org.junit.After
import org.junit.Before
import org.junit.Test
import java.io.File
import java.nio.file.Files
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SalesChannelRegistryTest {
    private lateinit var tempDir: File
    private lateinit var settingsRepository: SettingsRepository
    private lateinit var launcher: ExternalToolsLauncher

    @Before
    fun setUp() {
        tempDir = Files.createTempDirectory("sales_channels_test").toFile()
        settingsRepository = SettingsRepository(MapSettings())
        launcher = ExternalToolsLauncher()
    }

    @After
    fun tearDown() {
        tempDir.deleteRecursively()
    }

    @Test
    fun testPriority3_bundledDefaultsReturnedWhenNoStorefrontOrFile() {
        val registry =
            SalesChannelRegistry(
                settingsRepository = settingsRepository,
                launcher = launcher,
                referenceDataDirProvider = { tempDir.absolutePath },
            )

        val channels = registry.getChannels()
        assertTrue(channels.isNotEmpty())

        val direct = channels.find { it.id == "DIRECT" }
        val ebay = channels.find { it.id == "EBAY" }
        val colnect = channels.find { it.id == "COLNECT" }

        assertTrue(direct != null, "DIRECT channel must exist in bundled defaults")
        assertTrue(direct.sanctionsCompliant, "DIRECT channel must be sanctions compliant")
        assertTrue(ebay != null, "EBAY channel must exist in bundled defaults")
        assertFalse(ebay.sanctionsCompliant, "EBAY channel must not be sanctions compliant")
        assertTrue(colnect != null, "COLNECT channel must exist in bundled defaults")
    }

    @Test
    fun testPriority2_externalFileOverridesBundledDefaults() {
        val customJson =
            """
            [
              {
                "id": "CUSTOM_DIRECT",
                "displayName": "My Custom Direct Store",
                "isConfigured": true,
                "sanctionsCompliant": true
              },
              {
                "id": "ETSY",
                "displayName": "Etsy Collectibles",
                "isConfigured": true,
                "sanctionsCompliant": false
              }
            ]
            """.trimIndent()
        File(tempDir, "sales_channels.json").writeText(customJson)

        val registry =
            SalesChannelRegistry(
                settingsRepository = settingsRepository,
                launcher = launcher,
                referenceDataDirProvider = { tempDir.absolutePath },
            )

        val channels = registry.getChannels()
        assertEquals(2, channels.size)
        assertEquals("CUSTOM_DIRECT", channels[0].id)
        assertEquals("My Custom Direct Store", channels[0].displayName)
        assertTrue(channels[0].sanctionsCompliant)
        assertEquals("ETSY", channels[1].id)
        assertEquals("Etsy Collectibles", channels[1].displayName)
        assertFalse(channels[1].sanctionsCompliant)
    }

    @Test
    fun testPriority1_storefrontApiCapabilitiesOverrideExternalFileAndBundled() {
        // Prepare external file (Priority 2)
        val customJson =
            """
            [
              {
                "id": "ETSY",
                "displayName": "Etsy Collectibles",
                "isConfigured": true,
                "sanctionsCompliant": false
              }
            ]
            """.trimIndent()
        File(tempDir, "sales_channels.json").writeText(customJson)

        // Enable Storefront and provide cached capabilities (Priority 1)
        settingsRepository.updateStorefrontUrl("https://store.example.com")
        settingsRepository.updateStorefrontApiToken("secret_token")
        val apiCapabilitiesJson =
            """
            [
              {
                "adapterId": "direct",
                "displayName": "Omnix Direct Web",
                "isConfigured": true
              },
              {
                "adapterId": "ebay",
                "displayName": "eBay UK",
                "isConfigured": true
              },
              {
                "adapterId": "vcoins",
                "displayName": "VCoins Marketplace",
                "isConfigured": false
              }
            ]
            """.trimIndent()
        settingsRepository.updateStorefrontCapabilitiesCacheJson(apiCapabilitiesJson)

        val registry =
            SalesChannelRegistry(
                settingsRepository = settingsRepository,
                launcher = launcher,
                referenceDataDirProvider = { tempDir.absolutePath },
            )

        val channels = registry.getChannels()
        assertEquals(3, channels.size)
        assertEquals(listOf("DIRECT", "EBAY", "VCOINS"), channels.map { it.id })
        assertEquals("Omnix Direct Web", channels.find { it.id == "DIRECT" }?.displayName)
        assertTrue(channels.find { it.id == "DIRECT" }?.sanctionsCompliant == true)
        assertEquals("VCoins Marketplace", channels.find { it.id == "VCOINS" }?.displayName)
        assertFalse(channels.find { it.id == "VCOINS" }?.isConfigured == true)
    }

    @Test
    fun testStorefrontDisabled_fallsBackToExternalFileOrBundled() {
        // If storefront capabilities exist in cache but storefront credentials are removed (disabled)
        settingsRepository.updateStorefrontUrl("")
        settingsRepository.updateStorefrontApiToken("")
        settingsRepository.updateStorefrontCapabilitiesCacheJson("""[{"adapterId":"ebay","displayName":"eBay Live","isConfigured":true}]""")

        val customJson =
            """
            [
              {
                "id": "OFFLINE_FALLBACK",
                "displayName": "Offline Fallback Channel",
                "isConfigured": true,
                "sanctionsCompliant": true
              }
            ]
            """.trimIndent()
        File(tempDir, "sales_channels.json").writeText(customJson)

        val registry =
            SalesChannelRegistry(
                settingsRepository = settingsRepository,
                launcher = launcher,
                referenceDataDirProvider = { tempDir.absolutePath },
            )

        val channels = registry.getChannels()
        assertEquals(1, channels.size)
        assertEquals("OFFLINE_FALLBACK", channels[0].id)
    }
}

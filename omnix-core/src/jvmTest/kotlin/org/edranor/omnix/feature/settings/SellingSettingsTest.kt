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

package org.edranor.omnix.feature.settings

import com.russhwolf.settings.MapSettings
import org.edranor.omnix.data.repository.SettingsRepository
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SellingSettingsTest {
    @Test
    fun testSellingIntegrationToggleAndUrls() {
        val mapSettings = MapSettings()
        val repository = SettingsRepository(mapSettings)

        // Default state without URLs or explicit toggle
        assertFalse(repository.isSellingEnabled.value)
        assertFalse(repository.isStorefrontEnabled.value)
        assertEquals("", repository.storefrontUrl.value)
        assertEquals("", repository.storefrontAlternateUrl.value)

        // Enable selling integration
        repository.updateSellingEnabled(true)
        assertTrue(repository.isSellingEnabled.value)
        // Storefront still disabled until at least one URL is provided
        assertFalse(repository.isStorefrontEnabled.value)

        // Set primary BackOffice URL
        repository.updateStorefrontUrl("http://127.0.0.1:8090/")
        assertEquals("http://127.0.0.1:8090", repository.storefrontUrl.value)
        assertTrue(repository.isStorefrontEnabled.value)

        // Set alternate queue URL
        repository.updateStorefrontAlternateUrl("https://coins.example.co.uk/")
        assertEquals("https://coins.example.co.uk", repository.storefrontAlternateUrl.value)

        // When selling is toggled off, isStorefrontEnabled becomes false
        repository.updateSellingEnabled(false)
        assertFalse(repository.isSellingEnabled.value)
        assertFalse(repository.isStorefrontEnabled.value)

        // Toggle back on restores isStorefrontEnabled
        repository.updateSellingEnabled(true)
        assertTrue(repository.isStorefrontEnabled.value)
    }

    @Test
    fun testInitialStatePreservesExistingStorefrontUrl() {
        val mapSettings = MapSettings()
        mapSettings.putString("storefront.url", "http://existing.storefront.test")

        val repository = SettingsRepository(mapSettings)
        assertTrue(repository.isSellingEnabled.value)
        assertTrue(repository.isStorefrontEnabled.value)
        assertEquals("http://existing.storefront.test", repository.storefrontUrl.value)
    }
}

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

package org.edranor.omnix.feature.storefront.domain

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import org.edranor.omnix.core.logging.OmnixLogger
import org.edranor.omnix.core.resources.BundledResources
import org.edranor.omnix.core.serialization.AppJson
import org.edranor.omnix.core.utils.ExternalToolsLauncher
import org.edranor.omnix.domain.repository.SettingsRepository

@Serializable
data class SalesChannelModel(
    val id: String,
    val displayName: String,
    val description: String = "",
    val isConfigured: Boolean = true,
    val sanctionsCompliant: Boolean = false,
)

/**
 * Registry resolving the active sales channels according to a 3-tiered priority hierarchy:
 * 1. Priority 1 (Highest Authority): Live/cached Storefront API capabilities (/api/v1/adapters/capabilities).
 * 2. Priority 2 (Intermediate Fallback): Config / Reference Data JSON (<ReferenceDataDir>/sales_channels.json).
 * 3. Priority 3 (Baseline Default): Bundled composeResources (files/reference_data/sales_channels.json).
 */
class SalesChannelRegistry(
    private val settingsRepository: SettingsRepository,
    private val launcher: ExternalToolsLauncher = ExternalToolsLauncher(),
    private val referenceDataDirProvider: (() -> String)? = null,
) {
    private val json = AppJson

    private val _channels = MutableStateFlow<List<SalesChannelModel>>(emptyList())
    val channels: StateFlow<List<SalesChannelModel>> = _channels.asStateFlow()

    init {
        refreshChannels()
    }

    /**
     * Recomputes the channel list based on the 3-tiered hierarchy and updates [channels].
     */
    fun refreshChannels(): List<SalesChannelModel> {
        // Priority 1: Storefront API capabilities (cached) if Storefront is enabled & cache is present
        if (settingsRepository.isStorefrontEnabled.value) {
            val cachedJson = settingsRepository.storefrontCapabilitiesCacheJson.value.trim()
            if (cachedJson.isNotBlank()) {
                try {
                    val caps = json.decodeFromString(ListSerializer(StoreCapabilities.serializer()), cachedJson)
                    if (caps.isNotEmpty()) {
                        val apiChannels =
                            caps.map { cap ->
                                val rawId = cap.adapterId.uppercase()
                                val capId = if (rawId == "SHOWCASE") "DIRECT" else rawId
                                SalesChannelModel(
                                    id = capId,
                                    displayName = if (rawId == "SHOWCASE" && cap.displayName.isBlank()) "Direct (Contact Seller)" else cap.displayName,
                                    description = "Storefront adapter (${cap.adapterId})",
                                    isConfigured = cap.isConfigured,
                                    sanctionsCompliant = capId == "DIRECT",
                                )
                            }
                        _channels.value = apiChannels
                        return apiChannels
                    }
                } catch (e: Exception) {
                    OmnixLogger.w("SalesChannelRegistry", "Failed parsing cached Storefront capabilities: ${e.message}")
                }
            }
        }

        // Priority 2: Intermediate fallback from Config / Reference Data file
        val externalChannels = loadFromReferenceDataFile()
        if (!externalChannels.isNullOrEmpty()) {
            _channels.value = externalChannels
            return externalChannels
        }

        // Priority 3: Baseline default from bundled composeResources
        val bundledChannels = loadBundledDefaults()
        _channels.value = bundledChannels
        return bundledChannels
    }

    private fun loadFromReferenceDataFile(): List<SalesChannelModel>? {
        return try {
            val dir =
                referenceDataDirProvider?.invoke()
                    ?: settingsRepository.referenceDataLocation.value.ifBlank { launcher.getReferenceDataDir() }
            val fileContent = launcher.readTextFile(dir, "sales_channels.json")
            if (!fileContent.isNullOrBlank()) {
                json.decodeFromString(ListSerializer(SalesChannelModel.serializer()), fileContent)
            } else {
                null
            }
        } catch (e: Exception) {
            OmnixLogger.w("SalesChannelRegistry", "Failed loading external sales_channels.json: ${e.message}")
            null
        }
    }

    private fun loadBundledDefaults(): List<SalesChannelModel> {
        return try {
            val raw =
                runBlocking {
                    BundledResources.readBytes("files/reference_data/sales_channels.json").decodeToString()
                }
            json.decodeFromString(ListSerializer(SalesChannelModel.serializer()), raw)
        } catch (e: Exception) {
            OmnixLogger.e("SalesChannelRegistry", "Failed loading bundled sales_channels.json: ${e.message}", e)
            listOf(
                SalesChannelModel("DIRECT", "Direct (Contact Seller)", isConfigured = true, sanctionsCompliant = true),
                SalesChannelModel("EBAY", "eBay", isConfigured = true, sanctionsCompliant = false),
                SalesChannelModel("COLNECT", "Colnect Marketplace", isConfigured = false, sanctionsCompliant = false),
            )
        }
    }

    fun getChannels(): List<SalesChannelModel> {
        val current = _channels.value
        return if (current.isNotEmpty()) current else refreshChannels()
    }
}

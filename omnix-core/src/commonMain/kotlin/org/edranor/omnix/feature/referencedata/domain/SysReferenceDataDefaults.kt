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

package org.edranor.omnix.feature.referencedata.domain

import kotlinx.coroutines.runBlocking
import org.edranor.omnix.core.resources.BundledResources
import org.edranor.omnix.core.serialization.AppJson

/**
 * Built-in reference data blueprints providing starter locations, categories, and catalogs.
 *
 * Reference data files are stored in composeResources/files/reference_data/ and loaded dynamically at runtime.
 */
object SysReferenceDataDefaults {
    private fun loadReferenceData(filename: String): String =
        runBlocking {
            BundledResources.readBytes("files/reference_data/$filename").decodeToString()
        }

    val STAMPS_REFERENCE_DATA: String by lazy { loadReferenceData("stamps_reference_data.json") }
    val COINS_REFERENCE_DATA: String by lazy { loadReferenceData("coins_reference_data.json") }
    val BANKNOTES_REFERENCE_DATA: String by lazy { loadReferenceData("banknotes_reference_data.json") }
    val GENERIC_REFERENCE_DATA: String by lazy { loadReferenceData("reference_data.json") }
    val COLNECT_REFERENCE_DATA: String by lazy { loadReferenceData("colnect_reference_data.json") }

    val FACTORY_REFERENCE_DATA: Map<String, String> by lazy {
        mapOf(
            "colnect" to COLNECT_REFERENCE_DATA,
            "colnect_reference_data.json" to COLNECT_REFERENCE_DATA,
            "stamps" to STAMPS_REFERENCE_DATA,
            "stamps_reference_data.json" to STAMPS_REFERENCE_DATA,
            "coins" to COINS_REFERENCE_DATA,
            "coins_reference_data.json" to COINS_REFERENCE_DATA,
            "banknotes" to BANKNOTES_REFERENCE_DATA,
            "banknotes_reference_data.json" to BANKNOTES_REFERENCE_DATA,
            "reference_data.json" to GENERIC_REFERENCE_DATA,
            "generic" to GENERIC_REFERENCE_DATA,
        )
    }

    private val json = AppJson

    /**
     * Resolves compiled starter reference data for a given filename or category key.
     *
     * @param key The category code or reference data filename.
     * @return The parsed [ReferenceDataOverrides] or null if not a recognized built-in key.
     */
    fun getDefaultOverrides(key: String?): ReferenceDataOverrides? {
        if (key == null) return null
        val normalized = key.lowercase().trim()
        val jsonStr =
            FACTORY_REFERENCE_DATA[normalized]
                ?: FACTORY_REFERENCE_DATA["${normalized}_reference_data.json"]
                ?: FACTORY_REFERENCE_DATA[normalized.removeSuffix("_reference_data.json")]
                ?: FACTORY_REFERENCE_DATA[normalized.removeSuffix(".json")]
                ?: FACTORY_REFERENCE_DATA["${normalized.removeSuffix(".json")}_reference_data.json"]
                ?: FACTORY_REFERENCE_DATA["$normalized.json"]
                ?: return null
        return try {
            json.decodeFromString<ReferenceDataOverrides>(jsonStr)
        } catch (e: Exception) {
            null
        }
    }
}

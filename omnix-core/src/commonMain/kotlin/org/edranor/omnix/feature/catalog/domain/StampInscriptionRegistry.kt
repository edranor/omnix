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

package org.edranor.omnix.feature.catalog.domain

import kotlinx.coroutines.runBlocking
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.edranor.omnix.core.resources.BundledResources

/**
 * Serialized entry from philatelic stamp inscriptions table.
 *
 * @property inscription Primary engraved inscription (e.g. "HELVETIA", "CCCP").
 * @property country Standard country name in catalog (e.g. "Switzerland", "Russia").
 * @property aliases Alternate historical or dialect inscriptions.
 */
@Serializable
data class StampInscriptionEntry(
    val inscription: String,
    val country: String,
    val aliases: List<String> = emptyList(),
)

/**
 * Registry mapping engraved worldwide stamp inscriptions to standardized catalog countries.
 */
object StampInscriptionRegistry {
    private val json = Json { ignoreUnknownKeys = true }
    private var customMap: Map<String, String>? = null

    private val lookupMap: Map<String, String> by lazy {
        loadFromResourcesSync() ?: defaultInscriptions()
    }

    private fun loadFromResourcesSync(): Map<String, String>? {
        return try {
            val raw =
                runBlocking {
                    BundledResources.readBytes("files/reference_data/stamp_inscriptions.json").decodeToString()
                }
            parseInscriptions(raw)
        } catch (_: Exception) {
            null
        }
    }

    private fun parseInscriptions(raw: String): Map<String, String> {
        val entries = json.decodeFromString<List<StampInscriptionEntry>>(raw)
        val map = mutableMapOf<String, String>()
        for (entry in entries) {
            map[entry.inscription.uppercase()] = entry.country
            for (alias in entry.aliases) {
                map[alias.uppercase()] = entry.country
            }
        }
        return map
    }

    /**
     * Loads inscriptions from composeResources JSON file asynchronously.
     */
    suspend fun loadFromResources(): Map<String, String> {
        return try {
            val raw = BundledResources.readBytes("files/reference_data/stamp_inscriptions.json").decodeToString()
            val map = parseInscriptions(raw)
            customMap = map
            map
        } catch (_: Exception) {
            getActiveMap()
        }
    }

    private fun getActiveMap(): Map<String, String> = customMap ?: lookupMap

    /**
     * Looks up the standard catalog country name for a given word or inscription token.
     */
    fun lookupCountry(token: String): String? {
        return getActiveMap()[token.uppercase()]
    }

    private fun defaultInscriptions(): Map<String, String> =
        mapOf(
            "HELVETIA" to "Switzerland",
            "HELVETIE" to "Switzerland",
            "MAGYAR" to "Hungary",
            "MAGYARORSZAG" to "Hungary",
            "SUOMI" to "Finland",
            "SVERIGE" to "Sweden",
            "NORGE" to "Norway",
            "DANMARK" to "Denmark",
            "ISLAND" to "Iceland",
            "DEUTSCHES" to "Germany",
            "REICH" to "Germany",
            "BUNDESPOST" to "Germany",
            "DDR" to "Germany",
            "OESTERREICH" to "Austria",
            "ÖSTERREICH" to "Austria",
            "CORREOS" to "Spain",
            "ESPANA" to "Spain",
            "ESPAÑA" to "Spain",
            "POSTES" to "France",
            "ITALIA" to "Italy",
            "BELGIQUE" to "Belgium",
            "BELGIE" to "Belgium",
            "NEDERLAND" to "Netherlands",
            "PORTUGAL" to "Portugal",
            "CCCP" to "Russia",
            "РОССИЯ" to "Russia",
            "USSR" to "Russia",
            "NIPPON" to "Japan",
            "CESKOSLOVENSKO" to "Czechoslovakia",
            "POLSKA" to "Poland",
            "HRVATSKA" to "Croatia",
            "SHQIPERIA" to "Albania",
            "EESTI" to "Estonia",
            "LATVIJA" to "Latvia",
            "LIETUVA" to "Lithuania",
            "ELLAS" to "Greece",
            "ΕΛΛΑΣ" to "Greece",
            "BRASIL" to "Brazil",
            "TURKIYE" to "Turkey",
            "POUL-E" to "Iran",
            "MAROC" to "Morocco",
            "SIAM" to "Thailand",
            "THAILAND" to "Thailand",
            "EGYPT" to "Egypt",
            "SUID-AFRIKA" to "South Africa",
            "AUSTRALIA" to "Australia",
            "CANADA" to "Canada",
            "BHARAT" to "India",
            "INDIA" to "India",
        )
}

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

import kotlinx.serialization.json.Json

/**
 * Built-in reference data blueprints providing starter locations, categories, and catalogs.
 */
object SysReferenceDataDefaults {
    val STAMPS_REFERENCE_DATA =
        """
        {
          "globalDefaultCatalog": "SG",
          "categories": [
            {
              "name": "Stamps",
              "code": "stamps",
              "defaultCatalog": "SG",
              "locations": [
                {
                  "name": "Stamp Album 1",
                  "type": "Album"
                },
                {
                  "name": "Stockbook A",
                  "type": "Stockbook"
                },
                {
                  "name": "Box 1",
                  "type": "Box"
                }
              ]
            }
          ],
          "locations": [
            {
              "name": "Stamp Album 1",
              "type": "Album"
            },
            {
              "name": "Stockbook A",
              "type": "Stockbook"
            },
            {
              "name": "Box 1",
              "type": "Box"
            }
          ],
          "publishers": {
            "SG": "Stanley Gibbons",
            "Sn": "Scott",
            "Mi": "Michel",
            "Yt": "Yvert et Tellier"
          },
          "catalogAliases": {
            "Stanley Gibbons": "SG",
            "Scott": "Sn",
            "Michel": "Mi"
          }
        }
        """.trimIndent()

    val COINS_REFERENCE_DATA =
        """
        {
          "globalDefaultCatalog": "KM",
          "categories": [
            {
              "name": "Coins",
              "code": "coins",
              "defaultCatalog": "KM",
              "locations": [
                {
                  "name": "Coin Album 1",
                  "type": "Album"
                },
                {
                  "name": "Coin Cabinet",
                  "type": "Cabinet"
                },
                {
                  "name": "2x2 Holder Box 1",
                  "type": "Box"
                }
              ]
            }
          ],
          "locations": [
            {
              "name": "Coin Album 1",
              "type": "Album"
            },
            {
              "name": "Coin Cabinet",
              "type": "Cabinet"
            },
            {
              "name": "2x2 Holder Box 1",
              "type": "Box"
            }
          ],
          "publishers": {
            "KM": "Krause-Mishler",
            "WCC": "World Coin Catalog"
          },
          "catalogAliases": {
            "Krause": "KM"
          }
        }
        """.trimIndent()

    val BANKNOTES_REFERENCE_DATA =
        """
        {
          "globalDefaultCatalog": "P",
          "categories": [
            {
              "name": "Banknotes",
              "code": "banknotes",
              "defaultCatalog": "P",
              "locations": [
                {
                  "name": "Banknote Album 1",
                  "type": "Album"
                },
                {
                  "name": "Banknote Binder 1",
                  "type": "Binder"
                },
                {
                  "name": "Storage Box 1",
                  "type": "Box"
                }
              ]
            }
          ],
          "locations": [
            {
              "name": "Banknote Album 1",
              "type": "Album"
            },
            {
              "name": "Banknote Binder 1",
              "type": "Binder"
            },
            {
              "name": "Storage Box 1",
              "type": "Box"
            }
          ],
          "publishers": {
            "P": "Pick",
            "BN": "Banknote Book"
          },
          "catalogAliases": {
            "Pick": "P"
          }
        }
        """.trimIndent()

    val GENERIC_REFERENCE_DATA =
        """
        {
          "locations": [
            {
              "name": "Main Box",
              "type": "Box"
            },
            {
              "name": "Album 1",
              "type": "Album"
            },
            {
              "name": "Binder 1",
              "type": "Binder"
            }
          ]
        }
        """.trimIndent()

    val COLNECT_REFERENCE_DATA =
        """
        {
          "globalDefaultCatalog": "Col",
          "categories": [
            {
              "name": "Coins",
              "code": "coins",
              "defaultCatalog": "WCC",
              "locations": [
                {
                  "name": "Coin Album 1",
                  "type": "Album"
                },
                {
                  "name": "Coin Cabinet",
                  "type": "Cabinet"
                },
                {
                  "name": "2x2 Holder Box 1",
                  "type": "Box"
                },
                {
                  "name": "Main Vault Box",
                  "type": "Vault"
                }
              ]
            },
            {
              "name": "Stamps",
              "code": "stamps",
              "defaultCatalog": "Sg",
              "locations": [
                {
                  "name": "Album 1",
                  "type": "Album"
                },
                {
                  "name": "Stock Book A",
                  "type": "Stockbook"
                },
                {
                  "name": "Storage Box 1",
                  "type": "Box"
                }
              ]
            },
            {
              "name": "Banknotes",
              "code": "banknotes",
              "defaultCatalog": "Wor",
              "locations": [
                {
                  "name": "Banknote Album 1",
                  "type": "Album"
                },
                {
                  "name": "Banknote Binder 1",
                  "type": "Binder"
                },
                {
                  "name": "Storage Box 1",
                  "type": "Box"
                }
              ]
            },
            {
              "name": "Paper Napkins",
              "code": "paper_napkins",
              "defaultCatalog": "Col",
              "locations": [
                {
                  "name": "Storage Box 1",
                  "type": "Box"
                }
              ]
            }
          ],
          "countries": [
            {
              "name": "United Kingdom of Great Britain & Northern Ireland",
              "code": "GB",
              "displayName": "Great Britain"
            }
          ],
          "denominations": [
            {
              "countryName": "United Kingdom of Great Britain & Northern Ireland",
              "names": ["pounds", "£ - British pound sterling"],
              "symbol": "£",
              "displayName": "pound",
              "isSymbolPrefix": true,
              "baseMultiplier": 240.0
            },
            {
              "countryName": "United Kingdom of Great Britain & Northern Ireland",
              "names": ["d - British penny (old)"],
              "symbol": "d",
              "displayName": "pence",
              "isSymbolPrefix": false,
              "baseMultiplier": 1.0
            },
            {
              "countryName": "United Kingdom of Great Britain & Northern Ireland",
              "names": ["p - British penny"],
              "symbol": "p",
              "displayName": "pence",
              "isSymbolPrefix": false,
              "baseMultiplier": 1.0
            },
            {
              "countryName": "United Kingdom of Great Britain & Northern Ireland",
              "names": ["s - British shilling"],
              "symbol": "s",
              "displayName": "shilling",
              "isSymbolPrefix": false,
              "baseMultiplier": 12.0
            }
          ],
          "locations": [],
          "publishers": {},
          "catalogAliases": {}
        }
        """.trimIndent()

    val FACTORY_REFERENCE_DATA: Map<String, String> =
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

    private val json = Json { ignoreUnknownKeys = true }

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

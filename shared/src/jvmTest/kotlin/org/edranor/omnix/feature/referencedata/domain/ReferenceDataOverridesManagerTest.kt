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

import kotlinx.serialization.json.jsonObject
import org.junit.After
import org.junit.Before
import org.junit.Test
import java.io.File
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ReferenceDataOverridesManagerTest {
    private lateinit var tempDir: File
    private lateinit var manager: ReferenceDataOverridesManager

    @Before
    fun setup() {
        tempDir = java.nio.file.Files.createTempDirectory("ref_data_test").toFile()
        manager = ReferenceDataOverridesManager()
    }

    @After
    fun tearDown() {
        tempDir.deleteRecursively()
    }

    @Test
    fun testGetOverrides_missingFileReturnsDefault() {
        val overrides = manager.getOverrides("non_existent.json", tempDir.absolutePath)
        assertEquals(ReferenceDataOverrides(), overrides)
        assertTrue(overrides.categories.isEmpty())
        assertTrue(overrides.countries.isEmpty())
    }

    @Test
    fun testGetOverrides_malformedJsonReturnsDefault() {
        val file = File(tempDir, "broken.json")
        file.writeText("invalid json content {{{")

        val overrides = manager.getOverrides("broken.json", tempDir.absolutePath)
        assertEquals(ReferenceDataOverrides(), overrides)
    }

    @Test
    fun testSaveAndGetOverrides_roundtrip() {
        val original =
            ReferenceDataOverrides(
                globalDefaultCatalog = "SG",
                categories = listOf(CategorySeed(name = "Stamps", code = "stamps", defaultCatalog = "SG")),
                countries = listOf(CountrySeed(name = "France", code = "FR", displayName = "FRA")),
                locations =
                    listOf(
                        LocationSeed(name = "Box 1", type = "Box"),
                        LocationSeed(name = "Album 1", type = "Album"),
                    ),
                publishers = listOf(PublisherSeed("SG", "Stanley Gibbons", isPricingCatalog = true)),
                catalogAliases = mapOf("Scott" to "SC"),
            )

        val success = manager.saveOverrides(original, "test_overrides.json", tempDir.absolutePath)
        assertTrue(success)

        val loaded = manager.getOverrides("test_overrides.json", tempDir.absolutePath)
        assertEquals("SG", loaded.globalDefaultCatalog)
        assertEquals(1, loaded.categories.size)
        assertEquals("Stamps", loaded.categories[0].name)
        assertEquals(1, loaded.countries.size)
        assertEquals("France", loaded.countries[0].name)
        assertEquals(2, loaded.locations.size)
        assertEquals("Box 1", loaded.locations[0].name)
        assertEquals("Box", loaded.locations[0].type)
        assertEquals("Album 1", loaded.locations[1].name)
        assertEquals("Album", loaded.locations[1].type)
        val loadedPub = loaded.publishers.find { it.code == "SG" }
        kotlin.test.assertNotNull(loadedPub)
        assertEquals("Stanley Gibbons", loadedPub.name)
        assertTrue(loadedPub.isPricingCatalog)
        assertEquals("SC", loaded.catalogAliases["Scott"])
    }

    @Test
    fun testGetOverrides_builtInStampsIncludesDefaultLocations() {
        val loaded = manager.getOverrides("stamps_reference_data.json", tempDir.absolutePath)
        assertTrue(loaded.locations.isNotEmpty())
        assertTrue(loaded.locations.any { it.name == "Stamp Album 1" && it.type == "Album" })
        assertTrue(loaded.locations.any { it.name == "Box 1" && it.type == "Box" })
    }

    @Test
    fun testGetOverrides_builtInCoinsIncludesDefaultLocations() {
        val loaded = manager.getOverrides("coins_reference_data.json", tempDir.absolutePath)
        assertTrue(loaded.locations.isNotEmpty())
        assertTrue(loaded.locations.any { it.name == "Coin Album 1" && it.type == "Album" })
    }

    @Test
    fun testGetOverrides_builtInBanknotesIncludesDefaultLocations() {
        val loaded = manager.getOverrides("banknotes_reference_data.json", tempDir.absolutePath)
        assertTrue(loaded.locations.isNotEmpty())
        assertTrue(loaded.locations.any { it.name == "Banknote Album 1" && it.type == "Album" })
    }

    @Test
    fun testGetOverrides_builtInGenericReferenceDataIncludesDefaultLocations() {
        val loaded = manager.getOverrides("reference_data.json", tempDir.absolutePath)
        assertTrue(loaded.locations.isNotEmpty())
        assertTrue(loaded.locations.any { it.name == "Main Box" })
    }

    @Test
    fun testGetOverrides_variousKeyFormatsResolveProperly() {
        val fromShortKey = manager.getOverrides("stamps", tempDir.absolutePath)
        assertTrue(fromShortKey.locations.isNotEmpty())

        val fromJsonSuffix = manager.getOverrides("stamps.json", tempDir.absolutePath)
        assertTrue(fromJsonSuffix.locations.isNotEmpty())

        val fromGenericShortKey = manager.getOverrides("reference_data", tempDir.absolutePath)
        assertTrue(fromGenericShortKey.locations.isNotEmpty())
    }

    @Test
    fun testGetOverrides_builtInColnectReferenceDataIncludesDisplayName() {
        val loaded = manager.getOverrides("colnect_reference_data.json", tempDir.absolutePath)
        val uk = loaded.countries.find { it.code == "GB" }
        kotlin.test.assertNotNull(uk)
        assertEquals("United Kingdom of Great Britain & Northern Ireland", uk.name)
        assertEquals("Great Britain", uk.displayName)
        assertEquals("Great Britain", uk.effectiveDisplayName)
    }

    @Test
    fun testColnectBlueprintFile_validStructureWithoutTopLevelLocations() {
        val blueprintFile =
            File("src/commonMain/composeResources/files/reference_data/colnect_reference_data.json").takeIf { it.exists() }
                ?: File("shared/src/commonMain/composeResources/files/reference_data/colnect_reference_data.json").takeIf { it.exists() }
                ?: File("../shared/src/commonMain/composeResources/files/reference_data/colnect_reference_data.json").takeIf { it.exists() }
                ?: File("../../shared/src/commonMain/composeResources/files/reference_data/colnect_reference_data.json")
        assertTrue(blueprintFile.exists(), "colnect_reference_data.json must exist in composeResources")

        val rawContent = blueprintFile.readText()
        val json = kotlinx.serialization.json.Json { ignoreUnknownKeys = true }

        // Top-level locations must be completely omitted from the raw JSON object
        val rawJsonObject = json.parseToJsonElement(rawContent).jsonObject
        assertFalse(
            rawJsonObject.containsKey("locations"),
            "Top-level 'locations' key must be omitted from colnect_reference_data.json because locations are populated within categories",
        )

        // Verify deserialization into ReferenceDataOverrides
        val overrides = json.decodeFromString<ReferenceDataOverrides>(rawContent)
        assertTrue(overrides.locations.isEmpty(), "Top-level locations must deserialize as empty list")

        // Also verify loading via ReferenceDataOverridesManager
        val loadedViaManager = manager.getOverrides(blueprintFile.name, blueprintFile.parentFile.absolutePath)
        assertTrue(loadedViaManager.locations.isEmpty(), "Manager-loaded overrides must have empty top-level locations")

        // Verify categories contain populated locations
        val coinsCategory = overrides.categories.find { it.code == "coins" }
        kotlin.test.assertNotNull(coinsCategory)
        assertTrue(coinsCategory.locations.isNotEmpty(), "Coins category should have locations")

        val stampsCategory = overrides.categories.find { it.code == "stamps" }
        kotlin.test.assertNotNull(stampsCategory)
        assertTrue(stampsCategory.locations.isNotEmpty(), "Stamps category should have locations")

        val banknotesCategory = overrides.categories.find { it.code == "banknotes" }
        kotlin.test.assertNotNull(banknotesCategory)
        assertTrue(banknotesCategory.locations.isNotEmpty(), "Banknotes category should have locations")

        val paperNapkinsCategory = overrides.categories.find { it.code == "paper_napkins" }
        kotlin.test.assertNotNull(paperNapkinsCategory)
        assertTrue(paperNapkinsCategory.locations.isNotEmpty(), "Paper napkins category should have locations")

        // Verify publishers and catalog aliases are populated
        assertTrue(overrides.publishers.isNotEmpty(), "Publishers should be populated in colnect_reference_data.json")
        assertEquals(14, overrides.publishers.size)
        val col = overrides.publishers.find { it.code == "Col" }
        kotlin.test.assertNotNull(col)
        assertEquals("Colnect", col.name)
        assertFalse(col.isPricingCatalog)

        val sg = overrides.publishers.find { it.code == "Sg" }
        kotlin.test.assertNotNull(sg)
        assertEquals("Stanley Gibbons", sg.name)
        assertTrue(sg.isPricingCatalog)

        val sn = overrides.publishers.find { it.code == "Sn" }
        kotlin.test.assertNotNull(sn)
        assertEquals("Scott", sn.name)
        assertTrue(sn.isPricingCatalog)

        assertEquals("Michel", overrides.publishers.find { it.code == "Mi" }?.name)
        assertEquals("Yvert et Tellier", overrides.publishers.find { it.code == "Yt" }?.name)
        assertEquals("World Coin Catalog", overrides.publishers.find { it.code == "WCC" }?.name)
        assertEquals("World Paper Money", overrides.publishers.find { it.code == "Wor" }?.name)
        assertEquals("Krause-Mishler", overrides.publishers.find { it.code == "KM" }?.name)
        assertEquals("Pick", overrides.publishers.find { it.code == "P" }?.name)
        assertEquals("Banknote Book", overrides.publishers.find { it.code == "BN" }?.name)
        assertEquals("Unificato", overrides.publishers.find { it.code == "Un" }?.name)
        assertEquals("Sassone", overrides.publishers.find { it.code == "Scc" }?.name)
        assertEquals("AFA", overrides.publishers.find { it.code == "Afa" }?.name)
        assertEquals("Zumstein", overrides.publishers.find { it.code == "Zum" }?.name)

        assertTrue(overrides.catalogAliases.isNotEmpty(), "Catalog aliases should be populated in colnect_reference_data.json")
        assertEquals(9, overrides.catalogAliases.size)
        assertEquals("Col", overrides.catalogAliases["Colnect Codes"])
        assertEquals("Col", overrides.catalogAliases["Colnect Code"])
        assertEquals("Sg", overrides.catalogAliases["SG"])
        assertEquals("Sg", overrides.catalogAliases["Stanley Gibbons"])
        assertEquals("Sn", overrides.catalogAliases["Scott"])
        assertEquals("Mi", overrides.catalogAliases["Michel"])
        assertEquals("Yt", overrides.catalogAliases["Yvert"])
        assertEquals("KM", overrides.catalogAliases["Krause"])
        assertEquals("P", overrides.catalogAliases["Pick"])

        assertTrue(overrides.currencies.isNotEmpty(), "Currencies should be populated in colnect_reference_data.json")
        val gbp = overrides.currencies.find { it.code == "GBP" }
        kotlin.test.assertNotNull(gbp)
        assertTrue(gbp.isBase)
        assertEquals(1.0, gbp.rateToBase)

        val usd = overrides.currencies.find { it.code == "USD" }
        kotlin.test.assertNotNull(usd)
        kotlin.test.assertFalse(usd.isBase)

        val eur = overrides.currencies.find { it.code == "EUR" }
        kotlin.test.assertNotNull(eur)
        assertEquals("Euro", eur.name)
    }

    @Test
    fun testDeserializeLegacyPublisherMap() {
        val legacyJson =
            """
            {
              "publishers": {
                "Col": "Colnect",
                "SG": "Stanley Gibbons"
              }
            }
            """.trimIndent()
        val json = kotlinx.serialization.json.Json { ignoreUnknownKeys = true }
        val overrides = json.decodeFromString<ReferenceDataOverrides>(legacyJson)

        assertEquals(2, overrides.publishers.size)
        val col = overrides.publishers.find { it.code == "Col" }
        kotlin.test.assertNotNull(col)
        assertEquals("Colnect", col.name)
        assertFalse(col.isPricingCatalog)

        val sg = overrides.publishers.find { it.code == "SG" }
        kotlin.test.assertNotNull(sg)
        assertEquals("Stanley Gibbons", sg.name)
        assertTrue(sg.isPricingCatalog)
    }

    @Test
    fun testDeserializeObjectMapPublishers() {
        val mapOfObjectsJson =
            """
            {
              "publishers": {
                "Col": { "name": "Colnect Custom", "isPricingCatalog": false },
                "SG": { "name": "Stanley Gibbons Custom", "isPricingCatalog": true }
              }
            }
            """.trimIndent()
        val json = kotlinx.serialization.json.Json { ignoreUnknownKeys = true }
        val overrides = json.decodeFromString<ReferenceDataOverrides>(mapOfObjectsJson)

        assertEquals(2, overrides.publishers.size)
        val col = overrides.publishers.find { it.code == "Col" }
        kotlin.test.assertNotNull(col)
        assertEquals("Colnect Custom", col.name)
        assertFalse(col.isPricingCatalog)

        val sg = overrides.publishers.find { it.code == "SG" }
        kotlin.test.assertNotNull(sg)
        assertEquals("Stanley Gibbons Custom", sg.name)
        assertTrue(sg.isPricingCatalog)
    }

    @Test
    fun testExternalOverrideFallsBackToDefaultCurrenciesWhenEmpty() {
        val tempDir = kotlin.io.path.createTempDirectory("refdata_fallback_test").toFile()
        try {
            val legacyJson =
                """
                {
                  "publishers": [
                    { "code": "Col", "name": "Colnect", "isPricingCatalog": false }
                  ]
                }
                """.trimIndent()
            java.io.File(tempDir, "colnect_reference_data.json").writeText(legacyJson)

            val loadedColnect = manager.getOverrides("colnect_reference_data.json", tempDir.absolutePath)
            assertEquals(1, loadedColnect.publishers.size)
            assertEquals("Col", loadedColnect.publishers.first().code)
            assertTrue(loadedColnect.currencies.isNotEmpty(), "Currencies should fall back to default blueprint")
            kotlin.test.assertNotNull(loadedColnect.currencies.find { it.code == "GBP" })
            assertTrue(loadedColnect.countryGroups.isNotEmpty(), "Country groups should fall back to default blueprint")
            kotlin.test.assertNotNull(loadedColnect.countryGroups.find { it.id == "group_commonwealth" })
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun testReferenceDataIncludesDefaultCountryGroups() {
        val loaded = manager.getOverrides("reference_data.json")
        assertTrue(loaded.countryGroups.isNotEmpty(), "reference_data.json must define default country groups")
        assertEquals(5, loaded.countryGroups.size)

        val cw = loaded.countryGroups.find { it.id == "group_commonwealth" }
        kotlin.test.assertNotNull(cw)
        assertEquals("British Commonwealth & Empire", cw.name)
        assertEquals("COMMONWEALTH", cw.code)
        assertTrue(cw.countries.contains("Great Britain"))
        assertTrue(cw.countries.contains("Bermuda"))

        val colnect = manager.getOverrides("colnect_reference_data.json")
        assertTrue(colnect.countryGroups.isNotEmpty(), "colnect_reference_data.json must have country groups")
        kotlin.test.assertNotNull(colnect.countryGroups.find { it.id == "group_scandinavia" })
    }
}

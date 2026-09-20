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

import org.junit.After
import org.junit.Before
import org.junit.Test
import java.io.File
import kotlin.test.assertEquals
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
                countries = listOf(CountrySeed(name = "France", code = "FR", shortName = "FRA")),
                locations =
                    listOf(
                        LocationSeed(name = "Box 1", type = "Box"),
                        LocationSeed(name = "Album 1", type = "Album"),
                    ),
                publishers = mapOf("SG" to "Stanley Gibbons"),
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
        assertEquals("Stanley Gibbons", loaded.publishers["SG"])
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
}

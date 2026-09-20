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
import org.edranor.omnix.core.utils.ExternalToolsLauncher
import org.edranor.omnix.feature.catalog.domain.repository.PublishersRepository
import org.edranor.omnix.feature.inventory.domain.repository.InventoryRepository
import org.edranor.omnix.feature.referencedata.domain.repository.CategoriesRepository
import org.edranor.omnix.feature.referencedata.domain.repository.CountriesRepository

/**
 * Service for importing, seeding, and syncing reference data (locations, categories, countries, denominations)
 * from reference data override files or factory defaults into the database.
 *
 * @param categoriesRepository Optional categories repository.
 * @param countriesRepository Optional countries repository.
 * @param publishersRepository Optional publishers repository.
 * @param inventoryRepository Optional inventory repository.
 */
class ReferenceDataImporter(
    private val categoriesRepository: CategoriesRepository? = null,
    private val countriesRepository: CountriesRepository? = null,
    private val publishersRepository: PublishersRepository? = null,
    private val inventoryRepository: InventoryRepository? = null,
) {
    private val overridesManager = ReferenceDataOverridesManager()
    private val jsonParser = Json { ignoreUnknownKeys = true }

    /**
     * Seeds starter locations into the database from reference data files or defaults.
     *
     * @param filename Specific override file to seed from, or null to seed from all available files.
     * @param customPath Optional custom blueprints directory.
     * @param category Optional category name or code to filter seeded locations.
     * @return Number of new locations inserted.
     */
    suspend fun seedLocations(
        filename: String? = null,
        customPath: String? = null,
        category: String? = null,
    ): Int {
        val overridesList =
            if (filename != null) {
                listOf(overridesManager.getOverrides(filename, customPath))
            } else {
                val blueprintsDir =
                    if (customPath.isNullOrBlank()) {
                        ExternalToolsLauncher().getLayoutsDir()
                    } else {
                        customPath
                    }
                val files =
                    ExternalToolsLauncher().listJsonFiles(blueprintsDir).filter {
                        it.endsWith("_reference_data.json")
                    }
                val fileOverrides = files.map { overridesManager.getOverrides(it, customPath) }
                val colnectOverrides = overridesManager.getOverrides("colnect_reference_data.json", customPath)
                listOf(colnectOverrides) + fileOverrides
            }

        var seededCount = 0
        val allLocationSeeds =
            overridesList
                .flatMap { overrides ->
                    val catLocations =
                        if (category != null) {
                            overrides.categories
                                .filter { it.code.equals(category, ignoreCase = true) || it.name.equals(category, ignoreCase = true) }
                                .flatMap { cat ->
                                    val catId = cat.code ?: cat.name.lowercase()
                                    cat.locations.map { loc -> loc.copy(categoryId = loc.categoryId ?: catId) }
                                }
                        } else {
                            overrides.categories.flatMap { cat ->
                                val catId = cat.code ?: cat.name.lowercase()
                                cat.locations.map { loc -> loc.copy(categoryId = loc.categoryId ?: catId) }
                            }
                        }
                    overrides.locations + catLocations
                }
                .filter { it.name.isNotBlank() }
                .distinctBy { (it.categoryId ?: "") + ":" + it.name.trim() }

        if (inventoryRepository != null) {
            seededCount =
                allLocationSeeds.count { seed ->
                    inventoryRepository.getLocationByNameAndCategory(seed.name.trim(), seed.categoryId) == null
                }
            inventoryRepository.seedLocations(allLocationSeeds)
        }
        return seededCount
    }

    /**
     * Imports reference data overrides (locations, publishers, categories, countries, denominations)
     * into the database.
     *
     * @param overrides The reference data overrides model to import.
     */
    suspend fun importReferenceData(overrides: ReferenceDataOverrides) {
        // Seed locations
        val validLocations =
            (
                overrides.locations +
                    overrides.categories.flatMap { cat ->
                        val catId = cat.code ?: cat.name.lowercase()
                        cat.locations.map { loc -> loc.copy(categoryId = loc.categoryId ?: catId) }
                    }
            )
                .filter { it.name.isNotBlank() }
                .distinctBy { (it.categoryId ?: "") + ":" + it.name.trim() }
        if (inventoryRepository != null) {
            inventoryRepository.seedLocations(validLocations)
        }

        // Seed publishers
        overrides.publishers.forEach { (code, name) ->
            publishersRepository?.getOrCreatePublisher(code, name)
        }

        // Seed categories
        overrides.categories.forEach { cat ->
            categoriesRepository?.ensureCategoryExists(cat.code ?: cat.name.lowercase(), cat.name, cat.defaultCatalog)
        }

        // Seed countries & denominations
        overrides.countries.forEach { country ->
            countriesRepository?.getOrCreateCountry(country.name, country.code, country.effectiveDisplayName)
        }
        overrides.denominations.forEach { denom ->
            val country = countriesRepository?.getCountryByName(denom.countryName)
            if (country != null) {
                countriesRepository?.getOrCreateDenomination(
                    country.id,
                    denom.names.firstOrNull() ?: denom.countryName,
                    denom.symbol,
                )
            }
        }
    }

    /**
     * Parses and imports reference data from a raw JSON string.
     *
     * @param jsonContent Raw JSON content conforming to [ReferenceDataOverrides].
     */
    suspend fun importReferenceDataJson(jsonContent: String) {
        val overrides = jsonParser.decodeFromString<ReferenceDataOverrides>(jsonContent)
        importReferenceData(overrides)
    }
}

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

package org.edranor.omnix.feature.reports.domain

import org.edranor.omnix.feature.catalog.domain.CatalogSectionModel
import org.edranor.omnix.feature.catalog.domain.CollectibleSetModel
import org.edranor.omnix.feature.referencedata.domain.CountryModel
import kotlin.test.Test
import kotlin.test.assertEquals

class PageCandidateSetsResolverTest {
    private val ukCountry =
        CountryModel(
            id = "c_uk",
            name = "United Kingdom of Great Britain & Northern Ireland",
            displayName = "Great Britain",
            code = "GB",
        )

    private val kgviSection =
        CatalogSectionModel(
            id = "sec_kgvi",
            categoryId = "cat_stamps",
            countryId = "c_uk",
            name = "King George VI",
            displayName = "King George VI",
            startYear = 1936,
            endYear = 1952,
        )

    private val kgviDefinitivesSubSection =
        CatalogSectionModel(
            id = "sec_kgvi_def",
            categoryId = "cat_stamps",
            countryId = "c_uk",
            name = "Definitives",
            displayName = "KGVI Definitives",
            parentSectionId = "sec_kgvi",
            startYear = 1937,
            endYear = 1951,
        )

    private val qeiiSection =
        CatalogSectionModel(
            id = "sec_qeii",
            categoryId = "cat_stamps",
            countryId = "c_uk",
            name = "Queen Elizabeth II",
            displayName = "Queen Elizabeth II",
            startYear = 1952,
            endYear = 2022,
        )

    private val kgviDefinitivesSet =
        CollectibleSetModel(
            id = "set_kgvi_def",
            categoryId = "cat_stamps",
            countryId = "c_uk",
            countryName = "United Kingdom of Great Britain & Northern Ireland",
            countryDisplayName = "Great Britain",
            // In Colnect imports, sectionId is often null
            sectionId = null,
            name = "King George VI - Definitives",
            startYear = 1937,
            endYear = 1951,
        )

    private val qeiiCoronationSet =
        CollectibleSetModel(
            id = "set_qeii_coronation",
            categoryId = "cat_stamps",
            countryId = "c_uk",
            countryName = "United Kingdom of Great Britain & Northern Ireland",
            countryDisplayName = "Great Britain",
            sectionId = "sec_qeii",
            name = "1953 Coronation",
            startYear = 1953,
            endYear = 1953,
        )

    private val franceSet =
        CollectibleSetModel(
            id = "set_france_ceres",
            categoryId = "cat_stamps",
            countryId = "c_fr",
            countryName = "France",
            name = "Ceres Issue",
            startYear = 1849,
            endYear = 1850,
        )

    @Test
    fun testResolveCandidateSets_matchesBySectionNameInSetName_whenSetSectionIdIsNull() {
        val result =
            PageCandidateSetsResolver.resolveCandidateSets(
                collectibleSets = listOf(kgviDefinitivesSet, qeiiCoronationSet, franceSet),
                countryId = "c_uk",
                sectionId = "sec_kgvi",
                catalogSections = listOf(kgviSection, qeiiSection),
                countries = listOf(ukCountry),
            )

        assertEquals(1, result.size)
        assertEquals("King George VI - Definitives", result[0].name)
    }

    @Test
    fun testResolveCandidateSets_matchesCountryNameAlias_whenSetCountryIdIsNull() {
        val setWithNullCountryId =
            kgviDefinitivesSet.copy(
                countryId = null,
                countryName = "Great Britain",
            )

        val result =
            PageCandidateSetsResolver.resolveCandidateSets(
                collectibleSets = listOf(setWithNullCountryId, franceSet),
                countryId = "c_uk",
                sectionId = "sec_kgvi",
                catalogSections = listOf(kgviSection),
                countries = listOf(ukCountry),
            )

        assertEquals(1, result.size)
        assertEquals("King George VI - Definitives", result[0].name)
    }

    @Test
    fun testResolveCandidateSets_matchesChildSubSection() {
        val setWithChildSection =
            kgviDefinitivesSet.copy(
                name = "1937 Dark Colours",
                sectionId = "sec_kgvi_def",
            )

        val result =
            PageCandidateSetsResolver.resolveCandidateSets(
                collectibleSets = listOf(setWithChildSection, qeiiCoronationSet),
                countryId = "c_uk",
                sectionId = "sec_kgvi",
                catalogSections = listOf(kgviSection, kgviDefinitivesSubSection, qeiiSection),
                countries = listOf(ukCountry),
            )

        assertEquals(1, result.size)
        assertEquals("1937 Dark Colours", result[0].name)
    }

    @Test
    fun testResolveCandidateSets_matchesTemporalYearRange() {
        val setYearOnly =
            CollectibleSetModel(
                id = "set_year_only",
                categoryId = "cat_stamps",
                countryId = "c_uk",
                countryName = "United Kingdom of Great Britain & Northern Ireland",
                sectionId = null,
                name = "Special Issue 1940",
                startYear = 1940,
            )

        val result =
            PageCandidateSetsResolver.resolveCandidateSets(
                collectibleSets = listOf(setYearOnly, qeiiCoronationSet),
                countryId = "c_uk",
                sectionId = "sec_kgvi",
                catalogSections = listOf(kgviSection, qeiiSection),
                countries = listOf(ukCountry),
            )

        assertEquals(1, result.size)
        assertEquals("Special Issue 1940", result[0].name)
    }

    @Test
    fun testResolveCandidateSets_unscopedReturnsAllSorted() {
        val result =
            PageCandidateSetsResolver.resolveCandidateSets(
                collectibleSets = listOf(qeiiCoronationSet, kgviDefinitivesSet, franceSet),
                countryId = null,
                sectionId = null,
                catalogSections = emptyList(),
                countries = emptyList(),
            )

        assertEquals(3, result.size)
        assertEquals("1953 Coronation", result[0].name)
        assertEquals("Ceres Issue", result[1].name)
        assertEquals("King George VI - Definitives", result[2].name)
    }
}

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

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class SectionResolutionEngineTest {
    private val engine = SectionResolutionEngine()

    private val victorian =
        CatalogSectionModel(
            id = "sec_vic",
            categoryId = "cat_stamps",
            countryId = "co_gb",
            name = "Victorian Era",
            code = "VIC",
            startYear = 1837L,
            endYear = 1901L,
            sortOrder = 1L,
        )

    private val edwardian =
        CatalogSectionModel(
            id = "sec_edw",
            categoryId = "cat_stamps",
            countryId = "co_gb",
            name = "Edward VII",
            code = "EDW",
            startYear = 1901L,
            endYear = 1910L,
            sortOrder = 2L,
        )

    private val georgeV =
        CatalogSectionModel(
            id = "sec_kgv",
            categoryId = "cat_stamps",
            countryId = "co_gb",
            name = "King George V",
            code = "KGV",
            startYear = 1910L,
            endYear = 1936L,
            sortOrder = 3L,
        )

    private val elizabethII =
        CatalogSectionModel(
            id = "sec_qeii",
            categoryId = "cat_stamps",
            countryId = "co_gb",
            name = "Queen Elizabeth II",
            code = "QEII",
            startYear = 1952L,
            endYear = null,
            sortOrder = 5L,
        )

    private val thematicAirmail =
        CatalogSectionModel(
            id = "sec_airmail",
            categoryId = "cat_stamps",
            countryId = "co_gb",
            name = "Airmail Special Issues",
            code = "AIR",
            startYear = null,
            endYear = null,
            sortOrder = 10L,
            sectionType = "THEMATIC",
        )

    private val sections = listOf(victorian, edwardian, georgeV, elizabethII, thematicAirmail)

    @Test
    fun testResolveByExplicitSectionId() {
        // Year would otherwise match Victorian, but explicit sectionId points to Edwardian
        val set =
            CollectibleSetModel(
                id = "set_1",
                categoryId = "cat_stamps",
                countryId = "co_gb",
                sectionId = "sec_edw",
                name = "Special Coronation",
                startYear = 1840L,
            )

        val resolved = engine.resolveSectionForSet(set, sections)
        assertNotNull(resolved)
        assertEquals("sec_edw", resolved.id)
        assertEquals("Edward VII", resolved.name)
    }

    @Test
    fun testResolveByExplicitSectionIdTakesPrecedenceOverDateRange() {
        // Matches QEII range, but explicit sectionId points to Airmail
        val set =
            CollectibleSetModel(
                id = "set_1",
                categoryId = "cat_stamps",
                countryId = "co_gb",
                sectionId = "sec_airmail",
                name = "1960 Airmail Stamps",
                startYear = 1960L,
            )

        val resolved = engine.resolveSectionForSet(set, sections)
        assertNotNull(resolved)
        assertEquals("sec_airmail", resolved.id)
    }

    @Test
    fun testResolveByExplicitSectionIdNotFoundReturnsNull() {
        val set =
            CollectibleSetModel(
                id = "set_unknown",
                categoryId = "cat_stamps",
                countryId = "co_gb",
                sectionId = "sec_non_existent",
                name = "Unknown Section Set",
                startYear = 1850L,
            )

        val resolved = engine.resolveSectionForSet(set, sections)
        assertNull(resolved, "Should return null if explicitly specified sectionId does not exist")
    }

    @Test
    fun testResolveByStartYearExactBoundary() {
        val setStart =
            CollectibleSetModel(
                id = "set_start",
                categoryId = "cat_stamps",
                countryId = "co_gb",
                name = "1837 Accession",
                startYear = 1837L,
            )
        val resolvedStart = engine.resolveSectionForSet(setStart, sections)
        assertNotNull(resolvedStart)
        assertEquals("sec_vic", resolvedStart.id)

        val setMid =
            CollectibleSetModel(
                id = "set_mid",
                categoryId = "cat_stamps",
                countryId = "co_gb",
                name = "1924 Wembley",
                startYear = 1924L,
            )
        val resolvedMid = engine.resolveSectionForSet(setMid, sections)
        assertNotNull(resolvedMid)
        assertEquals("sec_kgv", resolvedMid.id)
    }

    @Test
    fun testResolveByStartYearOpenEndedRange() {
        val setLate =
            CollectibleSetModel(
                id = "set_late",
                categoryId = "cat_stamps",
                countryId = "co_gb",
                name = "2020 Lunar New Year",
                startYear = 2020L,
            )
        val resolved = engine.resolveSectionForSet(setLate, sections)
        assertNotNull(resolved)
        assertEquals("sec_qeii", resolved.id)
    }

    @Test
    fun testResolveYearOutsideAllSectionsReturnsNull() {
        val setAncient =
            CollectibleSetModel(
                id = "set_old",
                categoryId = "cat_stamps",
                countryId = "co_gb",
                name = "1700 Pre-stamp",
                startYear = 1700L,
            )
        val resolved = engine.resolveSectionForSet(setAncient, sections)
        assertNull(resolved)
    }

    @Test
    fun testResolveWithNullStartYearAndNullSectionIdReturnsNull() {
        val setUndated =
            CollectibleSetModel(
                id = "set_undated",
                categoryId = "cat_stamps",
                countryId = "co_gb",
                name = "Undated Commemorative",
                startYear = null,
            )
        val resolved = engine.resolveSectionForSet(setUndated, sections)
        assertNull(resolved)
    }

    @Test
    fun testResolveWithEmptySectionsListReturnsNull() {
        val set =
            CollectibleSetModel(
                id = "set_1",
                categoryId = "cat_stamps",
                countryId = "co_gb",
                startYear = 1920L,
                name = "Set 1",
            )
        val resolved = engine.resolveSectionForSet(set, emptyList())
        assertNull(resolved)
    }

    @Test
    fun testGroupSetsBySection() {
        val set1 =
            CollectibleSetModel(
                id = "s1",
                categoryId = "cat_stamps",
                startYear = 1840L,
                name = "Penny Black Set",
            )
        val set2 =
            CollectibleSetModel(
                id = "s2",
                categoryId = "cat_stamps",
                startYear = 1924L,
                name = "Wembley Set",
            )
        val set3 =
            CollectibleSetModel(
                id = "s3",
                categoryId = "cat_stamps",
                startYear = 1970L,
                name = "Machin Definitives",
            )
        val set4 =
            CollectibleSetModel(
                id = "s4",
                categoryId = "cat_stamps",
                sectionId = "sec_airmail",
                name = "Airmail Set",
            )
        val setUngrouped =
            CollectibleSetModel(
                id = "s5",
                categoryId = "cat_stamps",
                name = "Ungrouped",
            )

        val grouped = engine.groupSetsBySection(listOf(set1, set2, set3, set4, setUngrouped), sections)

        assertEquals(listOf(set1), grouped[victorian])
        assertEquals(listOf(set2), grouped[georgeV])
        assertEquals(listOf(set3), grouped[elizabethII])
        assertEquals(listOf(set4), grouped[thematicAirmail])
        assertEquals(listOf(setUngrouped), grouped[null])
    }

    @Test
    fun testResolveDoesNotMatchSectionFromDifferentCountry() {
        val usSet =
            CollectibleSetModel(
                id = "set_us_1",
                categoryId = "cat_stamps",
                countryId = "co_us",
                name = "1924 US Commemorative",
                startYear = 1924L,
            )
        // Candidate sections are GB sections
        val resolved = engine.resolveSectionForSet(usSet, sections)
        assertNull(resolved, "US set should not auto-match Great Britain section")
    }

    @Test
    fun testResolveDoesNotMatchSectionFromDifferentCategory() {
        val coinSet =
            CollectibleSetModel(
                id = "set_coin_1",
                categoryId = "cat_coins",
                countryId = "co_gb",
                name = "1924 Wembley Coin Specimen",
                startYear = 1924L,
            )
        // Candidate sections are stamps sections (cat_stamps)
        val resolved = engine.resolveSectionForSet(coinSet, sections)
        assertNull(resolved, "Coins set should not auto-match Stamps section")
    }

    @Test
    fun testResolveDoesNotAutoMatchNonTemporalSection() {
        val thematicDated =
            CatalogSectionModel(
                id = "sec_thematic_dated",
                categoryId = "cat_stamps",
                countryId = "co_gb",
                name = "1920s Aviation Heritage",
                startYear = 1920L,
                endYear = 1930L,
                sortOrder = 1L,
                sectionType = CatalogSectionModel.TYPE_THEMATIC,
            )
        val regularSet =
            CollectibleSetModel(
                id = "set_standard",
                categoryId = "cat_stamps",
                countryId = "co_gb",
                name = "1924 Regular Issue",
                startYear = 1924L,
            )
        // thematicDated has lower sortOrder, but georgeV is TEMPORAL
        val resolved = engine.resolveSectionForSet(regularSet, listOf(thematicDated, georgeV))
        assertEquals("sec_kgv", resolved?.id, "Should resolve to TEMPORAL section and ignore THEMATIC section for auto-grouping")
    }

    @Test
    fun testResolveBcOrNegativeYears() {
        val romanRepublic =
            CatalogSectionModel(
                id = "sec_roman_rep",
                categoryId = "cat_coins",
                countryId = "co_rome",
                name = "Roman Republic",
                startYear = -509L,
                endYear = -27L,
            )
        val romanEmpire =
            CatalogSectionModel(
                id = "sec_roman_emp",
                categoryId = "cat_coins",
                countryId = "co_rome",
                name = "Roman Empire",
                startYear = -27L,
                endYear = 476L,
            )
        val coinSetBc =
            CollectibleSetModel(
                id = "set_denarius_caesar",
                categoryId = "cat_coins",
                countryId = "co_rome",
                name = "Denarii of Julius Caesar",
                startYear = -44L,
            )
        val resolved = engine.resolveSectionForSet(coinSetBc, listOf(romanRepublic, romanEmpire))
        assertNotNull(resolved)
        assertEquals("sec_roman_rep", resolved.id)
    }

    @Test
    fun testResolveInvertedYearRangeDoesNotMatch() {
        val brokenSection =
            CatalogSectionModel(
                id = "sec_broken",
                categoryId = "cat_stamps",
                countryId = "co_gb",
                name = "Inverted Years",
                startYear = 1950L,
                endYear = 1940L,
            )
        val set =
            CollectibleSetModel(
                id = "set_1945",
                categoryId = "cat_stamps",
                countryId = "co_gb",
                name = "1945 Set",
                startYear = 1945L,
            )
        val resolved = engine.resolveSectionForSet(set, listOf(brokenSection))
        assertNull(resolved, "Section with startYear > endYear should never match")
    }

    @Test
    fun testResolveSectionWithAppliesToAllCountries() {
        val classicEra =
            CatalogSectionModel(
                id = "sec_classic_era",
                categoryId = "cat_stamps",
                countryId = null,
                name = "Classic Philatelic Era",
                startYear = 1840L,
                endYear = 1900L,
                appliesToAllCountries = true,
            )

        val frenchSet =
            CollectibleSetModel(
                id = "set_fr_1",
                categoryId = "cat_stamps",
                countryId = "co_france",
                name = "Ceres Issue",
                startYear = 1849L,
            )

        val resolved = engine.resolveSectionForSet(frenchSet, listOf(classicEra))
        assertNotNull(resolved)
        assertEquals("sec_classic_era", resolved.id)
    }

    @Test
    fun testResolveSectionWithMultipleCountryIds() {
        val kingGeorgeVI =
            CatalogSectionModel(
                id = "sec_kgvi",
                categoryId = "cat_stamps",
                name = "King George VI",
                startYear = 1936L,
                endYear = 1952L,
                countryIds = listOf("co_gb", "co_bermuda", "co_jamaica", "co_australia"),
            )

        val bermudaSet =
            CollectibleSetModel(
                id = "set_bermuda_1",
                categoryId = "cat_stamps",
                countryId = "co_bermuda",
                name = "Key Plate High Values",
                startYear = 1938L,
            )

        val usSet =
            CollectibleSetModel(
                id = "set_us_1",
                categoryId = "cat_stamps",
                countryId = "co_us",
                name = "Presidential Series",
                startYear = 1938L,
            )

        val resolvedBermuda = engine.resolveSectionForSet(bermudaSet, listOf(kingGeorgeVI))
        assertNotNull(resolvedBermuda)
        assertEquals("sec_kgvi", resolvedBermuda.id)

        val resolvedUs = engine.resolveSectionForSet(usSet, listOf(kingGeorgeVI))
        assertNull(resolvedUs, "US set should not resolve to British Commonwealth King George VI section")
    }

    @Test
    fun testResolveSetWithMemberItemsAutoResolvesByYear() {
        val qeiiSection =
            CatalogSectionModel(
                id = "sec_qeii_all",
                categoryId = "cat_stamps",
                name = "QEII",
                startDate = "1952-02",
                startDateNum = 19520201L,
                startYear = 1952L,
                endDate = "2022-09",
                endDateNum = 20220930L,
                endYear = 2022L,
                appliesToAllCountries = true,
                sectionType = CatalogSectionModel.TYPE_TEMPORAL,
            )

        val setWithItems =
            CollectibleSetModel(
                id = "set_railways_1975",
                categoryId = "cat_stamps",
                countryId = "co_gb",
                name = "150th Anniv of Public Railways",
                startYear = 1975L,
                endYear = 1975L,
                // Auto-resolve by year
                sectionId = null,
                memberItemsCount = 4L,
            )

        val resolved = engine.resolveSectionForSet(setWithItems, listOf(qeiiSection))
        assertNotNull(resolved, "Set with memberItemsCount > 0 must resolve to section by year when sectionId is null")
        assertEquals("sec_qeii_all", resolved.id)
    }

    @Test
    fun testResolveSetDateRangeWithMonthGranularity() {
        val section =
            CatalogSectionModel(
                id = "sec_qeii",
                categoryId = "cat_stamps",
                name = "QEII",
                startDate = "1952-02",
                startDateNum = 19520201L,
                endDate = "2022-09",
                endDateNum = 20220930L,
                appliesToAllCountries = true,
            )

        val set1952 = CollectibleSetModel(id = "s1", categoryId = "cat_stamps", name = "S1", startYear = 1952L)
        val set1975 = CollectibleSetModel(id = "s2", categoryId = "cat_stamps", name = "S2", startYear = 1975L)
        val set2022 = CollectibleSetModel(id = "s3", categoryId = "cat_stamps", name = "S3", startYear = 2022L)
        val set1951 = CollectibleSetModel(id = "s4", categoryId = "cat_stamps", name = "S4", startYear = 1951L)
        val set2023 = CollectibleSetModel(id = "s5", categoryId = "cat_stamps", name = "S5", startYear = 2023L)

        assertEquals("sec_qeii", engine.resolveSectionForSet(set1952, listOf(section))?.id)
        assertEquals("sec_qeii", engine.resolveSectionForSet(set1975, listOf(section))?.id)
        assertEquals("sec_qeii", engine.resolveSectionForSet(set2022, listOf(section))?.id)
        assertNull(engine.resolveSectionForSet(set1951, listOf(section)))
        assertNull(engine.resolveSectionForSet(set2023, listOf(section)))
    }

    @Test
    fun testResolveSectionPrecedenceCountryOverGroupOverAllCountries() {
        val groups =
            listOf(
                org.edranor.omnix.feature.referencedata.domain.CountryGroupModel(
                    id = "grp_cw",
                    name = "British Commonwealth",
                    memberCountryIds = listOf("co_gb", "co_bm"),
                ),
            )
        val globalSection =
            CatalogSectionModel(
                id = "sec_global",
                categoryId = "cat_stamps",
                name = "Modern Era",
                startYear = 1950L,
                endYear = 2000L,
                appliesToAllCountries = true,
            )
        val groupSection =
            CatalogSectionModel(
                id = "sec_cw_qeii",
                categoryId = "cat_stamps",
                name = "QEII Commonwealth",
                startYear = 1952L,
                endYear = 2022L,
                countryGroupId = "grp_cw",
            )
        val gbSection =
            CatalogSectionModel(
                id = "sec_gb_qeii",
                categoryId = "cat_stamps",
                countryId = "co_gb",
                name = "QEII Great Britain",
                startYear = 1952L,
                endYear = 2022L,
            )
        val sections = listOf(globalSection, groupSection, gbSection)

        val gbSet = CollectibleSetModel(id = "s1", categoryId = "cat_stamps", countryId = "co_gb", name = "GB 1960", startYear = 1960L)
        val bmSet = CollectibleSetModel(id = "s2", categoryId = "cat_stamps", countryId = "co_bm", name = "BM 1960", startYear = 1960L)
        val usSet = CollectibleSetModel(id = "s3", categoryId = "cat_stamps", countryId = "co_us", name = "US 1960", startYear = 1960L)

        assertEquals("sec_gb_qeii", engine.resolveSectionForSet(gbSet, sections, groups)?.id)
        assertEquals("sec_cw_qeii", engine.resolveSectionForSet(bmSet, sections, groups)?.id)
        assertEquals("sec_global", engine.resolveSectionForSet(usSet, sections, groups)?.id)
    }

    @Test
    fun testCanNestUnderParentValidatesGroupMembershipAndScopeHierarchy() {
        val groups =
            listOf(
                org.edranor.omnix.feature.referencedata.domain.CountryGroupModel(
                    id = "grp_cw",
                    name = "British Commonwealth",
                    memberCountryIds = listOf("co_gb", "co_bm"),
                ),
            )
        val cwParent =
            CatalogSectionModel(
                id = "sec_cw_qeii",
                categoryId = "cat_stamps",
                name = "QEII",
                countryGroupId = "grp_cw",
            )
        val gbParent =
            CatalogSectionModel(
                id = "sec_gb_qeii",
                categoryId = "cat_stamps",
                countryId = "co_gb",
                name = "GB QEII",
            )
        val gbChild =
            CatalogSectionModel(
                id = "sec_gb_machin",
                categoryId = "cat_stamps",
                countryId = "co_gb",
                name = "Machin",
            )
        val usChild =
            CatalogSectionModel(
                id = "sec_us_liberty",
                categoryId = "cat_stamps",
                countryId = "co_us",
                name = "Liberty",
            )
        val cwChild =
            CatalogSectionModel(
                id = "sec_cw_sub",
                categoryId = "cat_stamps",
                name = "CW Sub",
                countryGroupId = "grp_cw",
            )
        val allChild =
            CatalogSectionModel(
                id = "sec_all_sub",
                categoryId = "cat_stamps",
                name = "All Sub",
                appliesToAllCountries = true,
            )

        assertEquals(true, gbChild.canNestUnderParent(cwParent, groups))
        assertEquals(false, usChild.canNestUnderParent(cwParent, groups))
        assertEquals(true, cwChild.canNestUnderParent(cwParent, groups))
        assertEquals(false, allChild.canNestUnderParent(cwParent, groups))
        assertEquals(false, cwChild.canNestUnderParent(gbParent, groups))
        assertEquals(true, gbChild.canNestUnderParent(gbParent, groups))
    }

    @Test
    fun testUnassignedSectionAndDatelessTemporalSectionDoNotAutoMatch() {
        val unassignedSection =
            CatalogSectionModel(
                id = "sec_unassigned",
                categoryId = "cat_stamps",
                name = "Orphaned Era",
                startYear = 1950L,
                endYear = 2000L,
                appliesToAllCountries = false,
            )
        val datelessAllSection =
            CatalogSectionModel(
                id = "sec_dateless",
                categoryId = "cat_stamps",
                name = "Dateless Temporal",
                appliesToAllCountries = true,
            )

        val countrylessSet =
            CollectibleSetModel(
                id = "set_none",
                categoryId = "cat_stamps",
                countryId = null,
                name = "1960 Generic",
                startYear = 1960L,
            )
        val datedItem =
            ReferenceItemModel(
                id = "item_1960",
                categoryId = CategoryId("cat_stamps"),
                countryId = CountryId("co_gb"),
                title = "1960 Stamp",
                issueYear = 1960L,
                issueDateNum = 19600501L,
            )

        assertNull(
            engine.resolveSectionForSet(countrylessSet, listOf(unassignedSection, datelessAllSection)),
            "Unassigned and dateless temporal sections must not auto-match sets",
        )
        assertNull(
            engine.resolveSectionForItem(datedItem, listOf(unassignedSection, datelessAllSection)),
            "Unassigned and dateless temporal sections must not auto-match items with issueDateNum",
        )
    }
}

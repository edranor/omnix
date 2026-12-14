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
import kotlin.test.assertTrue

class SetDiscoveryEngineTest {
    @Test
    fun testFilterDuplicatesRemovesCandidatesWithFewerThanTwoItems() {
        val candidates =
            listOf(
                SuggestedSetCandidate(
                    name = "Single Item Set",
                    categoryId = "stamps",
                    items = listOf(ReferenceItemCandidate("i1", "Item 1")),
                ),
            )

        val filtered = SetDiscoveryEngine.filterDuplicates(candidates, emptySet(), emptyList())
        assertTrue(filtered.isEmpty())
    }

    @Test
    fun testFilterDuplicatesRemovesExistingSetNameMatches() {
        val candidates =
            listOf(
                SuggestedSetCandidate(
                    name = "King George VI Definitives",
                    categoryId = "stamps",
                    items =
                        listOf(
                            ReferenceItemCandidate("i1", "Item 1"),
                            ReferenceItemCandidate("i2", "Item 2"),
                        ),
                ),
            )

        val existingNames = setOf("king george vi definitives")
        val filtered = SetDiscoveryEngine.filterDuplicates(candidates, existingNames, emptyList())
        assertTrue(filtered.isEmpty())
    }

    @Test
    fun testFilterDuplicatesRemovesCandidatesWhoseItemsAreAlreadyCovered() {
        val candidates =
            listOf(
                SuggestedSetCandidate(
                    name = "New Discovered Set",
                    categoryId = "stamps",
                    items =
                        listOf(
                            ReferenceItemCandidate("i1", "Item 1"),
                            ReferenceItemCandidate("i2", "Item 2"),
                        ),
                ),
            )

        val existingItemSets = listOf(setOf("i1", "i2", "i3"))
        val filtered = SetDiscoveryEngine.filterDuplicates(candidates, emptySet(), existingItemSets)
        assertTrue(filtered.isEmpty())
    }

    @Test
    fun testFilterDuplicatesRetainsValidNewCandidate() {
        val candidates =
            listOf(
                SuggestedSetCandidate(
                    name = "1953 Coronation Issue",
                    categoryId = "stamps",
                    countryId = "co_uk",
                    items =
                        listOf(
                            ReferenceItemCandidate("c1", "2 1/2d Coronation"),
                            ReferenceItemCandidate("c2", "4d Coronation"),
                            ReferenceItemCandidate("c3", "1s 3d Coronation"),
                            ReferenceItemCandidate("c4", "1s 6d Coronation"),
                        ),
                ),
            )

        val filtered = SetDiscoveryEngine.filterDuplicates(candidates, setOf("different set"), listOf(setOf("x1", "x2")))
        assertEquals(1, filtered.size)
        assertEquals("1953 Coronation Issue", filtered[0].name)
        assertEquals(4, filtered[0].items.size)
    }

    @Test
    fun testFilterDuplicatesDeduplicatesWithinBatch() {
        val candidate1 =
            SuggestedSetCandidate(
                name = "Duplicate Candidate",
                categoryId = "stamps",
                countryId = "co_uk",
                items = listOf(ReferenceItemCandidate("a1", "A1"), ReferenceItemCandidate("a2", "A2")),
            )
        val candidate2 =
            SuggestedSetCandidate(
                name = "Duplicate Candidate",
                categoryId = "stamps",
                countryId = "co_uk",
                items = listOf(ReferenceItemCandidate("b1", "B1"), ReferenceItemCandidate("b2", "B2")),
            )

        val filtered = SetDiscoveryEngine.filterDuplicates(listOf(candidate1, candidate2), emptySet(), emptyList())
        assertEquals(1, filtered.size)
    }

    @Test
    fun testFilterDuplicatesRemovesSameItemsDiscoveredByDifferentHeuristics() {
        val seriesCandidate =
            SuggestedSetCandidate(
                name = "Coronation 1953",
                categoryId = "stamps",
                countryId = "co_uk",
                setType = "SERIES",
                items = listOf(ReferenceItemCandidate("c1", "2 1/2d"), ReferenceItemCandidate("c2", "4d")),
            )
        val commemCandidate =
            SuggestedSetCandidate(
                name = "Commemorative Issue - 1953-06-02",
                categoryId = "stamps",
                countryId = "co_uk",
                setType = "COMMEMORATIVE",
                items = listOf(ReferenceItemCandidate("c1", "2 1/2d"), ReferenceItemCandidate("c2", "4d")),
            )

        val filtered = SetDiscoveryEngine.filterDuplicates(listOf(seriesCandidate, commemCandidate), emptySet(), emptyList())
        assertEquals(1, filtered.size)
        assertEquals("Coronation 1953", filtered[0].name)
    }

    @Test
    fun testReferenceItemCandidateSortedByCatRef() {
        val candidates =
            listOf(
                ReferenceItemCandidate("i1", "Item 1", catalogCode = "SG 10"),
                ReferenceItemCandidate("i2", "Item 2", catalogCode = "SG 2"),
                ReferenceItemCandidate("i3", "Item 3", catalogCode = "SG 1"),
            )
        val sorted = candidates.sortedWith(ReferenceItemCandidateComparator)
        assertEquals("i3", sorted[0].id)
        assertEquals("SG 1", sorted[0].catalogCode)
        assertEquals("i2", sorted[1].id)
        assertEquals("SG 2", sorted[1].catalogCode)
        assertEquals("i1", sorted[2].id)
        assertEquals("SG 10", sorted[2].catalogCode)
    }

    @Test
    fun testFilterDuplicatesRetainsDatasetCustomCandidate() {
        val candidate =
            SuggestedSetCandidate(
                name = "Penny Black Plates",
                categoryId = "stamps",
                countryId = "co_gb",
                setType = "CUSTOM",
                items = listOf(ReferenceItemCandidate("p1", "Plate 1"), ReferenceItemCandidate("p2", "Plate 2")),
            )

        val filtered = SetDiscoveryEngine.filterDuplicates(listOf(candidate), emptySet(), emptyList())
        assertEquals(1, filtered.size)
        assertEquals("CUSTOM", filtered[0].setType)
        assertEquals("Penny Black Plates", filtered[0].name)
    }

    @Test
    fun testFilterDuplicatesDeduplicatesDatasetCandidateAgainstIdenticalSeriesItems() {
        val seriesCandidate =
            SuggestedSetCandidate(
                name = "Wilding Definitives",
                categoryId = "stamps",
                countryId = "co_gb",
                setType = "SERIES",
                items = listOf(ReferenceItemCandidate("w1", "1/2d"), ReferenceItemCandidate("w2", "1d")),
            )
        val datasetCandidate =
            SuggestedSetCandidate(
                name = "Wildings Query",
                categoryId = "stamps",
                countryId = "co_gb",
                setType = "CUSTOM",
                items = listOf(ReferenceItemCandidate("w1", "1/2d"), ReferenceItemCandidate("w2", "1d")),
            )

        val filtered = SetDiscoveryEngine.filterDuplicates(listOf(seriesCandidate, datasetCandidate), emptySet(), emptyList())
        assertEquals(1, filtered.size)
        assertEquals("Wilding Definitives", filtered[0].name)
    }

    @Test
    fun testFilterDuplicatesExcludesItemsAlreadyInConfirmedSets() {
        val mixedCandidate =
            SuggestedSetCandidate(
                name = "Commemorative Issue - 1965-09-01",
                categoryId = "stamps",
                countryId = "co_gb",
                setType = "COMMEMORATIVE",
                description = "Discovered commemorative release on 1965-09-01 (4 items)",
                items =
                    listOf(
                        ReferenceItemCandidate("lister_1", "Lister Carbolic Spray"),
                        ReferenceItemCandidate("lister_2", "Lister Chemical Symbols"),
                        ReferenceItemCandidate("arts_1", "Trinidad Carnival Dancers"),
                        ReferenceItemCandidate("arts_2", "Canadian Folk Dancers"),
                    ),
            )

        // Existing set already contains the Lister stamps
        val existingItemSets = listOf(setOf("lister_1", "lister_2"))
        val filtered = SetDiscoveryEngine.filterDuplicates(listOf(mixedCandidate), emptySet(), existingItemSets)

        assertEquals(1, filtered.size)
        val result = filtered[0]
        assertEquals(2, result.items.size)
        assertEquals(listOf("arts_1", "arts_2"), result.items.map { it.id })
        assertTrue(result.description?.contains("(2 items)") == true)
    }

    @Test
    fun testFilterDuplicatesDiscardsCandidateWhenAllItemsAreInMultipleExistingSets() {
        val mixedCandidate =
            SuggestedSetCandidate(
                name = "Commemorative Issue - 1965-09-01",
                categoryId = "stamps",
                countryId = "co_gb",
                setType = "COMMEMORATIVE",
                items =
                    listOf(
                        ReferenceItemCandidate("lister_1", "Lister Carbolic Spray"),
                        ReferenceItemCandidate("lister_2", "Lister Chemical Symbols"),
                        ReferenceItemCandidate("arts_1", "Trinidad Carnival Dancers"),
                        ReferenceItemCandidate("arts_2", "Canadian Folk Dancers"),
                    ),
            )

        // Two separate existing sets cover all 4 items
        val existingItemSets = listOf(setOf("lister_1", "lister_2"), setOf("arts_1", "arts_2"))
        val filtered = SetDiscoveryEngine.filterDuplicates(listOf(mixedCandidate), emptySet(), existingItemSets)

        assertTrue(filtered.isEmpty(), "Candidate should be completely discarded when all items are in existing sets")
    }

    @Test
    fun testNormalizeDiscoveredSetNameStripsColnectMonarchOrdinals() {
        assertEquals(
            "1936-1952 - King George VI",
            SetDiscoveryEngine.normalizeDiscoveredSetName("1936-1952 - 11th King George VI"),
        )
        assertEquals(
            "1936-1952 - King George VI",
            SetDiscoveryEngine.normalizeDiscoveredSetName("1936~1952 - 11th King George VI"),
        )
        assertEquals(
            "1936–1952 - King George VI",
            SetDiscoveryEngine.normalizeDiscoveredSetName("1936–1952 - 11th King George VI"),
        )
        assertEquals(
            "1952-2022 - Queen Elizabeth II (Pre-decimal)",
            SetDiscoveryEngine.normalizeDiscoveredSetName("1952~2022 - 12th Queen Elizabeth II (Pre-decimal)"),
        )
        assertEquals(
            "2022-Today - King Charles III",
            SetDiscoveryEngine.normalizeDiscoveredSetName("2022~Today - 13th King Charles III"),
        )
        assertEquals(
            "1936 - King Edward VIII",
            SetDiscoveryEngine.normalizeDiscoveredSetName("1936 - 10th King Edward VIII"),
        )
    }

    @Test
    fun testNormalizeDiscoveredSetNamePreservesLegitimateOrdinals() {
        assertEquals(
            "1995 - 50th Anniversary of VE Day",
            SetDiscoveryEngine.normalizeDiscoveredSetName("1995 - 50th Anniversary of VE Day"),
        )
        assertEquals(
            "1950-1955 - 2nd Issue",
            SetDiscoveryEngine.normalizeDiscoveredSetName("1950-1955 - 2nd Issue"),
        )
        assertEquals(
            "50th Anniversary of the United Nations",
            SetDiscoveryEngine.normalizeDiscoveredSetName("50th Anniversary of the United Nations"),
        )
        assertEquals(
            "King George VI - Definitives",
            SetDiscoveryEngine.normalizeDiscoveredSetName("King George VI - Definitives"),
        )
    }
}

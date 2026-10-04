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

package org.edranor.omnix.feature.catalog.presentation

import com.russhwolf.settings.MapSettings
import org.edranor.omnix.data.repository.SettingsRepository
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class QueryFilterCoordinatorTest {
    private lateinit var settingsRepository: SettingsRepository
    private lateinit var coordinator: QueryFilterCoordinator

    @Before
    fun setup() {
        val mapSettings = MapSettings()
        settingsRepository = SettingsRepository(mapSettings)
        coordinator = QueryFilterCoordinator(settingsRepository)
    }

    @Test
    fun testOnSearchQueryUpdated_parsesChipsAndResetsPage() {
        val initial = QueryFilterState(currentPage = 3)
        val updated = coordinator.onSearchQueryUpdated(initial, "title:Test")

        assertEquals("title:Test", updated.searchQuery)
        assertEquals(0, updated.currentPage)
        assertTrue(updated.searchChips.isNotEmpty())
        assertEquals("title:Test", settingsRepository.lastSearchQuery.value)
    }

    @Test
    fun testOnSearchQueryUpdated_excludesCascadingFiltersFromSearchChips() {
        val initial = QueryFilterState(currentPage = 3)

        // Only set filter: chips should be empty
        val updatedSetOnly = coordinator.onSearchQueryUpdated(initial, "set:\"KGVI Definitives\"")
        assertEquals("set:\"KGVI Definitives\"", updatedSetOnly.searchQuery)
        assertTrue(updatedSetOnly.searchChips.isEmpty())

        // Only country filter: chips should be empty
        val updatedCountryOnly = coordinator.onSearchQueryUpdated(initial, "country:\"United Kingdom\"")
        assertEquals("country:\"United Kingdom\"", updatedCountryOnly.searchQuery)
        assertTrue(updatedCountryOnly.searchChips.isEmpty())

        // Only section filter: chips should be empty
        val updatedSectionOnly = coordinator.onSearchQueryUpdated(initial, "section:\"Definitives\"")
        assertEquals("section:\"Definitives\"", updatedSectionOnly.searchQuery)
        assertTrue(updatedSectionOnly.searchChips.isEmpty())

        // Cascading tokens + condition: only condition should be in searchChips
        val updatedCombined =
            coordinator.onSearchQueryUpdated(
                initial,
                "country:\"United Kingdom\" AND section:\"Definitives\" AND set:\"KGVI Definitives\" AND year = 1950",
            )
        assertEquals(1, updatedCombined.searchChips.size)
    }

    @Test
    fun testOnSortQueryUpdated_parsesSortChipsAndResetsPage() {
        val initial = QueryFilterState(currentPage = 2)
        val updated = coordinator.onSortQueryUpdated(initial, "title ASC")

        assertEquals("title ASC", updated.sortQuery)
        assertEquals(0, updated.currentPage)
        assertEquals(1, updated.sortChips.size)
        assertEquals("title", updated.sortChips.first().field)
        assertEquals("title ASC", settingsRepository.lastSortQuery.value)
    }

    @Test
    fun testOnActiveCategoryUpdated_updatesCategoryAndResetsPage() {
        val initial = QueryFilterState(currentPage = 4)
        val updated = coordinator.onActiveCategoryUpdated(initial, "cat_123")

        assertEquals("cat_123", updated.activeCategoryId)
        assertEquals(0, updated.currentPage)
        assertEquals("cat_123", settingsRepository.lastActiveCategoryId.value)
    }

    @Test
    fun testOnPageUpdated_updatesPageCorrectly() {
        val initial = QueryFilterState(currentPage = 0)
        val updated = coordinator.onPageUpdated(initial, 5)

        assertEquals(5, updated.currentPage)
    }

    @Test
    fun testResetFilters_clearsAllFilters() {
        settingsRepository.updateLastSearchQuery("search")
        settingsRepository.updateLastSortQuery("sort")
        settingsRepository.updateLastActiveCategoryId("cat")

        val state =
            QueryFilterState(
                searchQuery = "search",
                sortQuery = "sort",
                activeCategoryId = "cat",
                currentPage = 2,
            )
        val reset = coordinator.resetFilters(state)

        assertEquals("", reset.searchQuery)
        assertEquals("", reset.sortQuery)
        assertNull(reset.activeCategoryId)
        assertEquals(0, reset.currentPage)
        assertTrue(reset.searchChips.isEmpty())
        assertTrue(reset.sortChips.isEmpty())
        assertEquals("", settingsRepository.lastSearchQuery.value)
    }

    @Test
    fun testRestoreFilters_loadsFromSettings() {
        settingsRepository.updateLastSearchQuery("restored_search")
        settingsRepository.updateLastSortQuery("year DESC")
        settingsRepository.updateLastActiveCategoryId("restored_cat")

        val restored = coordinator.restoreFilters()

        assertEquals("restored_search", restored.searchQuery)
        assertEquals("year DESC", restored.sortQuery)
        assertEquals("restored_cat", restored.activeCategoryId)
        assertEquals(0, restored.currentPage)
        assertTrue(restored.searchChips.isNotEmpty())
        assertEquals(1, restored.sortChips.size)
    }
}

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

import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PageSelectionQueryHelperTest {
    private val sampleDatasets =
        listOf(
            SavedDatasetModel(
                id = "ds_mint",
                categoryId = "stamps",
                name = "Mint Stamps",
                queryString = "status:mint",
                sortQuery = null,
                target = "CATALOG",
                createdAt = null,
            ),
            SavedDatasetModel(
                id = "ds_commem",
                categoryId = "stamps",
                name = "Commemoratives",
                queryString = "type:commemorative",
                sortQuery = null,
                target = "CATALOG",
                createdAt = null,
            ),
        )

    @Test
    fun testBuildEffectiveQuery_setOnly() {
        val query =
            PageSelectionQueryHelper.buildEffectiveQuery(
                countryId = "gb",
                sectionId = "sec_kgvi",
                setId = "set_definitives",
                savedDatasets = sampleDatasets,
            )
        assertEquals("set_id:\"set_definitives\"", query)
    }

    @Test
    fun testBuildEffectiveQuery_setAndSearchQuery() {
        val query =
            PageSelectionQueryHelper.buildEffectiveQuery(
                countryId = "gb",
                sectionId = "sec_kgvi",
                setId = "set_definitives",
                searchQuery = "1938..1940",
                savedDatasets = sampleDatasets,
            )
        assertTrue(query.contains("1938..1940"))
        assertTrue(query.contains("set_id:\"set_definitives\""))
    }

    @Test
    fun testBuildEffectiveQuery_setAndFilter() {
        val query =
            PageSelectionQueryHelper.buildEffectiveQuery(
                setId = "set_definitives",
                filterId = "ds_mint",
                savedDatasets = sampleDatasets,
            )
        assertTrue(query.contains("status:mint"))
        assertTrue(query.contains("set_id:\"set_definitives\""))
    }

    @Test
    fun testBuildEffectiveQuery_setFilterAndSearch() {
        val query =
            PageSelectionQueryHelper.buildEffectiveQuery(
                setId = "set_definitives",
                filterId = "ds_mint",
                searchQuery = "denomination:2d",
                savedDatasets = sampleDatasets,
            )
        assertTrue(query.contains("(status:mint) AND (denomination:2d)"))
        assertTrue(query.contains("set_id:\"set_definitives\""))
    }

    @Test
    fun testBuildEffectiveQuery_noSet_scopesCountryAndSection() {
        val query =
            PageSelectionQueryHelper.buildEffectiveQuery(
                countryId = "gb",
                sectionId = "sec_kgvi",
                setId = null,
                searchQuery = "coronation",
                savedDatasets = sampleDatasets,
            )
        assertTrue(query.contains("coronation"))
        assertTrue(query.contains("country_id:\"gb\""))
        assertTrue(query.contains("section_id:\"sec_kgvi\""))
    }

    @Test
    fun testBuildEffectiveQuery_emptyInputs_returnsBlank() {
        val query =
            PageSelectionQueryHelper.buildEffectiveQuery(
                savedDatasets = sampleDatasets,
            )
        assertEquals("", query)
    }
}

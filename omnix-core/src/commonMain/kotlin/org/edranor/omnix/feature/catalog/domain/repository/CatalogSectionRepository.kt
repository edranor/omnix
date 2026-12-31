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

package org.edranor.omnix.feature.catalog.domain.repository

import kotlinx.coroutines.flow.Flow
import org.edranor.omnix.feature.catalog.domain.CatalogSectionModel

/**
 * Domain interface for managing catalog sections.
 */
interface CatalogSectionRepository {
    /**
     * Observes all catalog sections ordered by sort order, start year, and name.
     */
    fun getAllSections(): Flow<List<CatalogSectionModel>>

    /**
     * Observes catalog sections for a specific country and category.
     *
     * @param countryId Country identifier.
     * @param categoryId Category identifier.
     */
    fun getSectionsByCountryAndCategory(
        countryId: String,
        categoryId: String,
    ): Flow<List<CatalogSectionModel>>

    /**
     * Observes catalog sections for a specific country group and category.
     *
     * @param groupId Country group identifier.
     * @param categoryId Category identifier.
     */
    fun getSectionsByCountryGroupAndCategory(
        groupId: String,
        categoryId: String,
    ): Flow<List<CatalogSectionModel>>

    /**
     * Observes catalog sections for a specific category.
     *
     * @param categoryId Category identifier.
     */
    fun getSectionsByCategory(categoryId: String): Flow<List<CatalogSectionModel>>

    /**
     * Observes a specific catalog section by its identifier.
     *
     * @param id Section identifier.
     */
    fun getSectionById(id: String): Flow<CatalogSectionModel?>

    /**
     * Persists a new or updated catalog section.
     *
     * @param section The section model to persist.
     * @return The ID of the saved section.
     */
    suspend fun saveSection(section: CatalogSectionModel): String

    /**
     * Persists independent catalog sections for each specified country.
     *
     * @param baseSection Template section model.
     * @param countryIds List of country identifiers to create sections for.
     * @return List of created section IDs.
     */
    suspend fun saveSectionForCountries(
        baseSection: CatalogSectionModel,
        countryIds: List<String>,
    ): List<String>

    /**
     * Observes catalog sections directly scoped to a specific country group across all categories.
     *
     * @param groupId Country group identifier.
     */
    fun getSectionsByCountryGroup(groupId: String): Flow<List<CatalogSectionModel>>

    /**
     * Deletes all catalog sections directly scoped to a specific country group.
     *
     * @param groupId Country group identifier.
     */
    suspend fun deleteSectionsByCountryGroup(groupId: String)

    /**
     * Deletes a catalog section by its identifier.
     *
     * @param id Section identifier to delete.
     */
    suspend fun deleteSection(id: String)
}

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
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.catalog.domain.ThemeInventoryMetrics
import org.edranor.omnix.feature.catalog.domain.ThemeModel
import org.edranor.omnix.feature.inventory.domain.InventoryItemModel
import org.edranor.omnix.feature.inventory.domain.InventoryStatus

/**
 * Repository interface for managing catalog themes, item assignments, and thematic inventory metrics.
 */
interface ThemeRepository {
    /** Returns a reactive flow of all themes ordered alphabetically. */
    fun getAllThemesFlow(): Flow<List<ThemeModel>>

    /** Returns all themes ordered alphabetically. */
    suspend fun getAllThemes(): List<ThemeModel>

    /** Returns the theme matching [id], or null if not found. */
    suspend fun getThemeById(id: String): ThemeModel?

    /** Creates or replaces a theme record. */
    suspend fun insertTheme(theme: ThemeModel)

    /** Updates an existing theme's details. */
    suspend fun updateTheme(theme: ThemeModel)

    /** Deletes a theme and removes all its item junction mappings. */
    suspend fun deleteTheme(id: String)

    /** Returns all themes assigned to a specific catalog reference item. */
    suspend fun getThemesForReferenceItem(referenceItemId: String): List<ThemeModel>

    /** Returns a reactive flow of themes assigned to a specific catalog reference item. */
    fun getThemesForReferenceItemFlow(referenceItemId: String): Flow<List<ThemeModel>>

    /** Links one or multiple reference items to a theme. */
    suspend fun addItemsToTheme(
        themeId: String,
        referenceItemIds: List<String>,
    )

    /** Removes a specific reference item from a theme. */
    suspend fun removeItemFromTheme(
        themeId: String,
        referenceItemId: String,
    )

    /** Clears all theme associations for a reference item. */
    suspend fun removeThemesFromItem(referenceItemId: String)

    /** Returns all catalog reference items assigned to a theme. */
    suspend fun getReferenceItemsForTheme(themeId: String): List<ReferenceItemModel>

    /** Returns catalog items in a theme that are missing (not owned) in user inventory. */
    suspend fun getMissingReferenceItemsForTheme(themeId: String): List<ReferenceItemModel>

    /** Returns inventory metrics and valuation rollups keyed by theme ID. */
    suspend fun getInventoryCountsByTheme(): Map<String, ThemeInventoryMetrics>

    /** Returns a reactive flow of inventory metrics and valuation rollups keyed by theme ID. */
    fun getInventoryCountsByThemeFlow(): Flow<Map<String, ThemeInventoryMetrics>>

    /** Returns user inventory items belonging to a theme, optionally filtered by status. */
    suspend fun getInventoryItemsForTheme(
        themeId: String,
        status: InventoryStatus? = null,
    ): List<InventoryItemModel>
}

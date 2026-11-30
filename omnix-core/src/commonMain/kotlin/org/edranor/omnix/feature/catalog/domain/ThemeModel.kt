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

/**
 * Domain model representing a first-class relational theme or topic in the catalog.
 *
 * @property id Unique identifier of the theme.
 * @property name Human-readable unique name of the theme.
 * @property parentThemeId Optional parent theme ID for hierarchical taxonomy.
 * @property description Optional long-form notes or description of the thematic scope.
 * @property createdAt Creation timestamp.
 * @property totalCatalogItems Total count of catalog reference items assigned to this theme.
 * @property ownedDistinctItems Total distinct catalog reference items owned in the user's collection.
 * @property ownedCopyCount Total physical copies owned with status OWNED.
 * @property wantedCopyCount Total physical copies requested with status WANTED.
 * @property totalOwnedValue Total financial valuation rollup of owned copies.
 * @property totalCost Total acquisition cost rollup of owned copies.
 */
data class ThemeModel(
    val id: String,
    val name: String,
    val parentThemeId: String? = null,
    val description: String? = null,
    val createdAt: String? = null,
    val totalCatalogItems: Long = 0,
    val ownedDistinctItems: Long = 0,
    val ownedCopyCount: Long = 0,
    val wantedCopyCount: Long = 0,
    val totalOwnedValue: Double = 0.0,
    val totalCost: Double = 0.0,
) {
    /**
     * Calculates the collection completion rate for this theme between 0.0 and 1.0.
     */
    val completionRate: Double
        get() = if (totalCatalogItems > 0) (ownedDistinctItems.toDouble() / totalCatalogItems) else 0.0
}

/**
 * Collection metrics and financial rollups for a theme in user inventory.
 *
 * @property themeId Identifier of the theme.
 * @property totalCatalogItems Total distinct catalog reference items in this theme.
 * @property ownedDistinctItems Distinct catalog reference items owned.
 * @property ownedCopyCount Total physical copies owned.
 * @property wantedCopyCount Total physical copies wanted.
 * @property totalOwnedValue Total current value of owned items.
 * @property totalCost Total acquisition cost of owned items.
 */
data class ThemeInventoryMetrics(
    val themeId: String,
    val totalCatalogItems: Long = 0,
    val ownedDistinctItems: Long = 0,
    val ownedCopyCount: Long = 0,
    val wantedCopyCount: Long = 0,
    val totalOwnedValue: Double = 0.0,
    val totalCost: Double = 0.0,
) {
    /**
     * Calculates the collection completion rate for this theme between 0.0 and 1.0.
     */
    val completionRate: Double
        get() = if (totalCatalogItems > 0) (ownedDistinctItems.toDouble() / totalCatalogItems) else 0.0
}

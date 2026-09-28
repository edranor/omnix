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

package org.edranor.omnix.feature.catalog.data

import kotlinx.serialization.Serializable

/**
 * Defines the operational domain scope for a searchable query field.
 */
@Serializable
enum class QueryFieldScope {
    ITEM,
    INVENTORY,
    BOTH,
}

/**
 * Declarative definition of a searchable field, mapping UI entity representations
 * to underlying canonical query tokens and SQL column expressions.
 *
 * @property entityGroup Display entity group (e.g. "Item", "Country", "Inventory", "Source").
 * @property displayLabel Human-readable attribute label in the Search Builder (e.g. "Title", "Primary Image").
 * @property canonicalField Canonical query token used in query expressions (e.g. "title", "image", "status").
 * @property sqlExpression SQL column expression or JSON extraction path (e.g. "primary_image_path", "status").
 * @property aliases All recognized query aliases and user search inputs that resolve to this field.
 * @property scope Operational scope (catalog item vs inventory item).
 * @property userFacing Whether this field should appear in graphical dropdowns in the Search Builder.
 * @property supportedOperators Optional restricted list of operators supported by this field (e.g. for image fields).
 * @property tableName The underlying SQLite table or view name (e.g. "reference_item_view", "inventory_item_view").
 */
@Serializable
data class SearchFieldDefinition(
    val entityGroup: String,
    val displayLabel: String,
    val canonicalField: String,
    val sqlExpression: String,
    val aliases: List<String> = emptyList(),
    val scope: QueryFieldScope = QueryFieldScope.ITEM,
    val userFacing: Boolean = true,
    val supportedOperators: List<String>? = null,
    val tableName: String = if (scope == QueryFieldScope.INVENTORY) "inventory_item_view" else "reference_item_view",
)

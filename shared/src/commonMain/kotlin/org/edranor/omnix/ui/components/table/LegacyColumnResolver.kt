@file:OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)

package org.edranor.omnix.ui.components.table

import org.edranor.omnix.feature.catalog.domain.LayoutField
import org.edranor.omnix.feature.catalog.domain.LayoutScope

/**
 * Handles legacy column name normalization, alias resolution, and merging of layout fields with available columns.
 */
object LegacyColumnResolver {
    /**
     * Resolves a column identifier against a map of all available columns, accounting for legacy prefixes,
     * case-insensitivity, and historical snake_case aliases.
     *
     * @param id The column identifier to resolve.
     * @param allColMap Map of column IDs to [TableColumn].
     * @return The matching [TableColumn], or null if not resolved.
     */
    fun resolveColumn(
        id: String,
        allColMap: Map<String, TableColumn>,
    ): TableColumn? {
        if (allColMap.containsKey(id)) return allColMap[id]

        // Core schema unification migration
        val baseName = id.removePrefix("fix_").removePrefix("dyn_")

        // 1. First try matching the raw un-prefixed name directly (exact case)
        if (allColMap.containsKey(baseName)) return allColMap[baseName]

        // 2. Try case-insensitive match
        val insensitiveMatch = allColMap.values.find { it.id.equals(baseName, ignoreCase = true) }
        if (insensitiveMatch != null) return insensitiveMatch

        // 3. Fallback for legacy database snake_case names
        return when (baseName.lowercase()) {
            "image", "image_gallery" -> allColMap["Images"]
            "catalog", "catalog_code" -> allColMap["Catalog Ref"]
            "title" -> allColMap["Title"]
            "issued", "issue_date" -> allColMap["Issue Date"]
            "issue_year" -> allColMap["Issue Year"]
            "country" -> allColMap["Country"]
            "face_value" -> allColMap["Face Value"]
            "denomination" -> allColMap["Denomination"]
            "source_ref", "source_id", "source id", "data source item id", "data_source_item_id" ->
                allColMap["Data Source Item ID"] ?: allColMap["Source ID"]
            "data_source", "data source" -> allColMap["Data Source"]
            "publisher" -> allColMap["Publisher"]
            "category" -> allColMap["Category"]
            "location" -> allColMap["Location"]
            "quantity" -> allColMap["Quantity"]
            "inventory_status", "status" -> allColMap["Inventory Status"]
            "purchase_price" -> allColMap["Purchase Price"]
            "current_value" -> allColMap["Current Value"]
            "acquired_from" -> allColMap["Acquired From"]
            "sold_price" -> allColMap["Sold Price"]
            "sold_date" -> allColMap["Sold Date"]
            "disposition_notes" -> allColMap["Disposition Notes"]
            "realized_gain_loss", "gain_loss" -> allColMap["Gain / Loss"]
            "unrealized_gain_loss" -> allColMap["Unrealized Gain / Loss"]
            "acquisition_date" -> allColMap["Acquisition Date"]
            else -> null
        }
    }

    /**
     * Normalizes a raw or legacy column name to its canonical display name.
     *
     * @param name The column name or identifier to normalize.
     * @return The normalized canonical column name.
     */
    fun normalizeColumnName(name: String): String {
        val base = name.removePrefix("fix_").removePrefix("dyn_").trim()
        return when (base.lowercase()) {
            "image", "image_gallery" -> "Images"
            "catalog", "catalog_code" -> "Catalog Ref"
            "title" -> "Title"
            "issued", "issue_date" -> "Issue Date"
            "issue_year" -> "Issue Year"
            "country" -> "Country"
            "face_value" -> "Face Value"
            "denomination" -> "Denomination"
            "source_ref", "source_id", "source id", "data source item id", "data_source_item_id" -> "Data Source Item ID"
            "data_source", "data source" -> "Data Source"
            "publisher" -> "Publisher"
            "category" -> "Category"
            "location" -> "Location"
            "quantity" -> "Quantity"
            "inventory_status", "status" -> "Inventory Status"
            "purchase_price" -> "Purchase Price"
            "current_value" -> "Current Value"
            "acquired_from" -> "Acquired From"
            "sold_price" -> "Sold Price"
            "sold_date" -> "Sold Date"
            "disposition_notes" -> "Disposition Notes"
            "realized_gain_loss", "gain_loss" -> "Gain / Loss"
            "unrealized_gain_loss" -> "Unrealized Gain / Loss"
            "acquisition_date" -> "Acquisition Date"
            else -> base
        }
    }

    /**
     * Merges configured layout fields with all available columns for the scope, resolving aliases and backfilling missing columns.
     *
     * @param layoutFields The configured fields from the blueprint template.
     * @param allColumns The list of all available columns for the category.
     * @param scope Optional layout scope to distinguish inventory from catalog defaults.
     * @return The complete merged list of [LayoutField]s.
     */
    fun mergeWithAllColumns(
        layoutFields: List<LayoutField>,
        allColumns: List<TableColumn>,
        scope: LayoutScope? = null,
    ): List<LayoutField> {
        val allColMap = allColumns.associateBy { it.id }

        val resolvedLayoutFields =
            layoutFields.mapNotNull { field ->
                val resolvedCol = resolveColumn(field.name, allColMap)
                if (resolvedCol != null) {
                    field.copy(name = resolvedCol.id)
                } else {
                    null
                }
            }.distinctBy { it.name }

        val existingIds = resolvedLayoutFields.map { it.name }.toSet()
        val isAutoDiscover = layoutFields.isEmpty()
        val defaultCols = if (scope?.isInventory == true) TableColumn.defaultInventoryColumns else TableColumn.defaultColumns
        val defaultIds = defaultCols.map { it.id }.toSet()
        val missing =
            allColumns.filter { !existingIds.contains(it.id) }.map {
                val isVisible = if (isAutoDiscover) defaultIds.contains(it.id) else false
                LayoutField(
                    name = it.id,
                    visible = isVisible,
                    weight = it.weight,
                    wrap = it.wrap,
                    reserveSpace = it.reserveSpace,
                )
            }
        return resolvedLayoutFields + missing
    }
}

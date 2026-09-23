@file:OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)

package org.edranor.omnix.ui.components.table

import org.edranor.omnix.feature.catalog.domain.LayoutField
import org.edranor.omnix.feature.catalog.domain.LayoutScope

/**
 * Handles column name normalization, resolution, and merging of layout fields with available columns.
 */
object LayoutColumnResolver {
    /**
     * Resolves a column identifier against a map of all available columns, accounting for
     * case-insensitivity.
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

        // Try case-insensitive match
        return allColMap.values.find { it.id.equals(id, ignoreCase = true) }
    }

    /**
     * Normalizes a column name to its canonical display name.
     *
     * @param name The column name or identifier to normalize.
     * @return The normalized canonical column name.
     */
    fun normalizeColumnName(name: String): String = name.trim()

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

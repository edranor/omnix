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

package org.edranor.omnix.ui.components.table

/**
 * Defines the horizontal alignment of the content within a [TableColumn].
 */
enum class ColumnAlignment {
    Left,
    Center,
    Right,
}

/**
 * Represents a column that can be displayed in the DataTableView.
 * Designed as a sealed class to support both statically defined core columns
 * and dynamic JSON-based columns (to be implemented later).
 *
 * @property id Unique identifier for the column, used for state tracking.
 * @property title Human-readable title displayed in the table header.
 * @property weight Layout weight determining how wide the column should be relative to others.
 * @property alignment Horizontal alignment of the column content (defaults to Left).
 * @property abbreviation Optional shortened title for tight column layouts.
 */
sealed class TableColumn(
    val id: String,
    val title: String,
    val weight: Float,
    val alignment: ColumnAlignment = ColumnAlignment.Left,
    val abbreviation: String? = null,
) {
    val displayTitle: String
        get() = abbreviation ?: title

    val fieldPath: String
        get() =
            when (this) {
                is Country -> "reference_item.display_country"
                is CatalogCode -> "reference_item.default_catalog_name / reference_item.catalog_code"
                is Issued -> "reference_item.issued"
                is IssueYear -> "reference_item.issue_year"
                is Title -> "reference_item.title"
                is Variant -> "reference_item.variant"
                is FaceValue -> "reference_item.face_value"
                is Denomination -> "reference_item.denomination"
                is SourceRef -> "reference_item.source_code / reference_item.source_ref"
                is Image -> "reference_item.image"
                is DataSource -> "reference_item.data_source"
                is Publisher -> "reference_item.publisher"
                is Category -> "reference_item.category"
                is MajorVariant -> "reference_item.major_variant"
                is MinorVariant -> "reference_item.minor_variant"
                is Overprint -> "reference_item.overprint"
                is InventoryStatus -> "inventory_item.status"
                is PurchasePrice -> "inventory_item.purchase_price"
                is AcquisitionDate -> "inventory_item.acquisition_date"
                is Quantity -> "inventory_item.quantity"
                is Location -> "inventory_item.location"
                is DynamicDetail -> "reference_item.details.$jsonKey"
            }

    data object Country : TableColumn("fix_country", "Country", 1.5f)

    data object CatalogCode : TableColumn("fix_catalog", "Catalog", 1.5f)

    data object Issued : TableColumn("fix_issued", "Issued", 1.2f)

    data object IssueYear : TableColumn("fix_issue_year", "Year", 1.0f)

    data object Title : TableColumn("fix_title", "Title", 1.5f)

    data object Variant : TableColumn("fix_variant", "Variant", 1.0f)

    data object FaceValue : TableColumn("fix_face_value", "Face Value", 0.8f)

    data object Denomination : TableColumn("fix_denomination", "Denomination", 0.8f)

    data object SourceRef : TableColumn("fix_source_ref", "Source Ref", 1.0f)

    data object Image : TableColumn("fix_image", "Image", 1.0f, ColumnAlignment.Center)

    data object DataSource : TableColumn("fix_data_source", "Data Source", 1.0f)

    data object Publisher : TableColumn("fix_publisher", "Publisher", 1.0f)

    data object Category : TableColumn("fix_category", "Category", 1.0f)

    data object MajorVariant : TableColumn("fix_major_variant", "Major Variant", 1.0f)

    data object MinorVariant : TableColumn("fix_minor_variant", "Minor Variant", 1.0f)

    data object Overprint : TableColumn("fix_overprint", "Overprint", 1.0f)

    // Inventory Fields
    data object InventoryStatus : TableColumn("fix_inv_status", "Status", 1.0f)

    data object PurchasePrice : TableColumn("fix_inv_price", "Price", 1.0f, ColumnAlignment.Right)

    data object AcquisitionDate : TableColumn("fix_inv_date", "Date", 1.0f)

    data object Quantity : TableColumn("fix_inv_quantity", "Qty", 0.5f, ColumnAlignment.Right)

    data object Location : TableColumn("fix_inv_location", "Location", 1.5f)

    /**
     * Future-proofing for JSON-based dynamic columns.
     */
    data class DynamicDetail(
        val jsonKey: String,
        val abbr: String? = null,
        val aliases: List<String> = emptyList(),
    ) : TableColumn("dyn_$jsonKey", jsonKey, 1.0f, abbreviation = abbr) {
        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is TableColumn) return false
            return id == other.id
        }

        override fun hashCode(): Int {
            return id.hashCode()
        }
    }

    companion object {
        /** The default set of columns to display. */
        val defaultColumns: List<TableColumn> =
            listOf(
                Image,
                Country,
                CatalogCode,
                Issued,
                Title,
                Variant,
                FaceValue,
                Denomination,
                SourceRef,
            )

        /** All available static columns that the user can choose from. */
        val availableStaticColumns: List<TableColumn> =
            listOf(
                Image,
                Country,
                CatalogCode,
                Issued,
                IssueYear,
                Title,
                Variant,
                FaceValue,
                Denomination,
                SourceRef,
                DataSource,
                Publisher,
                Category,
                MajorVariant,
                MinorVariant,
                Overprint,
            )

        /** All available static inventory columns that the user can choose from. */
        val availableInventoryColumns: List<TableColumn> =
            listOf(
                InventoryStatus,
                PurchasePrice,
                AcquisitionDate,
                Quantity,
                Location,
            )

        /** Returns a smart default list of static columns tailored to the specified category. */
        fun getSmartDefaultsForCategory(categoryStr: String?): List<TableColumn> {
            val cat = categoryStr?.lowercase() ?: ""
            val base = listOf(Image, CatalogCode, Title)

            return when {
                cat.contains("stamp") -> base + listOf(Issued, Country, FaceValue)
                cat.contains("coin") -> base + listOf(Issued, Country, FaceValue)
                cat.contains("banknote") || cat.contains("bank note") -> base + listOf(Issued, Country, FaceValue)
                cat.contains("postcard") -> base + listOf(Issued, Publisher, Country)
                cat.contains("comic") -> base + listOf(Issued, Publisher, Variant)
                cat.contains("book") -> base + listOf(Issued, Publisher, Variant)
                else -> base + listOf(Variant)
            }
        }
    }
}

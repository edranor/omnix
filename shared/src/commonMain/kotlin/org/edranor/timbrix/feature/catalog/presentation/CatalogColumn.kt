package org.edranor.timbrix.feature.catalog.presentation

/**
 * Defines the horizontal alignment of the content within a [CatalogColumn].
 */
enum class ColumnAlignment {
    Left,
    Center,
    Right,
}

/**
 * Represents a column that can be displayed in the CatalogTableView.
 * Designed as a sealed class to support both statically defined core columns
 * and dynamic JSON-based columns (to be implemented later).
 *
 * @property id Unique identifier for the column, used for state tracking.
 * @property title Human-readable title displayed in the table header.
 * @property weight Layout weight determining how wide the column should be relative to others.
 * @property alignment Horizontal alignment of the column content (defaults to Left).
 * @property abbreviation Optional shortened title for tight column layouts.
 */
sealed class CatalogColumn(
    val id: String,
    val title: String,
    val weight: Float,
    val alignment: ColumnAlignment = ColumnAlignment.Left,
    val abbreviation: String? = null,
) {
    val displayTitle: String
        get() = abbreviation ?: title

    data object Country : CatalogColumn("fix_country", "Country", 1.5f)

    data object CatalogCode : CatalogColumn("fix_catalog", "Catalog", 1.5f)

    data object Issued : CatalogColumn("fix_issued", "Issued", 1.2f)

    data object IssueYear : CatalogColumn("fix_issue_year", "Year", 1.0f)

    data object Title : CatalogColumn("fix_title", "Title", 1.5f)

    data object Variant : CatalogColumn("fix_variant", "Variant", 1.0f)

    data object FaceValue : CatalogColumn("fix_face_value", "Face Value", 0.8f)

    data object Denomination : CatalogColumn("fix_denomination", "Denomination", 0.8f)

    data object SourceRef : CatalogColumn("fix_source_ref", "Source Ref", 1.0f)

    data object Image : CatalogColumn("fix_image", "Image", 1.0f, ColumnAlignment.Center)

    data object DataSource : CatalogColumn("fix_data_source", "Data Source", 1.0f)

    data object Publisher : CatalogColumn("fix_publisher", "Publisher", 1.0f)

    data object Category : CatalogColumn("fix_category", "Category", 1.0f)

    data object MajorVariant : CatalogColumn("fix_major_variant", "Major Variant", 1.0f)

    data object MinorVariant : CatalogColumn("fix_minor_variant", "Minor Variant", 1.0f)

    data object Overprint : CatalogColumn("fix_overprint", "Overprint", 1.0f)

    // Inventory Fields
    data object InventoryStatus : CatalogColumn("fix_inv_status", "Status", 1.0f)

    data object PurchasePrice : CatalogColumn("fix_inv_price", "Price", 1.0f, ColumnAlignment.Right)

    data object AcquisitionDate : CatalogColumn("fix_inv_date", "Date", 1.0f)

    data object Quantity : CatalogColumn("fix_inv_quantity", "Qty", 0.5f, ColumnAlignment.Right)

    data object Location : CatalogColumn("fix_inv_location", "Location", 1.5f)

    /**
     * Future-proofing for JSON-based dynamic columns.
     */
    data class DynamicDetail(
        val jsonKey: String,
        val abbr: String? = null,
        val aliases: List<String> = emptyList(),
    ) : CatalogColumn("dyn_$jsonKey", jsonKey, 1.0f, abbreviation = abbr) {
        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is CatalogColumn) return false
            return id == other.id
        }

        override fun hashCode(): Int {
            return id.hashCode()
        }
    }

    companion object {
        /** The default set of columns to display. */
        val defaultColumns: List<CatalogColumn> =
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
        val availableStaticColumns: List<CatalogColumn> =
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
        val availableInventoryColumns: List<CatalogColumn> =
            listOf(
                InventoryStatus,
                PurchasePrice,
                AcquisitionDate,
                Quantity,
                Location,
            )
    }
}

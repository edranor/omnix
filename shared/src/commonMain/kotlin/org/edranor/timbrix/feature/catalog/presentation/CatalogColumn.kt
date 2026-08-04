package org.edranor.timbrix.feature.catalog.presentation

/**
 * Defines the horizontal alignment of the content within a [CatalogColumn].
 */
enum class ColumnAlignment {
    Left,
    Center,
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
 */
sealed class CatalogColumn(
    val id: String,
    val title: String,
    val weight: Float,
    val alignment: ColumnAlignment = ColumnAlignment.Left,
) {
    data object Country : CatalogColumn("core_country", "Country", 1.5f)

    data object CatalogCode : CatalogColumn("core_catalog", "Catalog", 1.5f)

    data object Issued : CatalogColumn("core_issued", "Issued", 1.2f)

    data object IssueYear : CatalogColumn("core_issue_year", "Year", 1.0f)

    data object Title : CatalogColumn("core_title", "Title", 1.5f)

    data object Variant : CatalogColumn("core_variant", "Variant", 1.0f)

    data object FaceValue : CatalogColumn("core_face_value", "FV", 0.8f)

    data object Denomination : CatalogColumn("core_denomination", "Denomination", 0.8f)

    data object ColnectNo : CatalogColumn("core_colnect_no", "Colnect", 1.0f)

    /**
     * Future-proofing for JSON-based dynamic columns.
     */
    data class DynamicDetail(val jsonKey: String) : CatalogColumn("detail_$jsonKey", jsonKey, 1.0f)

    companion object {
        /** The default set of columns to display. */
        val defaultColumns: List<CatalogColumn> =
            listOf(
                Country,
                CatalogCode,
                Issued,
                IssueYear,
                Title,
                Variant,
                FaceValue,
                Denomination,
                ColnectNo,
            )

        /** All available static columns that the user can choose from. */
        val availableStaticColumns: List<CatalogColumn> =
            listOf(
                Country,
                CatalogCode,
                Issued,
                IssueYear,
                Title,
                Variant,
                FaceValue,
                Denomination,
                ColnectNo,
            )
    }
}

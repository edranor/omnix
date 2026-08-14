package org.edranor.timbrix.feature.catalog.domain

/**
 * Constants and utility methods for the fixed fields that exist across all categories.
 */
object FixedFields {
    val TITLE = "Title"
    val CATALOG_REF = "Catalog Ref"
    val PUBLISHER = "Publisher"
    val COUNTRY = "Country"
    val ISSUE_DATE = "Issue Date"
    val FACE_VALUE = "Face Value"
    val DENOMINATION = "Denomination"
    val VARIANT_DESCRIPTION = "Variant Description"

    val ALL =
        listOf(
            TITLE,
            CATALOG_REF,
            PUBLISHER,
            COUNTRY,
            ISSUE_DATE,
            FACE_VALUE,
            DENOMINATION,
            VARIANT_DESCRIPTION,
        )

    /**
     * Checks if the given field name belongs to the set of fixed fields.
     *
     * @param name The name of the field to check.
     * @return True if it is a fixed field, false otherwise.
     */
    fun isFixedField(name: String): Boolean {
        return ALL.contains(name)
    }

    /**
     * Gets the default data type for a given fixed field.
     *
     * @param name The name of the field.
     * @return The default data type ("number" or "text").
     */
    fun getDefaultType(name: String): String {
        return when (name) {
            FACE_VALUE -> "number"
            else -> "text"
        }
    }
}

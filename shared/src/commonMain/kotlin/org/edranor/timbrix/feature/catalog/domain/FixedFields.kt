package org.edranor.timbrix.feature.catalog.domain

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

    fun isFixedField(name: String): Boolean {
        return ALL.contains(name)
    }

    fun getDefaultType(name: String): String {
        return when (name) {
            FACE_VALUE -> "number"
            else -> "text"
        }
    }
}

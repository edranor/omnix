package org.edranor.omnix.feature.catalog.ui

data class DetailFieldData(
    val label: String,
    val value: String?,
    val widthCols: String = "medium",
    val wrap: Boolean = true,
    val alignment: String = "center",
    val showIfEmpty: Boolean = false,
)

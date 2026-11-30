package org.edranor.omnix.feature.reports.domain

/**
 * Domain model representing a saved query dataset used for reports and albums.
 *
 * @property id Unique identifier of the dataset.
 * @property categoryId Category ID the dataset is associated with.
 * @property name Display name of the dataset.
 * @property queryString Filter query expression.
 * @property sortQuery Optional sort ordering clause.
 * @property target Target scope where the dataset applies (e.g. "CATALOG", "INVENTORY").
 * @property createdAt Timestamp string when the dataset was created.
 */
data class SavedDatasetModel(
    val id: String,
    val categoryId: String,
    val name: String,
    val queryString: String,
    val sortQuery: String?,
    val target: String,
    val createdAt: String?,
)

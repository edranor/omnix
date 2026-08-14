package org.edranor.timbrix.feature.catalog.domain

/**
 * Domain model representing a saved search dataset.
 *
 * @property id The unique identifier of the dataset.
 * @property categoryId The category ID the dataset is scoped to.
 * @property name The user-defined name for the dataset.
 * @property queryString The search query string.
 * @property sortQuery The sort configuration string.
 * @property target The target scope of the dataset (e.g. CATALOG or INVENTORY).
 * @property createdAt ISO-8601 timestamp of when the dataset was created.
 */
data class SavedDatasetModel(
    val id: String,
    val categoryId: String,
    val name: String,
    val queryString: String,
    val sortQuery: String?,
    val target: String = "CATALOG",
    val createdAt: String?,
)

/**
 * Converts a database [Saved_dataset] entity into a domain [SavedDatasetModel].
 *
 * @return The converted [SavedDatasetModel].
 */
fun org.edranor.timbrix.database.Saved_dataset.toDomainModel() =
    SavedDatasetModel(
        id = this.id,
        categoryId = this.category_id,
        name = this.name,
        queryString = this.query_string,
        sortQuery = this.sort_query,
        target = this.target,
        createdAt = this.created_at,
    )

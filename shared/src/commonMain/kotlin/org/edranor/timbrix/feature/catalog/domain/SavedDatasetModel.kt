package org.edranor.timbrix.feature.catalog.domain

data class SavedDatasetModel(
    val id: String,
    val categoryId: String,
    val name: String,
    val queryString: String,
    val sortQuery: String?,
    val createdAt: String?,
)

fun org.edranor.timbrix.database.Saved_dataset.toDomainModel() =
    SavedDatasetModel(
        id = this.id,
        categoryId = this.category_id,
        name = this.name,
        queryString = this.query_string,
        sortQuery = this.sort_query,
        createdAt = this.created_at,
    )

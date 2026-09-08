package org.edranor.omnix.feature.reports.domain

data class SavedDatasetModel(
    val id: String,
    val categoryId: String,
    val name: String,
    val queryString: String,
    val sortQuery: String?,
    val target: String,
    val createdAt: String?,
)

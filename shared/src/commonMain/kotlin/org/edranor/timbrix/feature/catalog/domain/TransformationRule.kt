package org.edranor.timbrix.feature.catalog.domain

import kotlinx.serialization.Serializable

@Serializable
data class TransformationRule(
    val id: String,
    val targetField: String,
    val expression: String,
    val requiredFields: List<String> = emptyList(),
    val sourceId: String? = null,
    val categoryName: String? = null,
)

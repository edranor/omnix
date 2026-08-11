package org.edranor.timbrix.feature.catalog.domain

import kotlinx.serialization.Serializable

@Serializable
data class ValidationRule(
    val type: String? = null,
    val regex: String? = null,
    val allowed_values: List<String>? = null,
    val import_aliases: List<String>? = null,
)

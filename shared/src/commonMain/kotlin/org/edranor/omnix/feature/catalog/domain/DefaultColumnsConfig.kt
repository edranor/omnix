package org.edranor.omnix.feature.catalog.domain

import kotlinx.serialization.Serializable

@Serializable
data class DefaultColumnsConfig(
    val defaultColumnsByCategory: Map<String, List<String>>,
)

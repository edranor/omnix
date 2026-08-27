package org.edranor.omnix.feature.catalog.domain

import kotlinx.serialization.Serializable

@Serializable
data class DefaultColumnsConfig(
    val defaultColumnsByCategory: Map<String, List<String>>,
    val defaultDetailGeneralByCategory: Map<String, List<String>> = emptyMap(),
    val defaultDetailSpecificsByCategory: Map<String, List<String>> = emptyMap(),
    val defaultDetailHiddenByCategory: Map<String, List<String>> = emptyMap(),
    val defaultEditFieldsByCategory: Map<String, List<String>> = emptyMap(),
)

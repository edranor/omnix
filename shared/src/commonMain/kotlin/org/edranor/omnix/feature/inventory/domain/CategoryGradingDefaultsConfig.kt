package org.edranor.omnix.feature.inventory.domain

import kotlinx.serialization.Serializable

@Serializable
data class ConditionGradeDefault(
    val code: String,
    val description: String,
)

@Serializable
data class CategoryGradingDefaultsConfig(
    val defaultConditionsByCategory: Map<String, List<ConditionGradeDefault>> = emptyMap(),
    val defaultInventorySchemaByCategory: Map<String, List<InventoryFieldDefinition>> = emptyMap(),
)

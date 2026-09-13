package org.edranor.omnix.feature.inventory.domain

import kotlinx.serialization.Serializable

/**
 * Default condition grade definition (e.g. MNH, Used, VF) for a category.
 *
 * @property code Short code of the condition grade.
 * @property description Human-readable description of the condition.
 */
@Serializable
data class ConditionGradeDefault(
    val code: String,
    val description: String,
)

/**
 * Configuration containing seed condition grades and inventory schemas mapped by category code.
 *
 * @property defaultConditionsByCategory Map of category codes to their default list of condition grades.
 * @property defaultInventorySchemaByCategory Map of category codes to their default inventory schema fields.
 */
@Serializable
data class CategoryGradingDefaultsConfig(
    val defaultConditionsByCategory: Map<String, List<ConditionGradeDefault>> = emptyMap(),
    val defaultInventorySchemaByCategory: Map<String, List<InventoryFieldDefinition>> = emptyMap(),
)

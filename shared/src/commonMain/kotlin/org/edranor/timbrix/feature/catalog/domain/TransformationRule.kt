package org.edranor.timbrix.feature.catalog.domain

import kotlinx.serialization.Serializable

/**
 * Defines a rule for transforming data during import or retroactive formatting.
 *
 * @property id Unique identifier for the rule.
 * @property targetField The destination field name to be populated or updated.
 * @property expression The template string used to calculate the value (e.g., "{Width} x {Height}").
 * @property requiredFields List of field names that must be present in the raw data for this rule to execute.
 * @property sourceId Optional ID of the data source this rule applies to. If null, applies to all sources.
 * @property categoryName Optional category name this rule applies to. If null, applies to all categories.
 */
@Serializable
data class TransformationRule(
    val id: String,
    val targetField: String,
    val expression: String,
    val requiredFields: List<String> = emptyList(),
    val sourceId: String? = null,
    val categoryName: String? = null,
)

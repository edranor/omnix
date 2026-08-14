package org.edranor.timbrix.feature.catalog.domain

import kotlinx.serialization.Serializable

/**
 * Represents a validation rule for a dynamic catalog field.
 *
 * @property type Optional data type validation (e.g. "number").
 * @property regex Optional regular expression pattern for format validation.
 * @property allowed_values Optional list of allowed values for enum-style fields.
 * @property import_aliases Optional list of aliases used during data import mapping.
 */
@Serializable
data class ValidationRule(
    val type: String? = null,
    val regex: String? = null,
    val allowed_values: List<String>? = null,
    val import_aliases: List<String>? = null,
)

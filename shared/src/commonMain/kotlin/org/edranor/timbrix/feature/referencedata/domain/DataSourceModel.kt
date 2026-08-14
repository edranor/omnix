package org.edranor.timbrix.feature.referencedata.domain

import kotlinx.serialization.Serializable

/**
 * Domain model representing an external data source.
 *
 * @property id The unique identifier of the data source (e.g. "src_colnect").
 * @property name The human-readable name of the data source.
 * @property code An optional code for the data source.
 * @property baseUrl The base URL for the data source, if applicable.
 */
@Serializable
data class DataSourceModel(
    val id: String,
    val name: String,
    val code: String?,
    val baseUrl: String?,
)

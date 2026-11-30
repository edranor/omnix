package org.edranor.omnix.feature.catalog.domain

import kotlinx.serialization.Serializable
import kotlin.jvm.JvmInline

@JvmInline
@Serializable
value class ReferenceItemId(val value: String)

@JvmInline
@Serializable
value class CategoryId(val value: String)

@JvmInline
@Serializable
value class CountryId(val value: String)

@JvmInline
@Serializable
value class DenominationId(val value: String)

@JvmInline
@Serializable
value class DataSourceId(val value: String)

typealias SourceId = DataSourceId

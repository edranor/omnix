package org.edranor.omnix.feature.catalog.domain

import kotlin.jvm.JvmInline
import kotlinx.serialization.Serializable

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
value class SourceId(val value: String)

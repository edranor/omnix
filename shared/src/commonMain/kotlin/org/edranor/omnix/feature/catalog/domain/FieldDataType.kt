package org.edranor.omnix.feature.catalog.domain

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class FieldDataType {
    @SerialName("text")
    TEXT,

    @SerialName("number")
    NUMBER,

    @SerialName("tags")
    TAGS,

    @SerialName("derived")
    DERIVED,

    @SerialName("image")
    IMAGE,

    @SerialName("list")
    LIST,
}

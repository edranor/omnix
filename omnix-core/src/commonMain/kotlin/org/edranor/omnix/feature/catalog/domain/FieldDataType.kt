package org.edranor.omnix.feature.catalog.domain

import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder

@Serializable(with = FieldDataTypeSerializer::class)
enum class FieldDataType {
    TEXT,
    NUMBER,
    TAGS,
    DERIVED,
    IMAGE,
    LIST,
}

object FieldDataTypeSerializer : KSerializer<FieldDataType> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("FieldDataType", PrimitiveKind.STRING)

    override fun serialize(
        encoder: Encoder,
        value: FieldDataType,
    ) {
        encoder.encodeString(value.name.lowercase())
    }

    override fun deserialize(decoder: Decoder): FieldDataType {
        val string = decoder.decodeString().lowercase()
        return FieldDataType.entries.firstOrNull { it.name.lowercase() == string } ?: FieldDataType.TEXT
    }
}

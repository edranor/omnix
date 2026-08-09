package org.edranor.timbrix.feature.catalog.domain

import kotlinx.serialization.Serializable
import org.edranor.timbrix.database.Publisher

@Serializable
data class PublisherModel(
    val id: String,
    val code: String,
    val name: String,
)

fun Publisher.toDomainModel(): PublisherModel {
    return PublisherModel(
        id = id,
        code = code,
        name = name,
    )
}

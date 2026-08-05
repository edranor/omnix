package org.edranor.timbrix.feature.catalog.domain

import org.edranor.timbrix.database.Catalog

data class PublisherModel(
    val id: String,
    val code: String,
    val name: String,
)

fun Catalog.toDomainModel(): PublisherModel {
    return PublisherModel(
        id = id,
        code = code,
        name = name,
    )
}

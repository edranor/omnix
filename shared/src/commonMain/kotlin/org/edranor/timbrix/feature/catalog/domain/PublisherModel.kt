package org.edranor.timbrix.feature.catalog.domain

import kotlinx.serialization.Serializable
import org.edranor.timbrix.database.Publisher

/**
 * Domain model representing a catalog publisher.
 *
 * @property id The unique identifier of the publisher.
 * @property code The short code of the publisher.
 * @property name The full display name of the publisher.
 */
@Serializable
data class PublisherModel(
    val id: String,
    val code: String,
    val name: String,
)

/**
 * Converts a database [Publisher] entity into a domain [PublisherModel].
 *
 * @return The converted [PublisherModel].
 */
fun Publisher.toDomainModel(): PublisherModel {
    return PublisherModel(
        id = id,
        code = code,
        name = name,
    )
}

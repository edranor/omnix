package org.edranor.omnix.feature.catalog.data

import org.edranor.omnix.feature.catalog.domain.PublisherModel

fun org.edranor.omnix.database.Publisher.toDomainModel(): PublisherModel {
    return PublisherModel(
        id = id,
        code = code,
        name = name,
        isPricingCatalog = is_pricing_catalog == 1L,
        defaultEditionYear = default_edition_year?.toInt(),
    )
}

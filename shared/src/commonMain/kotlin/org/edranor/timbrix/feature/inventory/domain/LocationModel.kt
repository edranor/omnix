package org.edranor.timbrix.feature.inventory.domain

import org.edranor.timbrix.database.Location

data class LocationModel(
    val id: String,
    val parentLocationId: String?,
    val type: String,
    val name: String,
    val printableAlbumId: String? = null,
    val children: List<LocationModel> = emptyList(),
)

fun Location.toDomainModel(children: List<LocationModel> = emptyList()): LocationModel {
    return LocationModel(
        id = this.id,
        parentLocationId = this.parent_location_id,
        type = this.type,
        name = this.name,
        printableAlbumId = this.printable_album_id,
        children = children,
    )
}

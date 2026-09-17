/*
 * Copyright (C) 2026 Robert Scott
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package org.edranor.omnix.feature.inventory.domain

import org.edranor.omnix.database.Location

data class LocationModel(
    val id: String,
    val parentLocationId: String?,
    val type: String,
    val name: String,
    val printableAlbumId: String? = null,
    val categoryId: String? = null,
    val categoryName: String? = null,
    val parentName: String? = null,
    val fullPath: String? = null,
    val children: List<LocationModel> = emptyList(),
)

fun Location.toDomainModel(children: List<LocationModel> = emptyList()): LocationModel {
    return LocationModel(
        id = this.id,
        parentLocationId = this.parent_location_id,
        type = this.type,
        name = this.name,
        printableAlbumId = this.printable_album_id,
        categoryId = this.category_id,
        children = children,
    )
}

fun org.edranor.omnix.database.Location_view.toDomainModel(): LocationModel {
    return LocationModel(
        id = this.id,
        parentLocationId = this.parent_location_id,
        type = this.type,
        name = this.name,
        printableAlbumId = this.printable_album_id,
        categoryId = this.category_id,
        categoryName = this.category_name,
        parentName = this.parent_name,
        fullPath = this.full_path,
    )
}

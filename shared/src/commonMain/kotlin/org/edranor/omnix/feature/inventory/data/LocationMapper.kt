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

package org.edranor.omnix.feature.inventory.data

import org.edranor.omnix.database.Location
import org.edranor.omnix.database.Location_view
import org.edranor.omnix.feature.inventory.domain.LocationModel

/**
 * Converts a database Location entity to a domain LocationModel.
 */
fun Location.toDomainModel(children: List<LocationModel> = emptyList()): LocationModel {
    return LocationModel(
        id = this.id,
        parentLocationId = this.parent_location_id,
        type = this.type,
        name = this.name,
        categoryId = this.category_id,
        children = children,
    )
}

/**
 * Converts a database Location_view entity to a domain LocationModel.
 */
fun Location_view.toDomainModel(): LocationModel {
    return LocationModel(
        id = this.id,
        parentLocationId = this.parent_location_id,
        type = this.type,
        name = this.name,
        categoryId = this.category_id,
        categoryName = this.category_name,
        parentName = this.parent_name,
        fullPath = this.full_path,
    )
}

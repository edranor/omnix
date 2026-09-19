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

package org.edranor.omnix.feature.settings.data

import org.edranor.omnix.database.Custom_script
import org.edranor.omnix.feature.settings.domain.CustomScriptModel

/**
 * Converts a database Custom_script entity to a domain CustomScriptModel.
 *
 * @return The domain representation of the custom script.
 */
fun Custom_script.toDomainModel(): CustomScriptModel {
    return CustomScriptModel(
        id = id,
        name = name,
        script = script_content,
    )
}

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

package org.edranor.omnix.feature.settings.domain

import kotlinx.serialization.Serializable

/**
 * Domain entity representing a user-defined custom JavaScript import script.
 *
 * @property id Unique database ID of the script.
 * @property name User-assigned label for the script.
 * @property script JavaScript source code for the script.
 * @property description Optional descriptive summary of the script's function.
 * @property isEnabled Whether the script is currently active and selectable.
 * @property createdAt Optional timestamp indicating when the script was created.
 * @property updatedAt Optional timestamp indicating when the script was last modified.
 */
@Serializable
data class CustomScriptModel(
    val id: Long,
    val name: String,
    val script: String,
    val description: String? = null,
    val isEnabled: Boolean = true,
    val createdAt: String? = null,
    val updatedAt: String? = null,
) {
    val scriptContent: String get() = script
}

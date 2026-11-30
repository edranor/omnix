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

package org.edranor.omnix.core.utils

/**
 * Interface managing template file creation, defaults, and resets.
 */
interface TemplateManager {
    /**
     * Creates a template in the target directory with custom or default content.
     */
    fun createTemplate(
        directoryPath: String,
        filename: String,
        content: String? = null,
    ): Boolean

    /**
     * Resets or overwrites default.jinja with the pristine factory default.
     */
    fun resetDefaultTemplate(directoryPath: String): Boolean

    /**
     * Ensures that default.jinja exists in the target directory.
     */
    fun ensureDefaultTemplateExists(directoryPath: String): Boolean

    /**
     * Copies a bundled default template to the target directory.
     */
    fun createDefaultTemplate(
        directoryPath: String,
        filename: String,
    ): Boolean
}

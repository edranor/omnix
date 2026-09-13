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
 * Multiplatform template engine interface.
 * Implemented on JVM using Pebble.
 */
interface TemplateEngine {
    /**
     * Evaluates a template string against the provided context map.
     *
     * @param templateContent The raw template string to render.
     * @param context Map of template variables and values.
     * @return Rendered output text.
     */
    fun render(
        templateContent: String,
        context: Map<String, Any?>,
    ): String
}
